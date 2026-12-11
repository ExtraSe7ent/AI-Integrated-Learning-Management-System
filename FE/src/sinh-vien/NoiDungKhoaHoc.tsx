import { openExternal } from "../shared/native";
import { useEffect, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { ArrowRight, ArrowUp, Check, ChevronDown, ChevronLeft, ChevronUp, Download, Eye, ExternalLink, FileText, Link2, Lock, Play, Sparkles, Video } from "lucide-react";
import { lessonApi, studentApi, studyAssistApi } from "../api/endpoints";
import { openFile, sendKeepalive } from "../api/client";
import type { Activity, CourseOutline, ReferenceView, StudentLesson, TutorAnswer, VideoChapterDesc, WatchInfo } from "../api/types";
import { SlideViewer } from "../shared/SlideViewer";
import { SlideDescriptionPanel, VideoDescriptionPanel } from "../shared/DescriptionPanel";
import { Empty, Loading, Progress, useLoad } from "../shared/UI";
import { bytes, date } from "../shared/format";
import { VideoPlayer, VideoThumb, durationLabel, providerName, sourceLabel, type VideoProgress } from "../shared/VideoPlayer";
import { PostClass, PreClass } from "./BaiTap";

type Key = Activity["key"];

/** Trang nội dung khóa học của sinh viên (mục 2.3 – 2.7, Hình 11 – 21). */
export function NoiDungKhoaHoc() {
  const { courseId = "" } = useParams();
  return <CoursePage load={() => studentApi.outline(courseId)} lessonLoader={studentApi.lesson} />;
}

/** "Xem như sinh viên" của giảng viên (mục 3.6 bước 1): cùng giao diện, không ghi nhận tiến độ. */
export function XemNhuSinhVien() {
  const { lessonId = "" } = useParams();
  const navigate = useNavigate();
  const [courseId, setCourseId] = useState<string>();
  const exit = () => {
    if (courseId) navigate(`/giang-vien/khoa-hoc/${courseId}?bai=${lessonId}`);
    else navigate(-1);
  };
  return (
    <>
      <div className="notice blue mb">
        <Eye size={16} /> Chế độ xem thử với tài khoản "Sinh viên xem thử": bài hiển thị đúng như sinh viên sẽ thấy, thao tác không được
        ghi nhận.
        <button className="link" style={{ marginLeft: "auto" }} onClick={exit}>
          Thoát xem thử
        </button>
      </div>
      <CoursePage
        load={() => lessonApi.previewOutline(lessonId)}
        lessonLoader={lessonApi.previewLesson}
        preview
        fixedLesson={lessonId}
        onCourse={setCourseId}
      />
    </>
  );
}

function CoursePage({
  load,
  lessonLoader,
  preview,
  fixedLesson,
  onCourse,
}: {
  load: () => Promise<CourseOutline>;
  lessonLoader: (id: string) => Promise<StudentLesson>;
  preview?: boolean;
  fixedLesson?: string;
  onCourse?: (courseId: string) => void;
}) {
  const [params, setParams] = useSearchParams();
  const outline = useLoad(load, []);
  const lessons = outline.data?.lessons ?? [];
  const lessonId = params.get("bai") ?? fixedLesson ?? lessons[0]?.id;
  const key = (params.get("muc") as Key) ?? "SLIDE";
  const lesson = useLoad(() => (lessonId ? lessonLoader(lessonId) : Promise.resolve(undefined)), [lessonId]);
  const [open, setOpen] = useState<Record<string, boolean>>({});
  const [panel, setPanel] = useState<"outline" | "assistant">("outline");
  const [finished, setFinished] = useState(false);
  const [progress, setProgress] = useState<number>();

  useEffect(() => {
    if (lessonId) setOpen((o) => ({ ...o, [lessonId]: true }));
    setFinished(false);
  }, [lessonId]);
  useEffect(() => {
    if (outline.data) setProgress(outline.data.progress);
  }, [outline.data]);
  useEffect(() => {
    if (outline.data) onCourse?.(outline.data.course.id);
  }, [outline.data]);

  if (!outline.data) return <Loading error={outline.error} />;
  if (lessons.length === 0)
    return <Empty title="Khóa học chưa có bài học nào được công bố">Giảng viên sẽ công bố bài học sớm.</Empty>;

  const go = (lesson: string, activity: Key) => setParams({ bai: lesson, muc: activity });
  const current = lessons.find((l) => l.id === lessonId);
  const refresh = () => outline.reload();

  return (
    <div className="course-page">
      <section className="main-col">
        <div className="row between" style={{ alignItems: "flex-start" }}>
          <div>
            <div className="crumbs">
              {outline.data.course.code} · {outline.data.course.name}
            </div>
            <div className="title-red">{current?.title ?? lesson.data?.title}</div>
          </div>
          {!preview && (
            <div style={{ width: 220 }}>
              <div className="row between small">
                <span className="muted">Tiến độ khóa học</span>
                <span className="strong">{progress ?? 0}%</span>
              </div>
              <Progress value={progress ?? 0} />
            </div>
          )}
        </div>
        <div className="mt">
          {!lesson.data ? (
            <Loading error={lesson.error} />
          ) : (
            <ActivityView
              lesson={lesson.data}
              activity={key}
              preview={preview}
              finished={finished || lesson.data.slideDone}
              onSlidePage={async (page) => {
                if (preview) return;
                const result = await studentApi.slideProgress(lesson.data!.id, page).catch(() => undefined);
                if (result?.justCompleted) {
                  setFinished(true);
                  setProgress(result.courseProgress);
                  refresh();
                }
              }}
              onGo={(k) => go(lesson.data!.id, k)}
              onChanged={refresh}
            />
          )}
        </div>
      </section>
      <aside className="side-col">
        <div className="side-col-header">
          <div className="tabs" style={{ marginBottom: 0, flex: 1 }}>
            <button className={panel === "outline" ? "on" : ""} onClick={() => setPanel("outline")}>
              Nội dung bài học
            </button>
            {!preview && (
              <button className={panel === "assistant" ? "on" : ""} onClick={() => setPanel("assistant")}>
                <Sparkles size={16} /> Trợ lý AI
              </button>
            )}
          </div>
        </div>
        {panel === "assistant" && lessonId && lesson.data ? (
          <LessonAssistant lessonId={lessonId} title={lesson.data.title} pages={lesson.data.slide?.pages} />
        ) : (
        lessons.map((l) => {
          const expanded = open[l.id];
          return (
            <div key={l.id} className="outline-lesson">
              <button onClick={() => setOpen((o) => ({ ...o, [l.id]: !o[l.id] }))}>
                <span>
                  <span className={l.id === lessonId ? "strong" : ""}>{l.title}</span>
                  <small>
                    {l.doneCount}/{l.totalCount} hoạt động
                  </small>
                </span>
                {expanded ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
              </button>
              {expanded &&
                l.activities.map((a) => (
                  <button
                    key={a.key}
                    className={`activity ${a.locked ? "locked" : ""} ${l.id === lessonId && a.key === key ? "on" : ""}`}
                    onClick={() => !a.locked && go(l.id, a.key)}
                    disabled={a.locked && !preview}
                  >
                    <span className={`box ${a.done ? "done" : ""}`}>{a.done && <Check size={12} />}</span>
                    <span className="grow">
                      <span className="a-title">{a.title}</span>
                      <small>{a.subtitle}</small>
                    </span>
                    {a.locked && <Lock size={14} />}
                  </button>
                ))}
            </div>
          );
        })
        )}
      </aside>
    </div>
  );
}

function ActivityView({
  lesson,
  activity,
  preview,
  finished,
  onSlidePage,
  onGo,
  onChanged,
}: {
  lesson: StudentLesson;
  activity: Key;
  preview?: boolean;
  finished: boolean;
  onSlidePage: (page: number) => void;
  onGo: (key: Key) => void;
  onChanged: () => void;
}) {
  const [slidePage, setSlidePage] = useState(Math.max(1, lesson.slidePage));
  if (activity === "VIDEO") return <Videos videos={lesson.videos ?? []} preview={preview} onChanged={onChanged} videoChapters={lesson.videoChapters} />;
  if (activity === "REFERENCES") return <References refs={lesson.references} preview={preview} onChanged={onChanged} />;
  if ((activity === "PRE" || activity === "POST") && preview)
    return (
      <div className="card">
        <Empty title={activity === "PRE" ? "Bài tập trước lớp" : "Bài tập sau lớp"}>
          Ở chế độ xem thử, câu hỏi không được làm. Xem nội dung câu hỏi ở tab "Câu hỏi" của bài học.
        </Empty>
      </div>
    );
  if (activity === "PRE") return <PreClass lessonId={lesson.id} onChanged={onChanged} />;
  if (activity === "POST") return <PostClass lessonId={lesson.id} onChanged={onChanged} />;
  if (!lesson.slide)
    return (
      <div className="card">
        <Empty title="Chưa có slide cho bài này" icon={<FileText size={36} />}>
          <p>Giảng viên chưa đăng tải slide. Bạn có thể xem tài liệu tham khảo của bài trong lúc chờ.</p>
          <button className="btn primary mt" onClick={() => onGo("REFERENCES")}>
            Xem tài liệu tham khảo
          </button>
        </Empty>
      </div>
    );
  const hasSlideDesc = (lesson.slideDescription && lesson.slideDescription.trim().length > 0) || (lesson.slidePages && lesson.slidePages.length > 0);
  return (
    <SlideViewer
      key={lesson.slide.url}
      slide={lesson.slide}
      startPage={preview ? 1 : Math.max(1, lesson.slidePage)}
      onPage={onSlidePage}
      onPageChange={(p) => setSlidePage(p)}
      finished={finished && !preview}
      title={`Slide bài học · ${lesson.slide.pages ?? 0} trang · ${lesson.slide.minutes} phút`}
      description={hasSlideDesc ? (
        <SlideDescriptionPanel
          summary={lesson.slideDescription}
          pages={lesson.slidePages}
          currentPage={slidePage}
          totalPages={lesson.slide.pages ?? 0}
        />
      ) : undefined}
    />
  );
}

/** Danh sách video bài học (tách riêng khỏi tài liệu tham khảo). */
function Videos({ videos: refs, preview, onChanged, videoChapters }: { videos: ReferenceView[]; preview?: boolean; onChanged: () => void; videoChapters?: VideoChapterDesc[] }) {
  const [params, setParams] = useSearchParams();
  const [opened, setOpened] = useState<Record<string, boolean>>({});
  const [watches, setWatches] = useState<Record<string, WatchInfo>>({});
  if (refs.length === 0) return <div className="card"><Empty title="Bài học chưa có video" icon={<Video size={36} />} /></div>;
  const watchOf = (r: ReferenceView) => watches[r.id] ?? r.watch;
  const playing = refs.find((r) => r.id === params.get("video"));
  const show = (id?: string) => {
    const next = new URLSearchParams(params);
    if (id) next.set("video", id);
    else next.delete("video");
    setParams(next);
  };

  if (playing)
    return (
      <VideoView
        key={playing.id}
        current={playing}
        videos={refs}
        watchOf={watchOf}
        preview={preview}
        onBack={() => show()}
        onShow={show}
        onWatch={(w, first) => {
          setWatches((all) => ({ ...all, [playing.id]: w }));
          if (first && !playing.opened && !opened[playing.id]) {
            setOpened((o) => ({ ...o, [playing.id]: true }));
            onChanged();
          }
        }}
        chapters={videoChapters?.filter((c) => c.referenceId === playing.id)}
      />
    );

  return (
    <div className="card flat">
      <div className="quiz-head">
        <span className="strong">Video bài học</span>
        <span className="muted small">{refs.length} video</span>
      </div>
      {refs.map((r) => (
        <div className="list-item" key={r.id}>
          <VideoThumb video={r.video!} percent={watchOf(r)?.percent} onClick={() => show(r.id)} />
          <div className="grow">
            <div className="strong">{r.title}</div>
            <div className="small muted">
              {sourceLabel(r.video!)}
              {r.video!.durationSeconds ? ` · ${durationLabel(r.video!.durationSeconds)}` : ""} · {watchLabel(watchOf(r))}
            </div>
          </div>
          <button className="btn sm" onClick={() => show(r.id)}>
            <Play size={13} fill="currentColor" /> Xem video
          </button>
        </div>
      ))}
    </div>
  );
}

/** Danh sách tài liệu tham khảo của bài (Hình 12): chỉ tệp và liên kết ngoài (video đã tách riêng). */
function References({ refs, preview, onChanged }: { refs: ReferenceView[]; preview?: boolean; onChanged: () => void }) {
  const [opened, setOpened] = useState<Record<string, boolean>>({});
  const nonVideoRefs = refs.filter((r) => r.kind !== "VIDEO");
  if (nonVideoRefs.length === 0) return <div className="card"><Empty title="Bài học chưa có tài liệu tham khảo" /></div>;
  const mark = async (ref: ReferenceView) => {
    if (preview || ref.opened || opened[ref.id]) return;
    await studentApi.openReference(ref.id).catch(() => undefined);
    setOpened((o) => ({ ...o, [ref.id]: true }));
    onChanged();
  };

  return (
    <div className="card flat">
      <div className="quiz-head">
        <span className="strong">Tài liệu tham khảo</span>
        <span className="muted small">{nonVideoRefs.length} tài liệu</span>
      </div>
      {nonVideoRefs.map((r) => (
        <div className="list-item" key={r.id}>
          <span className="icon-box red-soft">{r.kind === "LINK" ? <Link2 size={16} /> : <FileText size={16} />}</span>
          <div className="grow">
            <div className="strong">{r.title}</div>
            <div className="small muted">
              {r.kind === "LINK" ? "Liên kết ngoài" : `${r.fileName?.split(".").pop()?.toUpperCase()} · ${bytes(r.fileSize)}`}
              {(r.opened || opened[r.id]) && " · Đã mở"}
            </div>
          </div>
          {r.kind === "FILE" && (
            <button
              className="btn ghost sm"
              aria-label="Tải xuống"
              onClick={() => {
                mark(r);
                openFile(`/api/files/references/${r.id}`, r.fileName, true);
              }}
            >
              <Download size={15} />
            </button>
          )}
          <button
            className="btn sm"
            onClick={() => {
              mark(r);
              if (r.kind === "LINK") openExternal(r.url!);
              else openFile(`/api/files/references/${r.id}`, r.fileName);
            }}
          >
            Mở <ExternalLink size={13} />
          </button>
        </div>
      ))}
    </div>
  );
}

function watchLabel(w?: WatchInfo) {
  if (w?.completed) return "Đã xem hết";
  if (w && w.percent > 0) return `Đã xem ${w.percent}%`;
  return "Chưa xem";
}

/** Trình xem video trong trang bài học (mục 2.10, Hình 28 – 30). */
function VideoView({
  current,
  videos,
  watchOf,
  preview,
  onBack,
  onShow,
  onWatch,
  chapters,
}: {
  current: ReferenceView;
  videos: ReferenceView[];
  watchOf: (r: ReferenceView) => WatchInfo | undefined;
  preview?: boolean;
  onBack: () => void;
  onShow: (id: string) => void;
  onWatch: (w: WatchInfo, first: boolean) => void;
  chapters?: VideoChapterDesc[];
}) {
  const video = current.video!;
  const initial = watchOf(current);
  const [ended, setEnded] = useState(false);
  const [sent, setSent] = useState(false);
  const [currentSeconds, setCurrentSeconds] = useState(0);
  const others = videos.filter((v) => v.id !== current.id);
  const next = videos[videos.findIndex((v) => v.id === current.id) + 1];
  const start = initial && !initial.completed ? initial.positionSeconds : 0;
  const hasChapters = chapters && chapters.length > 0;

  const save = (p: VideoProgress) => {
    setCurrentSeconds(Math.floor(p.position));
    if (preview) return;
    const body = { positionSeconds: p.position, durationSeconds: p.duration, ended: p.ended };
    if (p.leaving) {
      sendKeepalive(`/api/student/references/${current.id}/video-progress`, body);
      return;
    }
    studentApi
      .videoProgress(current.id, body)
      .then((w) => {
        onWatch(w, !sent);
        setSent(true);
      })
      .catch(() => undefined);
  };

  const videoContent = (
    <div className="card flat">
      <div className="video-top">
        <button className="btn sm sand" onClick={onBack}>
          <ChevronLeft size={15} /> Tài liệu
        </button>
        <Video size={16} className="red" />
        <span className="strong ellipsis">{current.title}</span>
        {video.durationSeconds ? <span className="small muted">{durationLabel(video.durationSeconds)}</span> : null}
        {video.watchUrl && (
          <a className="btn sm" style={{ marginLeft: "auto" }} href={video.watchUrl} target="_blank" rel="noopener noreferrer">
            Mở trên {providerName(video)} <ExternalLink size={13} />
          </a>
        )}
      </div>
      <VideoPlayer video={video} startAt={start} onProgress={save} onEnded={() => setEnded(true)} />
      <div className="video-info">
        <h3>{current.title}</h3>
        <div className="row small muted wrap" style={{ gap: 8 }}>
          <span className="badge sand">{providerName(video)}</span>
          {video.durationSeconds ? <span>{durationLabel(video.durationSeconds)}</span> : null}
          <span>· Thêm {date(current.createdAt)}</span>
          {video.addedBy && <span>· {video.addedBy}</span>}
        </div>
        {video.description && <p className="mt-s">{video.description}</p>}
        {ended && (
          <div className="notice green row between mt-s">
            <span>
              <Check size={15} /> Bạn đã xem hết video này.
            </span>
            {next && (
              <button className="link strong" onClick={() => onShow(next.id)}>
                Xem video tiếp theo
              </button>
            )}
          </div>
        )}
        {others.length > 0 && (
          <>
            <div className="small strong mt">Video khác trong bài</div>
            {others.map((o) => (
              <div className="row mt-s click" key={o.id} onClick={() => onShow(o.id)} style={{ cursor: "pointer" }}>
                <VideoThumb video={o.video!} percent={watchOf(o)?.percent} onClick={() => onShow(o.id)} />
                <div>
                  <div className="strong">{o.title}</div>
                  <div className="small muted">
                    {o.video!.durationSeconds ? `${durationLabel(o.video!.durationSeconds)} · ` : ""}
                    {watchLabel(watchOf(o))}
                  </div>
                </div>
              </div>
            ))}
          </>
        )}
      </div>
    </div>
  );

  if (!hasChapters) return videoContent;

  return (
    <div className="video-desc-wrap">
      {videoContent}
      <VideoDescriptionPanel summary={video.description} chapters={chapters} currentSeconds={currentSeconds} />
    </div>
  );
}

const ASSISTANT_SUGGESTIONS = ["Tóm tắt ý chính của bài này", "Giải thích lại khái niệm khó nhất trong bài", "Cho tôi vài câu hỏi để ôn lại bài này"];

/** Tab "Trợ lý AI" trong trang bài học (Figma 02 · 03 · Bố cục 70-30): chỉ trả lời từ học liệu của bài. */
function LessonAssistant({ lessonId, title, pages }: { lessonId: string; title: string; pages?: number }) {
  const [turns, setTurns] = useState<{ q: string; a: TutorAnswer }[]>([]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  useEffect(() => setTurns([]), [lessonId]);
  const ask = async (text: string) => {
    const q = text.trim();
    if (!q || busy) return;
    setBusy(true);
    setError(undefined);
    try {
      const a = await studyAssistApi.ask(lessonId, q);
      setTurns((t) => [...t, { q, a }]);
      setInput("");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="lesson-assistant">
      <span className="tag gray">
        Đang xem: {title.split(":")[0]}
        {pages ? ` · ${pages} trang` : ""}
      </span>
      {turns.length === 0 ? (
        <>
          <h3>Bạn có câu hỏi về bài học này?</h3>
          <p className="small-13 muted">AI chỉ trả lời dựa trên học liệu của khóa và có thể mắc lỗi. Hãy kiểm tra nguồn.</p>
          {ASSISTANT_SUGGESTIONS.map((s) => (
            <button key={s} className="chat-suggestion" onClick={() => ask(s)} disabled={busy}>
              {s} <ArrowRight size={16} />
            </button>
          ))}
        </>
      ) : (
        <div className="lesson-assistant-thread">
          {turns.map((t, i) => (
            <div key={i}>
              <div className="chat-msg user">{t.q}</div>
              <div className="chat-msg assistant">
                {t.a.answer}
                {t.a.pages.length > 0 && <div className="small-13 muted">Nguồn: trang {t.a.pages.join(", ")}</div>}
              </div>
            </div>
          ))}
        </div>
      )}
      {busy && <p className="small-13 muted">Đang tìm trong học liệu…</p>}
      {error && <div className="notice red">{error}</div>}
      <div className="chat-compose lesson-assistant-input">
        <input className="input" placeholder="Hỏi về nội dung bài học…" value={input} onChange={(e) => setInput(e.target.value)} onKeyDown={(e) => e.key === "Enter" && ask(input)} />
        <button className="btn primary chat-send" disabled={busy || !input.trim()} onClick={() => ask(input)} aria-label="Gửi">
          <ArrowUp size={18} />
        </button>
      </div>
    </div>
  );
}
