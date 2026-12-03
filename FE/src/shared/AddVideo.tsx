import { useEffect, useRef, useState } from "react";
import { Check, Link2, Upload, Video } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import type { VideoLookup } from "../api/types";
import { Field, Modal, useAction } from "./UI";
import { VideoThumb, durationLabel, youtubeDuration } from "./VideoPlayer";
import {
  checkVideo,
  confirmUpload,
  defaultTitle,
  detach,
  discardUpload,
  percent,
  setTitle as setUploadTitle,
  startUpload,
  uploadProgressText,
  useUploads,
} from "./videoUploads";

const YOUTUBE = /(?:youtube(?:-nocookie)?\.com\/(?:watch\?(?:[^#]*&)?v=|embed\/|shorts\/|live\/|v\/)|youtu\.be\/)([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])/i;
const VIMEO = /vimeo\.com\/(?:video\/|channels\/[^/]+\/|groups\/[^/]+\/videos\/)?(\d{3,12})(?:[/?#]|$)/i;
const NOT_RECOGNISED = "Chưa nhận diện được video. Hãy dán liên kết YouTube hoặc Vimeo.";

export function recognise(url: string): "YOUTUBE" | "VIMEO" | undefined {
  if (YOUTUBE.test(url)) return "YOUTUBE";
  if (VIMEO.test(url)) return "VIMEO";
  return undefined;
}

/**
 * Hộp thoại "Thêm video" (mục 3.11, Hình 52 – 54): tab "Dán liên kết" nhận diện video YouTube/Vimeo và điền sẵn tên;
 * tab "Tải video lên" tải MP4, MOV, WebM (tối đa 500 MB) có thanh phần trăm và nút "Hủy tải".
 */
export function AddVideo({
  lessonId,
  initialFile,
  onClose,
  onAdded,
}: {
  lessonId: string;
  initialFile?: File;
  onClose: () => void;
  onAdded: (message: string) => void;
}) {
  const [tab, setTab] = useState<"link" | "upload">(initialFile ? "upload" : "link");
  const [uploadKey, setUploadKey] = useState<string>();
  const uploads = useUploads();
  const upload = uploads.find((u) => u.key === uploadKey);
  const started = useRef(false);

  useEffect(() => {
    if (initialFile && !started.current) {
      started.current = true;
      if (!checkVideo(initialFile)) setUploadKey(startUpload(lessonId, initialFile, defaultTitle(initialFile.name)));
    }
  }, [initialFile, lessonId]);

  /** Đóng bằng X hoặc Esc: video đang tải vẫn tiếp tục. */
  const close = () => {
    if (uploadKey && upload) detach(uploadKey);
    onClose();
  };

  return (
    <Modal title="Thêm video" onClose={close}>
      <div className="tabs mt-s" style={{ marginBottom: 14 }}>
        <button className={tab === "link" ? "on" : ""} onClick={() => setTab("link")} disabled={!!upload}>
          <Link2 size={14} /> Dán liên kết
        </button>
        <button className={tab === "upload" ? "on" : ""} onClick={() => setTab("upload")}>
          <Upload size={14} /> Tải video lên
        </button>
      </div>
      {tab === "link" ? (
        <LinkTab lessonId={lessonId} onCancel={onClose} onAdded={() => onAdded("Đã thêm video vào tài liệu tham khảo")} />
      ) : (
        <UploadTab
          lessonId={lessonId}
          upload={upload}
          initialError={initialFile ? checkVideo(initialFile) : undefined}
          onStart={setUploadKey}
          onCancel={async () => {
            if (uploadKey) await discardUpload(uploadKey);
            onClose();
          }}
          onConfirm={async () => {
            if (uploadKey) await confirmUpload(uploadKey);
            onAdded("Đã thêm video. Sinh viên xem được sau khi video xử lý xong.");
          }}
        />
      )}
    </Modal>
  );
}

function LinkTab({ lessonId, onCancel, onAdded }: { lessonId: string; onCancel: () => void; onAdded: () => void }) {
  const [url, setUrl] = useState("");
  const [title, setTitle] = useState("");
  const [edited, setEdited] = useState(false);
  const [description, setDescription] = useState("");
  const [found, setFound] = useState<VideoLookup>();
  const [measured, setMeasured] = useState<number>();
  const [checking, setChecking] = useState(false);
  const [serverError, setServerError] = useState<string>();
  const { run, busy } = useAction();
  const source = recognise(url.trim());
  const invalid = url.trim().length > 0 && (!source || !!serverError);

  useEffect(() => {
    setFound(undefined);
    setMeasured(undefined);
    setServerError(undefined);
    const link = url.trim();
    if (!recognise(link)) return;
    let alive = true;
    setChecking(true);
    const timer = window.setTimeout(() => {
      lessonApi
        .lookupVideo(link)
        .then((v) => {
          if (!alive) return;
          setFound(v);
          setTitle((t) => (edited && t.trim() ? t : v.title));
          if (v.source === "YOUTUBE" && !v.durationSeconds) {
            youtubeDuration(v.videoId)
              .then((d) => alive && setMeasured(d))
              .catch(() => undefined);
          }
        })
        .catch((e: { message?: string }) => alive && setServerError(e.message ?? NOT_RECOGNISED))
        .finally(() => alive && setChecking(false));
    }, 400);
    return () => {
      alive = false;
      window.clearTimeout(timer);
    };
    // Only a new link is looked up; the title the lecturer typed is kept.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url]);

  const seconds = found?.durationSeconds ?? measured;
  return (
    <>
      <div className="stack">
        <Field label="Liên kết video" error={invalid ? serverError ?? NOT_RECOGNISED : undefined}>
          <input
            className={`input ${invalid ? "invalid" : ""}`}
            autoFocus
            placeholder="https://www.youtube.com/watch?v=…"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
          />
        </Field>
        {found && (
          <div className="video-found">
            <VideoThumb video={{ source: found.source, thumbnailUrl: found.thumbnailUrl, durationSeconds: seconds, status: "READY" }} />
            <div className="grow">
              <div className="strong">{found.title}</div>
              <div className="small muted">
                {found.source === "YOUTUBE" ? "YouTube" : "Vimeo"}
                {seconds ? ` · ${durationLabel(seconds)}` : ""}
              </div>
              <span className="badge green mt-s">
                <Check size={12} /> Đã nhận diện video
              </span>
            </div>
          </div>
        )}
        {found?.warning && <div className="notice amber small">{found.warning}</div>}
        {checking && !found && <p className="small muted">Đang nhận diện video…</p>}
        <Field label="Tên hiển thị cho sinh viên">
          <input
            className="input"
            value={title}
            maxLength={255}
            onChange={(e) => {
              setTitle(e.target.value);
              setEdited(true);
            }}
          />
        </Field>
        <Field label="Mô tả (không bắt buộc)">
          <textarea className="textarea" rows={2} value={description} maxLength={2000} onChange={(e) => setDescription(e.target.value)} />
        </Field>
        <p className="small muted">
          Hỗ trợ liên kết YouTube và Vimeo. Video cần ở chế độ Công khai hoặc Không công khai để sinh viên xem được.
        </p>
      </div>
      <div className="actions">
        <button className="btn" onClick={onCancel}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || !found || invalid || !title.trim()}
          onClick={async () => {
            const added = await run(() =>
              lessonApi.addVideoLink(lessonId, {
                url: url.trim(),
                title: title.trim(),
                description: description.trim() || undefined,
                durationSeconds: seconds,
              }),
            );
            if (added) onAdded();
          }}
        >
          Thêm video
        </button>
      </div>
    </>
  );
}

function UploadTab({
  lessonId,
  upload,
  initialError,
  onStart,
  onCancel,
  onConfirm,
}: {
  lessonId: string;
  upload?: ReturnType<typeof useUploads>[number];
  initialError?: string;
  onStart: (key: string) => void;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const input = useRef<HTMLInputElement>(null);
  const [error, setError] = useState(initialError);
  const [drag, setDrag] = useState(false);
  const { run, busy } = useAction();
  const [, tick] = useState(0);
  useEffect(() => {
    if (upload?.status !== "uploading") return;
    const t = window.setInterval(() => tick((n) => n + 1), 1000);
    return () => window.clearInterval(t);
  }, [upload?.status]);

  const choose = (file?: File) => {
    if (!file) return;
    const problem = checkVideo(file);
    setError(problem);
    if (!problem) onStart(startUpload(lessonId, file, defaultTitle(file.name)));
  };

  return (
    <>
      <input
        ref={input}
        type="file"
        hidden
        accept=".mp4,.m4v,.mov,.webm,video/mp4,video/quicktime,video/webm"
        onChange={(e) => {
          choose(e.target.files?.[0]);
          e.target.value = "";
        }}
      />
      {!upload ? (
        <>
          <div
            className={`dropzone ${drag ? "on" : ""}`}
            onClick={() => input.current?.click()}
            onDragOver={(e) => {
              e.preventDefault();
              setDrag(true);
            }}
            onDragLeave={() => setDrag(false)}
            onDrop={(e) => {
              e.preventDefault();
              setDrag(false);
              choose(e.dataTransfer.files[0]);
            }}
          >
            <Upload size={22} />
            <strong>Kéo thả video vào đây hoặc chọn từ máy</strong>
            <span className="small muted">MP4, MOV, WebM · tối đa 500 MB</span>
          </div>
          {error && <div className="notice red small mt-s">{error}</div>}
          <p className="small muted mt-s">
            Video được xử lý để phát trên mọi thiết bị, thường mất vài phút. Sinh viên chỉ xem được sau khi xử lý xong và bài được
            công bố.
          </p>
        </>
      ) : (
        <div className="stack">
          <div className="upload-card">
            <div className="row" style={{ gap: 12 }}>
              <span className="icon-box red-soft">
                <Video size={16} />
              </span>
              <div className="grow">
                <div className="strong ellipsis">{upload.fileName}</div>
                <div className="small muted">
                  {upload.status === "error" ? upload.error : upload.status === "done" ? `${uploadProgressText(upload)} · Đã tải xong` : uploadProgressText(upload)}
                </div>
              </div>
              {upload.status === "uploading" && (
                <button className="link small" onClick={onCancel}>
                  Hủy tải
                </button>
              )}
            </div>
            <div className="row mt-s" style={{ gap: 10 }}>
              <div className="progress grow">
                <span style={{ width: `${percent(upload)}%`, background: upload.status === "error" ? "var(--faint)" : undefined }} />
              </div>
              <span className="small strong">{percent(upload)}%</span>
            </div>
          </div>
          <Field label="Tên hiển thị cho sinh viên">
            <input className="input" value={upload.title} maxLength={255} onChange={(e) => setUploadTitle(upload.key, e.target.value)} />
          </Field>
          <p className="small muted">Bạn có thể đóng hộp thoại này, video vẫn tiếp tục tải lên.</p>
        </div>
      )}
      <div className="actions">
        <button className="btn" onClick={onCancel}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || upload?.status !== "done" || !upload.title.trim()}
          onClick={async () => {
            await run(async () => onConfirm());
          }}
        >
          Thêm video
        </button>
      </div>
    </>
  );
}
