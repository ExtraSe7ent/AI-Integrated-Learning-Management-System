import { apiUrl as mediaUrl } from "../api/base";
import { useCallback, useEffect, useRef, useState } from "react";
import { AlertCircle, ExternalLink, Maximize, Minimize, Pause, Play, RotateCcw, Volume2, VolumeX } from "lucide-react";
import type { VideoInfo } from "../api/types";

/** Vị trí đang xem gửi về máy chủ; leaving = trang hoặc video đang đóng. */
export type VideoProgress = { position: number; duration?: number; ended: boolean; leaving?: boolean };

type Engine = {
  play: () => void;
  pause: () => void;
  seek: (seconds: number) => void;
  setRate: (rate: number) => void;
  setVolume: (volume: number, muted: boolean) => void;
  time: () => number;
  destroy: () => void;
};

type Events = {
  ready: (duration?: number) => void;
  playing: (playing: boolean) => void;
  time: (seconds: number) => void;
  ended: () => void;
  error: () => void;
};

const RATES = [1, 1.25, 1.5, 2, 0.5, 0.75];
const SAVE_EVERY = 10;

/** "4:10 / 10:24" như thanh điều khiển ở Hình 28. */
export function playerTime(seconds?: number) {
  if (seconds == null || !isFinite(seconds)) return "0:00";
  const s = Math.max(0, Math.floor(seconds));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = String(s % 60).padStart(2, "0");
  return h > 0 ? `${h}:${String(m).padStart(2, "0")}:${sec}` : `${m}:${sec}`;
}

export function providerName(video: VideoInfo) {
  return video.source === "YOUTUBE" ? "YouTube" : video.source === "VIMEO" ? "Vimeo" : "Video tải lên";
}

/**
 * Trình xem video ngay trong trang bài học (mục 2.10, Hình 28 – 30). YouTube dùng IFrame API với thanh điều khiển
 * riêng; video tải lên dùng thẻ video; Vimeo giữ thanh điều khiển của Vimeo. Nhớ vị trí xem dở, báo "Đã xem hết" và
 * "Không phát được video này" khi nhà cung cấp chặn phát ở trang khác.
 */
export function VideoPlayer({
  video,
  startAt = 0,
  autoPlay,
  onProgress,
  onEnded,
}: {
  video: VideoInfo;
  startAt?: number;
  autoPlay?: boolean;
  onProgress?: (p: VideoProgress) => void;
  onEnded?: () => void;
}) {
  const frame = useRef<HTMLDivElement>(null);
  const host = useRef<HTMLDivElement>(null);
  const engine = useRef<Engine>();
  const [ready, setReady] = useState(false);
  const [playing, setPlaying] = useState(false);
  const [time, setTime] = useState(startAt);
  const [duration, setDuration] = useState<number | undefined>(video.durationSeconds);
  const [ended, setEnded] = useState(false);
  const [error, setError] = useState(false);
  const [rate, setRate] = useState(1);
  const [volume, setVolume] = useState(1);
  const [muted, setMuted] = useState(false);
  const [full, setFull] = useState(false);
  const report = useRef(onProgress);
  report.current = onProgress;
  const endedCb = useRef(onEnded);
  endedCb.current = onEnded;
  const last = useRef({ sent: startAt, time: startAt, duration: video.durationSeconds as number | undefined, dirty: false });
  const native = video.source === "VIMEO";

  const send = useCallback((ended: boolean, leaving = false) => {
    const l = last.current;
    if (!report.current || (!l.dirty && !ended)) return;
    l.dirty = false;
    l.sent = l.time;
    report.current({ position: Math.floor(l.time), duration: l.duration ? Math.round(l.duration) : undefined, ended, leaving });
  }, []);

  useEffect(() => {
    const target = document.createElement("div");
    host.current?.appendChild(target);
    let alive = true;
    const events: Events = {
      ready: (d) => {
        if (!alive) return;
        if (d && d > 0) {
          setDuration(d);
          last.current.duration = d;
        }
        setReady(true);
      },
      playing: (p) => {
        if (!alive) return;
        setPlaying(p);
        if (p) setEnded(false);
        else send(false);
      },
      time: (t) => {
        if (!alive) return;
        setTime(t);
        const l = last.current;
        if (Math.abs(t - l.time) > 0.2) l.dirty = true;
        l.time = t;
        if (Math.abs(t - l.sent) >= SAVE_EVERY) send(false);
      },
      ended: () => {
        if (!alive) return;
        setEnded(true);
        setPlaying(false);
        last.current.time = last.current.duration ?? last.current.time;
        last.current.dirty = true;
        send(true);
        endedCb.current?.();
      },
      error: () => alive && setError(true),
    };
    const start = startAt > 0 && (!video.durationSeconds || startAt < video.durationSeconds - 2) ? startAt : 0;
    const make =
      video.source === "YOUTUBE" ? youtubeEngine : video.source === "VIMEO" ? vimeoEngine : html5Engine;
    make(target, video, start, !!autoPlay, events)
      .then((e) => {
        if (alive) engine.current = e;
        else e.destroy();
      })
      .catch(() => alive && setError(true));
    return () => {
      alive = false;
      send(false, true);
      engine.current?.destroy();
      engine.current = undefined;
      target.remove();
    };
    // The player is rebuilt only for another video.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [video.source, video.videoId, video.streamUrl]);

  useEffect(() => {
    const change = () => setFull(document.fullscreenElement === frame.current);
    document.addEventListener("fullscreenchange", change);
    const leave = () => send(false, true);
    window.addEventListener("pagehide", leave);
    return () => {
      document.removeEventListener("fullscreenchange", change);
      window.removeEventListener("pagehide", leave);
    };
  }, [send]);

  const toggle = () => {
    const e = engine.current;
    if (!e || error) return;
    if (ended) {
      e.seek(0);
      setEnded(false);
      e.play();
    } else if (playing) e.pause();
    else e.play();
  };
  const seek = (t: number) => {
    engine.current?.seek(t);
    setTime(t);
    last.current.time = t;
    last.current.dirty = true;
    if (ended && duration && t < duration - 1) setEnded(false);
  };
  const fullscreen = () => {
    if (document.fullscreenElement) document.exitFullscreen().catch(() => undefined);
    else frame.current?.requestFullscreen?.().catch(() => undefined);
  };
  const shown = ended && duration ? duration : time;
  const open = video.watchUrl;

  return (
    <div
      className={`video-frame ${full ? "full" : ""}`}
      ref={frame}
      tabIndex={native ? undefined : 0}
      onKeyDown={(e) => {
        if (native) return;
        if (e.key === " " || e.key === "k") {
          e.preventDefault();
          toggle();
        } else if (e.key === "ArrowRight") seek(Math.min((duration ?? time) || 0, time + 5));
        else if (e.key === "ArrowLeft") seek(Math.max(0, time - 5));
      }}
    >
      <div className="video-host" ref={host} />
      {!native && !error && <button className="video-shield" aria-label={playing ? "Tạm dừng" : "Phát"} onClick={toggle} />}
      {!native && !error && !playing && !ended && (
        <button className="video-big" aria-label="Phát video" onClick={toggle} disabled={!ready}>
          <Play size={24} fill="currentColor" />
        </button>
      )}
      {ended && !error && (
        <>
          <span className="video-chip">✓ Đã xem hết</span>
          <button className="video-replay" onClick={toggle}>
            <span className="video-big static">
              <RotateCcw size={22} />
            </span>
            Xem lại
          </button>
        </>
      )}
      {error && (
        <div className="video-error">
          <AlertCircle size={26} />
          <strong>Không phát được video này</strong>
          <span>
            {open
              ? "Video có thể đã bị xóa hoặc chủ sở hữu không cho phát ở trang khác."
              : "Trình duyệt không phát được tệp video này. Hãy thử tải lại trang."}
          </span>
          {open && (
            <a className="btn" href={open} target="_blank" rel="noopener noreferrer">
              Mở trên {providerName(video)} <ExternalLink size={14} />
            </a>
          )}
        </div>
      )}
      {!native && !error && (
        <div className="video-controls" onClick={(e) => e.stopPropagation()}>
          <input
            className="video-seek"
            type="range"
            min={0}
            max={duration || 1}
            step={0.1}
            value={Math.min(shown, duration || shown)}
            style={{ ["--pct" as string]: `${duration ? (Math.min(shown, duration) / duration) * 100 : 0}%` }}
            onChange={(e) => seek(Number(e.target.value))}
            aria-label="Thanh tiến độ"
            disabled={!ready}
          />
          <div className="row between">
            <div className="row" style={{ gap: 10 }}>
              <button className="video-btn" onClick={toggle} aria-label={ended ? "Xem lại" : playing ? "Tạm dừng" : "Phát"} disabled={!ready}>
                {ended ? <RotateCcw size={16} /> : playing ? <Pause size={16} fill="currentColor" /> : <Play size={16} fill="currentColor" />}
              </button>
              <span className="video-time">
                {playerTime(shown)} / {playerTime(duration)}
              </span>
            </div>
            <div className="row" style={{ gap: 6 }}>
              <button
                className="video-btn text"
                aria-label="Tốc độ phát"
                onClick={() => {
                  const next = RATES[(RATES.indexOf(rate) + 1) % RATES.length];
                  setRate(next);
                  engine.current?.setRate(next);
                }}
              >
                {rate}x
              </button>
              <span className="video-volume">
                <button
                  className="video-btn"
                  aria-label={muted || volume === 0 ? "Bật tiếng" : "Tắt tiếng"}
                  onClick={() => {
                    setMuted(!muted);
                    engine.current?.setVolume(volume, !muted);
                  }}
                >
                  {muted || volume === 0 ? <VolumeX size={16} /> : <Volume2 size={16} />}
                </button>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.05}
                  value={muted ? 0 : volume}
                  aria-label="Âm lượng"
                  onChange={(e) => {
                    const v = Number(e.target.value);
                    setVolume(v);
                    setMuted(v === 0);
                    engine.current?.setVolume(v, v === 0);
                  }}
                />
              </span>
              <button className="video-btn" onClick={fullscreen} aria-label={full ? "Thoát toàn màn hình" : "Toàn màn hình"}>
                {full ? <Minimize size={16} /> : <Maximize size={16} />}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

// ------------------------------------------------------------------ engines

function loadScript(src: string, ready: () => boolean, onload?: (resolve: () => void) => void): Promise<void> {
  const w = window as unknown as Record<string, unknown>;
  const key = `__vju_script_${src}`;
  if (!w[key]) {
    w[key] = new Promise<void>((resolve, reject) => {
      if (ready()) return resolve();
      const timer = window.setTimeout(() => reject(new Error("timeout")), 15000);
      const done = () => {
        window.clearTimeout(timer);
        resolve();
      };
      const script = document.createElement("script");
      script.src = src;
      script.async = true;
      script.onerror = () => {
        window.clearTimeout(timer);
        delete w[key];
        reject(new Error("load"));
      };
      if (onload) onload(done);
      else script.onload = done;
      document.head.appendChild(script);
    });
  }
  return w[key] as Promise<void>;
}

/* eslint-disable @typescript-eslint/no-explicit-any */
type YTPlayer = any;

function loadYouTube() {
  const w = window as any;
  return loadScript(
    "https://www.youtube.com/iframe_api",
    () => !!w.YT?.Player,
    (resolve) => {
      const previous = w.onYouTubeIframeAPIReady;
      w.onYouTubeIframeAPIReady = () => {
        previous?.();
        resolve();
      };
    },
  );
}

/** Đọc thời lượng video YouTube bằng một trình phát ẩn (oEmbed không trả thời lượng). */
export async function youtubeDuration(videoId: string): Promise<number | undefined> {
  await loadYouTube();
  const w = window as any;
  return new Promise((resolve) => {
    const holder = document.createElement("div");
    holder.style.cssText = "position:fixed;left:-9999px;top:0;width:200px;height:113px;";
    const target = document.createElement("div");
    holder.appendChild(target);
    document.body.appendChild(holder);
    let player: YTPlayer;
    const finish = (d?: number) => {
      window.clearTimeout(timer);
      try {
        player?.destroy();
      } catch {
        /* already gone */
      }
      holder.remove();
      resolve(d && d > 0 ? Math.round(d) : undefined);
    };
    const timer = window.setTimeout(() => finish(), 8000);
    player = new w.YT.Player(target, {
      videoId,
      playerVars: { controls: 0, autoplay: 0 },
      events: { onReady: () => finish(player.getDuration()), onError: () => finish() },
    });
  });
}

async function youtubeEngine(target: HTMLElement, video: VideoInfo, start: number, autoPlay: boolean, on: Events): Promise<Engine> {
  await loadYouTube();
  const w = window as any;
  let timer = 0;
  let player: YTPlayer;
  await new Promise<void>((resolve) => {
    player = new w.YT.Player(target, {
      videoId: video.videoId,
      width: "100%",
      height: "100%",
      playerVars: {
        controls: 0,
        rel: 0,
        playsinline: 1,
        disablekb: 1,
        iv_load_policy: 3,
        modestbranding: 1,
        start: Math.floor(start),
        autoplay: autoPlay ? 1 : 0,
        origin: window.location.origin,
      },
      events: {
        onReady: () => {
          on.ready(player.getDuration());
          resolve();
        },
        onStateChange: (e: { data: number }) => {
          if (e.data === 1) on.playing(true);
          else if (e.data === 2) on.playing(false);
          else if (e.data === 0) on.ended();
        },
        // 2: id sai, 5: lỗi HTML5, 100: đã xóa/riêng tư, 101/150: không cho nhúng.
        onError: () => {
          on.error();
          resolve();
        },
      },
    });
  });
  timer = window.setInterval(() => {
    const t = player?.getCurrentTime?.();
    if (typeof t === "number" && player.getPlayerState?.() === 1) on.time(t);
  }, 250);
  return {
    play: () => player.playVideo(),
    pause: () => player.pauseVideo(),
    seek: (s) => player.seekTo(s, true),
    setRate: (r) => player.setPlaybackRate(r),
    setVolume: (v, m) => {
      player.setVolume(Math.round(v * 100));
      if (m) player.mute();
      else player.unMute();
    },
    time: () => player.getCurrentTime(),
    destroy: () => {
      window.clearInterval(timer);
      try {
        player.destroy();
      } catch {
        /* already gone */
      }
    },
  };
}

async function vimeoEngine(target: HTMLElement, video: VideoInfo, start: number, autoPlay: boolean, on: Events): Promise<Engine> {
  const w = window as any;
  await loadScript("https://player.vimeo.com/api/player.js", () => !!w.Vimeo?.Player);
  const [id, hash] = (video.videoId ?? "").split("/");
  const player = new w.Vimeo.Player(target, {
    url: `https://player.vimeo.com/video/${id}${hash ? `?h=${hash}` : ""}`,
    responsive: true,
    autoplay: autoPlay,
    dnt: true,
  });
  player.on("play", () => on.playing(true));
  player.on("pause", () => on.playing(false));
  player.on("ended", () => on.ended());
  player.on("timeupdate", (d: { seconds: number }) => on.time(d.seconds));
  player.on("error", () => on.error());
  try {
    await player.ready();
    const d = await player.getDuration();
    if (start > 0) await player.setCurrentTime(start).catch(() => undefined);
    on.ready(d);
  } catch {
    on.error();
  }
  return {
    play: () => player.play().catch(() => undefined),
    pause: () => player.pause().catch(() => undefined),
    seek: (s) => player.setCurrentTime(s).catch(() => undefined),
    setRate: (r) => player.setPlaybackRate(r).catch(() => undefined),
    setVolume: (v, m) => player.setVolume(m ? 0 : v).catch(() => undefined),
    time: () => 0,
    destroy: () => player.destroy().catch(() => undefined),
  };
}

async function html5Engine(target: HTMLElement, video: VideoInfo, start: number, autoPlay: boolean, on: Events): Promise<Engine> {
  if (!video.streamUrl) throw new Error("no stream");
  const el = document.createElement("video");
  el.src = mediaUrl(video.streamUrl);
  el.preload = "metadata";
  el.playsInline = true;
  el.autoplay = autoPlay;
  target.appendChild(el);
  el.addEventListener("loadedmetadata", () => {
    if (start > 0) el.currentTime = start;
    on.ready(isFinite(el.duration) ? el.duration : undefined);
  });
  el.addEventListener("play", () => on.playing(true));
  el.addEventListener("pause", () => !el.ended && on.playing(false));
  el.addEventListener("timeupdate", () => on.time(el.currentTime));
  el.addEventListener("ended", () => on.ended());
  el.addEventListener("error", () => on.error());
  return {
    play: () => void el.play().catch(() => undefined),
    pause: () => el.pause(),
    seek: (s) => (el.currentTime = s),
    setRate: (r) => (el.playbackRate = r),
    setVolume: (v, m) => {
      el.volume = v;
      el.muted = m;
    },
    time: () => el.currentTime,
    destroy: () => {
      el.pause();
      el.removeAttribute("src");
      el.load();
    },
  };
}
/* eslint-enable @typescript-eslint/no-explicit-any */

/** Ảnh xem trước nhỏ trong danh sách: thời lượng ở góc, thanh đã xem ở đáy (Hình 12, 34, 55). */
export function VideoThumb({ video, percent, onClick }: { video: VideoInfo; percent?: number; onClick?: () => void }) {
  const state = video.status;
  return (
    <button
      type="button"
      className={`video-thumb ${state !== "READY" ? "pending" : ""}`}
      onClick={onClick}
      disabled={!onClick}
      aria-label="Xem video"
      style={video.thumbnailUrl && state === "READY" ? { backgroundImage: `url("${video.thumbnailUrl}")` } : undefined}
    >
      {state === "PROCESSING" ? (
        <RotateCcw size={18} className="spin" />
      ) : state === "FAILED" ? (
        <AlertCircle size={18} />
      ) : (
        <span className="thumb-play">
          <Play size={11} fill="currentColor" />
        </span>
      )}
      {state === "READY" && video.durationSeconds ? <span className="thumb-time">{durationLabel(video.durationSeconds)}</span> : null}
      {percent ? <span className="thumb-bar" style={{ width: `${percent}%` }} /> : null}
    </button>
  );
}

export function durationLabel(seconds?: number) {
  if (!seconds) return "";
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = String(Math.floor(seconds % 60)).padStart(2, "0");
  return h > 0 ? `${h}:${String(m).padStart(2, "0")}:${s}` : `${String(m).padStart(2, "0")}:${s}`;
}

/** "Video YouTube", "Video Vimeo", sinh viên thấy video tải lên là "Video". */
export function sourceLabel(video: VideoInfo, staff = false) {
  return video.source === "YOUTUBE" ? "Video YouTube" : video.source === "VIMEO" ? "Video Vimeo" : staff ? "Video tải lên" : "Video";
}
