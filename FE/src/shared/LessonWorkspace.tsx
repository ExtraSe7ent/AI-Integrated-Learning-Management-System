import { useEffect, useRef, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { ChevronDown, ChevronRight, Download, Eye, FileText, GripVertical, Link2, MessageSquarePlus, PanelRightClose, PanelRightOpen, Plus, Send, Trash2, Upload, X } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import { openFile } from "../api/client";
import type { FeedbackView, LessonDetail, LessonItem, PendingChanges, QuestionView, ReferenceView } from "../api/types";
import { CauHoi } from "../giang-vien/CauHoi";
import { useAccount } from "./AccountProvider";
import { SlideDescriptionPanel, VideoDescriptionPanel } from "./DescriptionPanel";
import { FeedbackDetail, FeedbackRow, needsLeader, openRevised } from "./Feedback";
import { SlideDescriptionEditor } from "./SlideDescriptionEditor";
import { SlideViewer } from "./SlideViewer";
import { VideoDescriptionEditor } from "./VideoDescriptionEditor";
import { Confirm, Empty, Field, Loading, Modal, Tabs, useAction, useLoad, useToast } from "./UI";
import { bytes, date, lastAccess } from "./format";
import { AddVideo } from "./AddVideo";
import { VideoPlayer, VideoThumb, durationLabel, sourceLabel } from "./VideoPlayer";
import { cancel as cancelUpload, checkVideo, onUploadFinished, percent, startUpload, useUploads } from "./videoUploads";

type Side = "lecturer" | "leader";
type Tab = "slide" | "video" | "refs" | "questions" | "students";
type Target = { type: "SLIDE" | "QUESTION" | "REFERENCE"; id?: string; label: string };

/**
 * Trang nội dung khóa học của giảng viên (mục 3.3 – 3.6, Hình 30 – 36) và chế độ rà soát của trưởng nhóm HP
 * (mục 4.3 – 4.4, Hình 50 – 53): bảng "Bài học" bên phải, các tab Slide, Tài liệu tham khảo, Câu hỏi, Sinh viên.
 */
export function LessonWorkspace({ courseId, side }: { courseId: string; side: Side }) {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const { account } = useAccount();
  const lessons = useLoad(() => lessonApi.list(courseId), [courseId]);
  const lessonId = params.get("bai") ?? lessons.data?.[0]?.id;
  const tab = (params.get("tab") as Tab) ?? "slide";
  const detail = useLoad(() => (lessonId ? lessonApi.detail(lessonId) : Promise.resolve(undefined)), [lessonId]);
  const feedback = useLoad(() => (lessonId ? lessonApi.feedback(lessonId) : Promise.resolve([] as FeedbackView[])), [lessonId]);
  const [panel, setPanel] = useState<"lessons" | "feedback">(params.get("gopy") ? "feedback" : "lessons");
  const [sideOpen, setSideOpen] = useState(true);
  const [adding, setAdding] = useState(false);
  const [updating, setUpdating] = useState<PendingChanges>();
  const [composing, setComposing] = useState<Target>();
  const [openFeedback, setOpenFeedback] = useState<string | undefined>(params.get("gopy") ?? undefined);
  const [slidePage, setSlidePage] = useState(1);
  const { run, busy } = useAction();
  const toast = useToast();

  const set = (changes: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next, { replace: true });
  };
  const refresh = () => {
    lessons.reload();
    detail.reload();
    feedback.reload();
  };

  if (!lessons.data) return <Loading error={lessons.error} />;
  const d = detail.data;
  const lecturer = side === "lecturer";
  const pending = d?.lesson.pendingChanges ?? 0;
  const published = d?.lesson.status === "PUBLISHED";

  const header = d && (
    <>
      <div className="crumbs">
        <Link to={lecturer ? "/giang-vien/khoa-hoc" : "/truong-nhom-hp/chuan-hoa"}>{lecturer ? "Khóa giảng dạy" : "Chuẩn hoá"}</Link>
        <ChevronRight size={14} />
        <span className="here">
          {d.courseCode} · {d.courseName}
        </span>
      </div>
      <div className="row between wrap" style={{ alignItems: "flex-start" }}>
        <div>
          <div className="lesson-h">{d.lesson.title}</div>
          <div className="lesson-meta">
            {published ? <span className="tag green">Đã công bố</span> : <span className="tag">{lecturer ? "Nháp" : "Nháp · GV chưa công bố"}</span>}
            <span className="muted">Cập nhật {date(d.lesson.updatedAt)}</span>
            {!lecturer && <span className="tag gray">{d.lecturerName}</span>}
            {lecturer && !published && <span className="muted">· Sinh viên chưa thấy bài này</span>}
            {lecturer && pending > 0 && <span className="badge amber">Có {pending} thay đổi chưa lưu</span>}
          </div>
        </div>
        {lecturer && (
          <div className="row">
            <button className="btn" onClick={() => navigate(`/giang-vien/xem-nhu-sinh-vien/${d.lesson.id}`)}>
              <Eye size={15} /> Xem như sinh viên
            </button>
            {published ? (
              <button
                className="btn primary"
                disabled={pending === 0 || busy}
                onClick={async () => {
                  const changes = await run(() => lessonApi.pending(d.lesson.id));
                  if (changes) setUpdating(changes);
                }}
              >
                Cập nhật
              </button>
            ) : (
              <button
                className="btn primary"
                disabled={busy}
                title={d.slide ? undefined : "Cần có slide trước khi công bố bài."}
                onClick={async () => {
                  if (await run(() => lessonApi.publish(d.lesson.id), "Đã công bố bài học")) refresh();
                }}
              >
                Công bố
              </button>
            )}
          </div>
        )}
      </div>
    </>
  );

  return (
    <div className={`course-page ${sideOpen ? "" : "side-collapsed"}`}>
      <section className="main-col">
        {lessons.data.length === 0 ? (
          <Empty title="Khóa học này chưa có bài học nào">
            {lecturer ? (
              <button className="btn primary mt" onClick={() => setAdding(true)}>
                Tạo bài học đầu tiên
              </button>
            ) : (
              "Giảng viên chưa tạo bài học nào."
            )}
          </Empty>
        ) : !d ? (
          <Loading error={detail.error} />
        ) : (
          <>
            {header}
            <div className="mt">
              <Tabs<Tab>
                value={tab}
                onChange={(t) => set({ tab: t })}
                tabs={[
                  { key: "slide", label: "Slide" },
                  { key: "video", label: "Video", count: d.references.filter((r) => r.kind === "VIDEO" && r.pendingAction !== "DELETE").length },
                  { key: "refs", label: "Tài liệu tham khảo", count: d.references.filter((r) => r.kind !== "VIDEO" && r.pendingAction !== "DELETE").length },
                  { key: "questions", label: "Câu hỏi", count: d.lesson.questionCount },
                  ...(lecturer ? [{ key: "students" as Tab, label: "Sinh viên", count: d.studentCount }] : []),
                ]}
              />
            </div>
            {tab === "slide" && (
              <SlideTab
                d={d}
                side={side}
                onChanged={refresh}
                onPage={setSlidePage}
                onFeedback={() => setComposing({ type: "SLIDE", label: `Slide · Trang ${slidePage}` })}
              />
            )}
            {tab === "video" && (
              <VideoTab
                d={d}
                side={side}
                onChanged={refresh}
                onFeedback={(r) => setComposing({ type: "REFERENCE", id: r.id, label: `Video · ${r.title}` })}
              />
            )}
            {tab === "refs" && (
              <ReferencesTab
                d={d}
                side={side}
                onChanged={refresh}
                onFeedback={(r) => setComposing({ type: "REFERENCE", id: r.id, label: `Tài liệu · ${r.title}` })}
              />
            )}
            {tab === "questions" && (
              <CauHoi
                lessonId={d.lesson.id}
                slideName={d.slide?.fileName}
                editable={lecturer}
                onChanged={refresh}
                onFeedback={
                  lecturer
                    ? undefined
                    : (q: QuestionView) =>
                        setComposing({
                          type: "QUESTION",
                          id: q.id,
                          label: `Câu hỏi · Câu ${q.number} (${q.phase === "PRE" ? "Trước giờ học" : "Sau giờ học"})`,
                        })
                }
              />
            )}
            {tab === "students" && lecturer && <StudentsTab lessonId={d.lesson.id} />}
          </>
        )}
      </section>

      {sideOpen ? (
        <aside className="side-col">
          <div className="side-col-header">
            <div className="tabs" style={{ marginBottom: 0, flex: 1 }}>
              <button className={panel === "lessons" ? "on" : ""} onClick={() => setPanel("lessons")}>
                Bài học
              </button>
              <button className={panel === "feedback" ? "on" : ""} onClick={() => setPanel("feedback")}>
                Góp ý <span className="num">{(feedback.data ?? []).filter((f) => f.status !== "CLOSED").length}</span>
              </button>
            </div>
            <button className="row-action" onClick={() => setSideOpen(false)} title="Thu gọn" aria-label="Thu gọn">
              <PanelRightClose size={18} />
            </button>
          </div>
          {panel === "lessons" ? (
            <LessonList
              courseId={courseId}
              lessons={lessons.data}
              selected={lessonId}
              editable={lecturer}
              onSelect={(id) => set({ bai: id, gopy: undefined })}
              onAdd={() => setAdding(true)}
              onReordered={lessons.reload}
            />
          ) : (
            <FeedbackPanel
              items={feedback.data ?? []}
              side={side}
              courseId={courseId}
              onOpen={setOpenFeedback}
            />
          )}
        </aside>
      ) : (
        <aside className="side-col mini">
          <button className="side-expand-btn" onClick={() => setSideOpen(true)} title="Mở panel bài học">
            <PanelRightOpen size={16} />
          </button>
          {lessons.data.map((l, i) => (
            <button
              key={l.id}
              className={`side-mini-dot ${l.id === lessonId ? "active" : ""}`}
              onClick={() => set({ bai: l.id, gopy: undefined })}
              title={l.title}
            >
              <span className={`dot ${l.status === "PUBLISHED" ? "green" : ""}`} />
              <span>{i + 1}</span>
            </button>
          ))}
          {lecturer && (
            <button className="side-mini-dot add" onClick={() => setAdding(true)} title="Thêm bài học">+</button>
          )}
        </aside>
      )}

      {adding && (
        <AddLesson
          courseId={courseId}
          onClose={() => setAdding(false)}
          onCreated={(l) => {
            setAdding(false);
            lessons.reload();
            set({ bai: l.id, tab: "slide" });
          }}
        />
      )}
      {updating && d && (
        <Confirm
          title="Cập nhật bài đã công bố?"
          confirm="Cập nhật"
          cancel="Quay lại chỉnh sửa"
          busy={busy}
          onClose={() => setUpdating(undefined)}
          onConfirm={async () => {
            if (await run(() => lessonApi.apply(d.lesson.id), "Đã cập nhật bài học cho sinh viên")) {
              setUpdating(undefined);
              refresh();
            }
          }}
        >
          <p>
            {updating.changes.length} thay đổi sẽ áp dụng ngay cho {updating.affectedStudents} sinh viên
            {updating.attemptsToRegrade > 0 ? `, ${updating.attemptsToRegrade} bài làm sẽ được chấm lại` : ""}.
          </p>
          <ul style={{ paddingLeft: 18 }}>
            {updating.changes.map((c, i) => (
              <li key={i}>
                <strong>{c.label}</strong>: {c.detail}
              </li>
            ))}
          </ul>
          {updating.openFeedback > 0 && (
            <div className="notice amber mt">
              Bài còn {updating.openFeedback} góp ý học liệu chưa xử lý. Bạn nên xử lý góp ý trước khi cập nhật.
            </div>
          )}
        </Confirm>
      )}
      {composing && d && (
        <ComposeFeedback
          d={d}
          target={composing}
          onClose={() => setComposing(undefined)}
          onSent={() => {
            setComposing(undefined);
            toast(`Đã gửi góp ý cho ${d.lecturerName}`);
            feedback.reload();
            setPanel("feedback");
          }}
        />
      )}
      {openFeedback && (
        <FeedbackDetail
          id={openFeedback}
          side={side}
          me={account?.id}
          files={d ? [d.slide?.fileName, d.pendingSlide?.fileName, ...d.references.map((r) => r.fileName)].filter((x): x is string => !!x) : []}
          onOpenMaterial={(f) => {
            if (side === "leader" && f.status === "FIXED" && f.revisedFileName && d) {
              openRevised(f.revisedFileName, d.pendingSlide?.url ?? d.slide?.url, d.references);
              return;
            }
            setOpenFeedback(undefined);
            set({ bai: f.lessonId, tab: f.targetType === "SLIDE" ? "slide" : f.targetType === "QUESTION" ? "questions" : "refs", gopy: undefined });
          }}
          onClose={() => {
            setOpenFeedback(undefined);
            set({ gopy: undefined });
          }}
          onChanged={() => {
            feedback.reload();
            lessons.reload();
          }}
        />
      )}
    </div>
  );
}

function LessonList({
  courseId,
  lessons,
  selected,
  editable,
  onSelect,
  onAdd,
  onReordered,
}: {
  courseId: string;
  lessons: LessonItem[];
  selected?: string;
  editable: boolean;
  onSelect: (id: string) => void;
  onAdd: () => void;
  onReordered: () => void;
}) {
  const [order, setOrder] = useState(lessons);
  const [dragging, setDragging] = useState<string>();
  const [over, setOver] = useState<string>();
  const { run } = useAction();
  useEffect(() => setOrder(lessons), [lessons]);

  const drop = async (targetId: string) => {
    if (!dragging || dragging === targetId) return;
    const ids = order.map((l) => l.id).filter((id) => id !== dragging);
    ids.splice(ids.indexOf(targetId), 0, dragging);
    setOrder(ids.map((id) => order.find((l) => l.id === id)!));
    await run(() => lessonApi.reorder(courseId, ids), "Đã đổi thứ tự bài học");
    onReordered();
  };

  return (
    <div>
      {order.map((l) => (
        <div key={l.id} className="lesson-row-wrap">
        <div
          className={`lesson-row ${l.id === selected ? "on" : ""} ${over === l.id ? "drag-over" : ""}`}
          onClick={() => onSelect(l.id)}
          draggable={editable}
          onDragStart={() => setDragging(l.id)}
          onDragOver={(e) => {
            e.preventDefault();
            setOver(l.id);
          }}
          onDragLeave={() => setOver(undefined)}
          onDrop={() => {
            setOver(undefined);
            drop(l.id);
          }}
        >
          {editable && <GripVertical size={15} className="grip" aria-label="Kéo để đổi thứ tự" />}
          <div className="grow">
            <div className="row between">
              <span className="lesson-title">{l.title}</span>
              {l.openFeedback > 0 && <span className="feedback-dot" title={`${l.openFeedback} góp ý chưa xử lý`} />}
            </div>
            <div className="lesson-status">
              <span className={`status-dot ${l.status === "PUBLISHED" ? "green" : ""}`} />
              {l.status === "PUBLISHED"
                ? `Đã công bố · ${l.hasSlide ? `${l.slidePages ?? 0} trang` : "Chưa có slide"} · ${l.questionCount} câu hỏi`
                : editable
                  ? `Nháp · ${l.hasSlide ? `${l.slidePages ?? 0} trang` : "Chưa có slide"} · ${l.questionCount} câu hỏi`
                  : "Nháp · GV chưa công bố"}
            </div>
          </div>
        </div>
        </div>
      ))}
      {editable && (
        <button className="btn ghost" style={{ margin: 10, color: "var(--red)" }} onClick={onAdd}>
          <Plus size={15} /> Thêm bài học
        </button>
      )}
    </div>
  );
}

function FeedbackPanel({ items, side, courseId, onOpen }: { items: FeedbackView[]; side: Side; courseId: string; onOpen: (id: string) => void }) {
  const [filter, setFilter] = useState<"all" | "todo">("all");
  const todo = items.filter((f) => (side === "leader" ? needsLeader(f) : f.status === "OPEN"));
  const shown = filter === "all" ? items : todo;
  return (
    <div>
      <div className="fb-filters">
        <button className={`chip ${filter === "all" ? "on" : ""}`} onClick={() => setFilter("all")}>
          Tất cả {items.length}
        </button>
        <button className={`chip ${filter === "todo" ? "on" : ""}`} onClick={() => setFilter("todo")}>
          Cần xử lý {todo.length}
        </button>
      </div>
      {shown.length === 0 && <p className="muted small" style={{ padding: "0 16px" }}>Chưa có góp ý.</p>}
      {shown.map((f) => (
        <FeedbackRow key={f.id} f={f} side={side} onOpen={() => onOpen(f.id)} />
      ))}
      {side === "lecturer" && (
        <div style={{ padding: 14 }}>
          <Link className="link small" to={`/giang-vien/khoa-hoc/${courseId}/gop-y`}>
            Xem tất cả góp ý
          </Link>
        </div>
      )}
    </div>
  );
}

function useUpload(onFile: (file: File) => void, accept: string) {
  const input = useRef<HTMLInputElement>(null);
  const element = (
    <input
      ref={input}
      type="file"
      accept={accept}
      hidden
      onChange={(e) => {
        const file = e.target.files?.[0];
        if (file) onFile(file);
        e.target.value = "";
      }}
    />
  );
  return { element, open: () => input.current?.click() };
}

function SlideTab({ d, side, onChanged, onPage, onFeedback }: { d: LessonDetail; side: Side; onChanged: () => void; onPage: (p: number) => void; onFeedback: () => void }) {
  const { run, busy } = useAction();
  const [editorPage, setEditorPage] = useState(1);
  const upload = useUpload(async (file) => {
    if (file.size > 50 * 1024 * 1024) {
      await run(() => Promise.reject(new Error("Tệp vượt quá dung lượng cho phép (tối đa 50 MB).")));
      return;
    }
    if (await run(() => lessonApi.uploadSlide(d.lesson.id, file), d.lesson.status === "PUBLISHED" ? "Đã thay slide, bấm Cập nhật để áp dụng" : "Đã tải slide lên")) onChanged();
  }, ".pdf,.pptx");
  const lecturer = side === "lecturer";
  const shown = lecturer && d.pendingSlide ? d.pendingSlide : d.slide;

  if (!shown)
    return (
      <div className="card">
        {upload.element}
        <Empty title="Bài này chưa có slide" icon={<FileText size={36} />}>
          {lecturer ? (
            <>
              <p>Tải lên tệp PDF hoặc PPTX (tối đa 50 MB). Cần có slide trước khi công bố bài.</p>
              <button className="btn primary mt" disabled={busy} onClick={upload.open}>
                <Upload size={15} /> {busy ? "Đang tải lên…" : "Tải slide lên"}
              </button>
            </>
          ) : (
            <p>Giảng viên chưa tải slide cho bài này.</p>
          )}
        </Empty>
      </div>
    );
  return (
    <>
      {upload.element}
      {lecturer && d.pendingSlide && (
        <div className="notice amber mb">Slide mới "{d.pendingSlide.fileName}" chưa áp dụng cho sinh viên. Bấm "Cập nhật" để áp dụng.</div>
      )}
      <SlideViewer
        key={shown.url}
        slide={shown}
        controlledPage={editorPage}
        onPageChange={(p) => { onPage(p); setEditorPage(p); }}
        title={shown.fileName}
        actions={
          lecturer ? (
            <button className="btn sm" disabled={busy} onClick={upload.open}>
              <Upload size={14} /> Thay slide
            </button>
          ) : (
            <button className="btn sm" onClick={onFeedback}>
              <MessageSquarePlus size={16} /> Góp ý trang này
            </button>
          )
        }
        description={
          lecturer ? (
            <SlideDescriptionEditor
              lessonId={d.lesson.id}
              totalPages={shown.pages ?? 0}
              currentPage={editorPage}
              onPageSelect={setEditorPage}
              onSaved={onChanged}
            />
          ) : (
            <SlideDescriptionReadonly lessonId={d.lesson.id} currentPage={editorPage} totalPages={shown.pages ?? 0} />
          )
        }
      />
    </>
  );
}

/** Tab "Tài liệu tham khảo" (mục 3.4, 3.11; Hình 34, 51 – 55): video ở đầu, tệp và liên kết ngoài, vùng kéo thả. */
function VideoTab({ d, side, onChanged, onFeedback }: { d: LessonDetail; side: Side; onChanged: () => void; onFeedback: (r: ReferenceView) => void }) {
  const { run, busy } = useAction();
  const toast = useToast();
  const [addingVideo, setAddingVideo] = useState<{ file?: File }>();
  const [removing, setRemoving] = useState<ReferenceView>();
  const [watching, setWatching] = useState<ReferenceView>();
  const [retry, setRetry] = useState<ReferenceView>();
  const uploads = useUploads().filter((u) => u.lessonId === d.lesson.id);
  const lecturer = side === "lecturer";
  const changed = useRef(onChanged);
  changed.current = onChanged;
  const videos = d.references.filter((r) => r.kind === "VIDEO");
  const processing = videos.some((r) => r.video?.status === "PROCESSING");

  useEffect(() => onUploadFinished((lessonId) => lessonId === d.lesson.id && changed.current()), [d.lesson.id]);
  useEffect(() => {
    if (!processing) return;
    const timer = window.setInterval(() => changed.current(), 4000);
    return () => window.clearInterval(timer);
  }, [processing]);

  const reupload = useUpload((file) => {
    if (!retry) return;
    const problem = checkVideo(file);
    if (problem) toast(problem, true);
    else startUpload(d.lesson.id, file, retry.title, retry.id);
    setRetry(undefined);
  }, ".mp4,.m4v,.mov,.webm,video/*");

  return (
    <div className="card flat">
      {reupload.element}
      <div className="quiz-head">
        <span className="strong" style={{ fontSize: 17 }}>Video bài học</span>
        {lecturer && (
          <button className="btn sm primary" onClick={() => setAddingVideo({})}>
            <Plus size={14} /> Thêm video
          </button>
        )}
      </div>
      {videos.length === 0 && uploads.filter((u) => !u.referenceId).length === 0 && (
        <Empty title="Bài học chưa có video">
          {lecturer && <button className="btn primary mt" onClick={() => setAddingVideo({})}>Thêm video đầu tiên</button>}
        </Empty>
      )}
      {uploads
        .filter((u) => !u.referenceId)
        .map((u) => (
          <div className="list-item" key={u.key}>
            <span className="video-thumb pending"><Upload size={18} /></span>
            <div className="grow">
              <span className="strong">{u.title || u.fileName}</span>
              <div className="small muted">{u.status === "error" ? u.error : `Đang tải lên ${percent(u)}% · ${bytes(u.size)}`}</div>
            </div>
            {u.status === "uploading" && (
              <button className="btn ghost sm" onClick={() => cancelUpload(u.key)}>Hủy tải</button>
            )}
          </div>
        ))}
      {videos.map((r) => {
        const v = r.video;
        const again = uploads.find((u) => u.referenceId === r.id);
        return (
          <div className="list-item" key={r.id} style={r.pendingAction === "DELETE" ? { opacity: 0.55 } : undefined}>
            {v && <VideoThumb video={v} onClick={v.status === "READY" ? () => setWatching(r) : undefined} />}
            <div className="grow">
              <div className="row">
                <span className="strong">{r.title}</span>
                {r.pendingAction === "CREATE" && <span className="badge green">Mới</span>}
                {r.pendingAction === "DELETE" && <span className="badge red">Sẽ xóa</span>}
              </div>
              <div className="small muted">{videoSubtitle(r)}</div>
            </div>
            {v && v.status === "PROCESSING" && <span className="badge amber">↻ Đang xử lý</span>}
            {v && v.status === "FAILED" && !again && <span className="badge red">! Lỗi xử lý</span>}
            {again && <span className="small muted">{again.status === "error" ? again.error : `Đang tải lại ${percent(again)}%`}</span>}
            {lecturer && v?.status === "FAILED" && !again && (
              <button className="link small" onClick={() => { setRetry(r); reupload.open(); }}>Tải lại</button>
            )}
            {lecturer && (!v || v.status === "READY") && (
              <span className="small muted">{r.openedCount}/{r.totalStudents} sinh viên đã xem</span>
            )}
            {lecturer && r.pendingAction !== "DELETE" && (
              <button className="btn ghost sm" onClick={() => setRemoving(r)}><Trash2 size={15} /> Xóa</button>
            )}
            {!lecturer && (
              <button className="btn sm" onClick={() => onFeedback(r)}><MessageSquarePlus size={14} /> Góp ý</button>
            )}
          </div>
        );
      })}
      {addingVideo && (
        <AddVideo
          lessonId={d.lesson.id}
          initialFile={addingVideo.file}
          onClose={() => setAddingVideo(undefined)}
          onAdded={(message) => { setAddingVideo(undefined); toast(message); onChanged(); }}
        />
      )}
      {watching?.video && (
        <Modal title={watching.title} onClose={() => setWatching(undefined)} wide>
          <div className="video-desc-wrap mt-s">
            <div style={{ flex: 1, minWidth: 0 }}>
              <VideoPlayer video={watching.video} />
            </div>
            {lecturer ? (
              <div className="desc-panel" style={{ width: 340, flexShrink: 0, borderLeft: "1px solid var(--line)", overflowY: "auto", maxHeight: 600 }}>
                <VideoDescriptionEditor
                  referenceId={watching.id}
                  chapters={watching.video.streamUrl ? [] : []}
                  onSaved={onChanged}
                />
              </div>
            ) : (
              <VideoChapterReadonly referenceId={watching.id} />
            )}
          </div>
        </Modal>
      )}
      {removing && (
        <Confirm title="Xóa video?" confirm="Xóa" danger busy={busy} onClose={() => setRemoving(undefined)}
          onConfirm={async () => {
            await run(() => lessonApi.deleteReference(removing.id), "Đã gỡ video khỏi bài");
            setRemoving(undefined); onChanged();
          }}>
          Video "{removing.title}" sẽ bị gỡ khỏi bài
          {d.lesson.status === "PUBLISHED" && removing.pendingAction !== "CREATE" ? " khi bạn bấm Cập nhật" : ""}.
        </Confirm>
      )}
    </div>
  );
}

function ReferencesTab({ d, side, onChanged, onFeedback }: { d: LessonDetail; side: Side; onChanged: () => void; onFeedback: (r: ReferenceView) => void }) {
  const { run, busy } = useAction();
  const [linking, setLinking] = useState(false);
  const [menu, setMenu] = useState(false);
  const [removing, setRemoving] = useState<ReferenceView>();
  const [drag, setDrag] = useState(false);
  const lecturer = side === "lecturer";

  const send = async (file: File) => {
    if (await run(() => lessonApi.addFile(d.lesson.id, file), "Đã tải tài liệu lên")) onChanged();
  };
  const upload = useUpload(send, "*");
  const shown = d.references.filter((r) => r.kind !== "VIDEO");

  return (
    <div className="card flat">
      {upload.element}
      <div className="quiz-head">
        <span className="strong" style={{ fontSize: 17 }}>Tài liệu tham khảo của bài</span>
        {lecturer && (
          <div style={{ position: "relative" }}>
            <button className="btn sm primary" onClick={() => setMenu((m) => !m)} aria-expanded={menu}>
              <Plus size={14} /> Thêm tài liệu <ChevronDown size={14} />
            </button>
            {menu && (
              <div className="menu add-menu" onMouseLeave={() => setMenu(false)}>
                <button
                  onClick={() => {
                    setMenu(false);
                    upload.open();
                  }}
                >
                  <span className="icon-box sm"><Upload size={15} /></span>
                  <span>
                    <span className="strong">Tải file lên</span>
                    <small>PDF, DOCX, PPTX, ZIP</small>
                  </span>
                </button>
                <button
                  onClick={() => {
                    setMenu(false);
                    setLinking(true);
                  }}
                >
                  <span className="icon-box sm"><Link2 size={15} /></span>
                  <span>
                    <span className="strong">Thêm liên kết ngoài</span>
                    <small>Trang web, bài viết, tài liệu online</small>
                  </span>
                </button>
              </div>
            )}
          </div>
        )}
      </div>
      {shown.length === 0 && <Empty title="Bài học chưa có tài liệu tham khảo" />}
      {shown.map((r) => (
        <div className="list-item" key={r.id} style={r.pendingAction === "DELETE" ? { opacity: 0.55 } : undefined}>
          <span className="icon-box">{r.kind === "LINK" ? <Link2 size={16} /> : <FileText size={16} />}</span>
          <div className="grow">
            <div className="row">
              <span className="strong">{r.title}</span>
              {r.pendingAction === "CREATE" && <span className="badge green">Mới</span>}
              {r.pendingAction === "DELETE" && <span className="badge red">Sẽ xóa</span>}
            </div>
            <div className="small muted">{r.kind === "LINK" ? `Liên kết ngoài · Thêm ${date(r.createdAt)}` : `${r.fileName?.split(".").pop()?.toUpperCase()} · ${bytes(r.fileSize)} · Tải lên ${date(r.createdAt)}`}</div>
          </div>
          {lecturer && (
            <span className="small muted">
              {r.openedCount}/{r.totalStudents} sinh viên đã mở
            </span>
          )}
          <button
            className="btn sm"
            onClick={() => (r.kind === "LINK" ? window.open(r.url, "_blank", "noopener") : openFile(`/api/files/references/${r.id}`, r.fileName))}
          >
            Mở
          </button>
          {r.kind === "FILE" && (
            <button className="btn ghost sm" aria-label="Tải xuống" onClick={() => openFile(`/api/files/references/${r.id}`, r.fileName, true)}>
              <Download size={15} />
            </button>
          )}
          {lecturer && r.pendingAction !== "DELETE" && (
            <button className="btn ghost sm" onClick={() => setRemoving(r)}>
              <Trash2 size={15} /> Xóa
            </button>
          )}
          {!lecturer && (
            <button className="btn sm" onClick={() => onFeedback(r)}>
              <MessageSquarePlus size={14} /> Góp ý
            </button>
          )}
        </div>
      ))}
      {lecturer && (
        <div
          className={`dropzone ${drag ? "on" : ""}`}
          style={{ margin: 16 }}
          onClick={upload.open}
          onDragOver={(e) => {
            e.preventDefault();
            setDrag(true);
          }}
          onDragLeave={() => setDrag(false)}
          onDrop={(e) => {
            e.preventDefault();
            setDrag(false);
            const file = e.dataTransfer.files[0];
            if (file) send(file);
          }}
        >
          <Upload size={20} />
          <strong>Kéo thả file vào đây, hoặc chọn từ máy</strong>
          <span className="small muted">PDF, DOCX, PPTX, ZIP tối đa 50 MB</span>
        </div>
      )}
      {linking && <AddLink lessonId={d.lesson.id} onClose={() => setLinking(false)} onAdded={() => { setLinking(false); onChanged(); }} />}
      {removing && (
        <Confirm
          title="Xóa tài liệu?"
          confirm="Xóa"
          danger
          busy={busy}
          onClose={() => setRemoving(undefined)}
          onConfirm={async () => {
            await run(() => lessonApi.deleteReference(removing.id), "Đã gỡ tài liệu khỏi bài");
            setRemoving(undefined);
            onChanged();
          }}
        >
          Tài liệu "{removing.title}" sẽ bị gỡ khỏi bài
          {d.lesson.status === "PUBLISHED" && removing.pendingAction !== "CREATE" ? " khi bạn bấm Cập nhật" : ""}.
        </Confirm>
      )}
    </div>
  );
}

/** "Video YouTube · 10:24 · Thêm 03/12/2026", "Video tải lên · MP4 · 86 MB · Sinh viên xem được sau khi xử lý xong". */
function videoSubtitle(r: ReferenceView) {
  const v = r.video!;
  if (v.source !== "UPLOAD") return `${sourceLabel(v, true)}${v.durationSeconds ? ` · ${durationLabel(v.durationSeconds)}` : ""} · Thêm ${date(r.createdAt)}`;
  const base = `${sourceLabel(v, true)} · ${r.fileName?.split(".").pop()?.toUpperCase()} · ${bytes(r.fileSize)}`;
  if (v.status === "PROCESSING") return `${base} · Sinh viên xem được sau khi xử lý xong`;
  if (v.status === "FAILED") return `${base} · ${v.statusMessage ?? "Không đọc được định dạng video"}`;
  return `${base}${v.durationSeconds ? ` · ${durationLabel(v.durationSeconds)}` : ""} · Tải lên ${date(r.createdAt)}`;
}

function AddLink({ lessonId, onClose, onAdded }: { lessonId: string; onClose: () => void; onAdded: () => void }) {
  const [title, setTitle] = useState("");
  const [url, setUrl] = useState("https://");
  const { run, busy } = useAction();
  return (
    <Modal title="Thêm liên kết ngoài" onClose={onClose}>
      <div className="stack mt">
        <Field label="Tên tài liệu">
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} />
        </Field>
        <Field label="Địa chỉ liên kết">
          <input className="input" value={url} onChange={(e) => setUrl(e.target.value)} />
        </Field>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || !title.trim() || url.length < 10}
          onClick={async () => {
            if (await run(() => lessonApi.addLink(lessonId, title, url), "Đã thêm liên kết")) onAdded();
          }}
        >
          Thêm
        </button>
      </div>
    </Modal>
  );
}

function StudentsTab({ lessonId }: { lessonId: string }) {
  const { data, error } = useLoad(() => lessonApi.students(lessonId), [lessonId]);
  const [all, setAll] = useState(false);
  if (!data) return <Loading error={error} />;
  const rows = all ? data : data.slice(0, 8);
  return (
    <div className="card flat">
      <div className="quiz-head">
        <span className="strong">Danh sách sinh viên</span>
        <span className="small muted">{data.length} sinh viên</span>
      </div>
      <div className="table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>Sinh viên</th>
              <th>Xem slide</th>
              <th>Câu hỏi trước giờ</th>
              <th>Truy cập gần nhất</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((s) => (
              <tr key={s.id}>
                <td>
                  <div className="strong">{s.name}</div>
                  <div className="small muted">{s.id}</div>
                </td>
                <td>{s.slidePage > 0 ? `${s.slidePage}/${s.slidePages}` : <span className="muted">Chưa xem</span>}</td>
                <td>
                  {s.preTotal === 0 ? (
                    <span className="muted">–</span>
                  ) : s.preDone || s.preAnswered > 0 ? (
                    `${s.preAnswered}/${s.preTotal}${s.preDone ? "" : " (chưa nộp)"}`
                  ) : (
                    <span className="muted">Chưa làm</span>
                  )}
                </td>
                <td>{lastAccess(s.lastAccessAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {data.length > 8 && (
        <div className="list-item" style={{ justifyContent: "center" }}>
          <button className="link" onClick={() => setAll((a) => !a)}>
            {all ? "Thu gọn" : "Xem tất cả"}
          </button>
        </div>
      )}
    </div>
  );
}

function AddLesson({ courseId, onClose, onCreated }: { courseId: string; onClose: () => void; onCreated: (l: LessonItem) => void }) {
  const [title, setTitle] = useState("");
  const { run, busy } = useAction();
  return (
    <Modal title="Thêm bài học" onClose={onClose}>
      <div className="stack mt">
        <Field label="Tên bài học">
          <input className="input" autoFocus placeholder="Ví dụ: Bài 7: Caching và hiệu năng API" value={title} onChange={(e) => setTitle(e.target.value)} />
        </Field>
        <p className="small muted">Bài mới ở trạng thái Nháp; sinh viên chỉ thấy khi bạn công bố.</p>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || !title.trim()}
          onClick={async () => {
            const lesson = await run(() => lessonApi.create(courseId, title.trim()), "Đã tạo bài học");
            if (lesson) onCreated(lesson);
          }}
        >
          Tạo bài học
        </button>
      </div>
    </Modal>
  );
}

function SlideDescriptionReadonly({ lessonId, currentPage, totalPages }: { lessonId: string; currentPage: number; totalPages: number }) {
  const { data } = useLoad(() => lessonApi.getSlideDescription(lessonId), [lessonId]);
  if (!data) return null;
  const hasSummary = data.slideDescription && data.slideDescription.trim().length > 0;
  const hasPages = data.pages && data.pages.length > 0;
  if (!hasSummary && !hasPages) return null;
  return <SlideDescriptionPanel summary={data.slideDescription} pages={data.pages} currentPage={currentPage} totalPages={totalPages} />;
}

function VideoChapterReadonly({ referenceId }: { referenceId: string }) {
  const { data } = useLoad(() => lessonApi.getVideoChapters(referenceId), [referenceId]);
  if (!data || data.length === 0) return null;
  return (
    <VideoDescriptionPanel
      chapters={data.map((c) => ({ referenceId, startSeconds: c.startSeconds, title: c.title, content: c.content }))}
      currentSeconds={0}
    />
  );
}

/** Khung "Góp ý cho giảng viên" của trưởng nhóm HP (Hình 51). */
function ComposeFeedback({ d, target, onClose, onSent }: { d: LessonDetail; target: Target; onClose: () => void; onSent: () => void }) {
  const [content, setContent] = useState("");
  const { run, busy } = useAction();
  return (
    <>
      <div className="drawer-overlay" onClick={onClose} />
      <aside className="drawer compose" role="dialog" aria-modal="true" aria-labelledby="compose-title">
        <div className="compose-head">
          <h2 id="compose-title">Góp ý cho giảng viên</h2>
          <button className="row-action" onClick={onClose} aria-label="Đóng">
            <X size={18} />
          </button>
        </div>
        <section className="compose-section">
          <div className="compose-title">Nội dung được góp ý</div>
          <div className="compose-kv">
            <div>
              <span>Khóa học</span>
              <strong>{d.courseCode}</strong>
            </div>
            <div>
              <span>Giảng viên</span>
              <strong>{d.lecturerName}</strong>
            </div>
            <div>
              <span>Bài học</span>
              <strong>{d.lesson.title}</strong>
            </div>
            <div>
              <span>Học liệu</span>
              <strong>{target.label}</strong>
            </div>
          </div>
        </section>
        <section className="compose-section">
          <div className="compose-title">Nội dung góp ý</div>
          <textarea
            className="compose-field"
            autoFocus
            aria-label="Nội dung góp ý"
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />
          <p className="small-13 muted">Góp ý sẽ được gửi tới giảng viên. Giảng viên là người chỉnh sửa học liệu.</p>
          <div className="compose-actions">
            <button className="btn" onClick={onClose}>
              Hủy
            </button>
            <button
              className="btn primary"
              disabled={busy || !content.trim()}
              onClick={async () => {
                const sent = await run(() =>
                  lessonApi.sendFeedback(d.lesson.id, { targetType: target.type, targetId: target.id, targetLabel: target.label, content }),
                );
                if (sent) onSent();
              }}
            >
              <Send size={16} /> Gửi góp ý
            </button>
          </div>
        </section>
      </aside>
    </>
  );
}

