import { useEffect, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { Check, ChevronDown, ChevronUp, Download, Eye, ExternalLink, FileText, Link2, Lock } from "lucide-react";
import { lessonApi, studentApi } from "../api/endpoints";
import { openFile } from "../api/client";
import type { Activity, CourseOutline, ReferenceView, StudentLesson } from "../api/types";
import { SlideViewer } from "../shared/SlideViewer";
import { Empty, Loading, Progress, useLoad } from "../shared/UI";
import { bytes } from "../shared/format";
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
  return (
    <>
      <div className="notice blue mb">
        <Eye size={16} /> Chế độ xem thử với tài khoản "Sinh viên xem thử": bài hiển thị đúng như sinh viên sẽ thấy, thao tác không được
        ghi nhận.
        <button className="link" style={{ marginLeft: "auto" }} onClick={() => navigate(-1)}>
          Thoát xem thử
        </button>
      </div>
      <CoursePage load={() => lessonApi.previewOutline(lessonId)} lessonLoader={lessonApi.previewLesson} preview fixedLesson={lessonId} />
    </>
  );
}

function CoursePage({
  load,
  lessonLoader,
  preview,
  fixedLesson,
}: {
  load: () => Promise<CourseOutline>;
  lessonLoader: (id: string) => Promise<StudentLesson>;
  preview?: boolean;
  fixedLesson?: string;
}) {
  const [params, setParams] = useSearchParams();
  const outline = useLoad(load, []);
  const lessons = outline.data?.lessons ?? [];
  const lessonId = params.get("bai") ?? fixedLesson ?? lessons[0]?.id;
  const key = (params.get("muc") as Key) ?? "SLIDE";
  const lesson = useLoad(() => (lessonId ? lessonLoader(lessonId) : Promise.resolve(undefined)), [lessonId]);
  const [open, setOpen] = useState<Record<string, boolean>>({});
  const [finished, setFinished] = useState(false);
  const [progress, setProgress] = useState<number>();

  useEffect(() => {
    if (lessonId) setOpen((o) => ({ ...o, [lessonId]: true }));
    setFinished(false);
  }, [lessonId]);
  useEffect(() => {
    if (outline.data) setProgress(outline.data.progress);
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
        <div className="panel-head">
          <span className="strong red">Nội dung bài học</span>
        </div>
        {lessons.map((l) => {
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
        })}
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
  return (
    <SlideViewer
      key={lesson.slide.url}
      slide={lesson.slide}
      startPage={preview ? 1 : Math.max(1, lesson.slidePage)}
      onPage={onSlidePage}
      finished={finished && !preview}
      title={`Slide bài học · ${lesson.slide.pages ?? 0} trang · ${lesson.slide.minutes} phút`}
    />
  );
}

/** Danh sách tài liệu tham khảo của bài (Hình 12). */
function References({ refs, preview, onChanged }: { refs: ReferenceView[]; preview?: boolean; onChanged: () => void }) {
  const [opened, setOpened] = useState<Record<string, boolean>>({});
  if (refs.length === 0) return <div className="card"><Empty title="Bài học chưa có tài liệu tham khảo" /></div>;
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
        <span className="muted small">{refs.length} tài liệu</span>
      </div>
      {refs.map((r) => (
        <div className="list-item" key={r.id}>
          <span className="icon-box">{r.kind === "LINK" ? <Link2 size={16} /> : <FileText size={16} />}</span>
          <div className="grow">
            <div className="strong">{r.title}</div>
            <div className="small muted">
              {r.kind === "LINK" ? "Liên kết ngoài" : `${r.fileName?.split(".").pop()?.toUpperCase()} · ${bytes(r.fileSize)}`}
              {(r.opened || opened[r.id]) && " · Đã mở"}
            </div>
          </div>
          <button
            className="btn sm"
            onClick={() => {
              mark(r);
              if (r.kind === "LINK") window.open(r.url, "_blank", "noopener");
              else openFile(`/api/files/references/${r.id}`, r.fileName);
            }}
          >
            {r.kind === "LINK" ? <ExternalLink size={14} /> : null} Mở
          </button>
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
        </div>
      ))}
    </div>
  );
}
