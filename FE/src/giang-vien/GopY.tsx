import { useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { ChevronRight, Search } from "lucide-react";
import { feedbackApi, lessonApi } from "../api/endpoints";
import { useAccount } from "../shared/AccountProvider";
import { FeedbackDetail, feedbackLabel } from "../shared/Feedback";
import { Empty, Loading, useLoad } from "../shared/UI";
import { dateTime } from "../shared/format";

type Tab = "TODO" | "WAITING" | "CLOSED";

/** Hộp thư "Góp ý học liệu" của khóa học: Cần xử lý, Đang chờ trưởng nhóm, Đã đóng (mục 3.10, Hình 46 – 47). */
export function GopYHocLieu() {
  const { courseId = "" } = useParams();
  const [params, setParams] = useSearchParams();
  const navigate = useNavigate();
  const { account } = useAccount();
  const [tab, setTab] = useState<Tab>("TODO");
  const [q, setQ] = useState("");
  const box = useLoad(() => feedbackApi.box(courseId, tab), [courseId, tab]);
  const open = params.get("id");
  const lessons = useLoad(() => lessonApi.list(courseId), [courseId]);
  const files = useLoad(
    async () => {
      if (!open) return [] as string[];
      const f = await feedbackApi.get(open);
      const d = await lessonApi.detail(f.lessonId);
      return [d.slide?.fileName, d.pendingSlide?.fileName, ...d.references.map((r) => r.fileName)].filter((x): x is string => !!x);
    },
    [open],
  );

  if (!box.data) return <Loading error={box.error} />;
  const course = box.data.items[0];
  const needle = q.trim().toLowerCase();
  const items = box.data.items.filter((f) => !needle || `${f.targetLabel} ${f.lessonTitle} ${f.content}`.toLowerCase().includes(needle));
  return (
    <>
      <div className="crumbs">
        <Link to="/giang-vien/khoa-hoc">Khóa giảng dạy</Link> <ChevronRight size={13} />
        <Link to={`/giang-vien/khoa-hoc/${courseId}`}>{course ? `${course.courseCode} · ${course.courseName}` : "Khóa học"}</Link>
      </div>
      <div className="page-head">
        <h1>Góp ý học liệu</h1>
      </div>
      <div className="filters">
        <div className="pill-tabs" role="tablist">
          {(
            [
              ["TODO", "Cần xử lý", box.data.todo],
              ["WAITING", "Đang chờ trưởng nhóm", box.data.waiting],
              ["CLOSED", "Đã đóng", box.data.closed],
            ] as const
          ).map(([key, label, n]) => (
            <button key={key} role="tab" aria-selected={tab === key} className={tab === key ? "on" : ""} onClick={() => setTab(key)}>
              {label} <span className="num">{n}</span>
            </button>
          ))}
        </div>
        <span className="grow" />
        <div className="search">
          <Search size={15} />
          <input className="input" placeholder="Tìm góp ý…" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Tìm góp ý" />
        </div>
      </div>
      <div className="card flat">
        {items.length === 0 ? (
          <Empty title="Không có góp ý nào" />
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Học liệu</th>
                <th>Bài học</th>
                <th>Gửi lúc</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {items.map((f) => {
                const label = feedbackLabel(f, "lecturer");
                return (
                  <tr key={f.id} className="click" onClick={() => setParams({ id: f.id })}>
                    <td>
                      <div className="cell-strong">{f.targetLabel}</div>
                      <div className="small-13 muted">{f.content.slice(0, 80)}</div>
                    </td>
                    <td>{f.lessonTitle}</td>
                    <td>{dateTime(f.createdAt)}</td>
                    <td>
                      <span className={`tag ${label.tone === "green" ? "green" : label.tone === "amber" ? "amber" : label.tone === "red" ? "red" : "gray"}`}>{label.text}</span>
                    </td>
                    <td>
                      <button className="link underline">{tab === "TODO" ? "Xử lý" : "Xem"}</button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
      {open && (
        <FeedbackDetail
          id={open}
          side="lecturer"
          me={account?.id}
          files={files.data ?? []}
          onOpenMaterial={(f) => {
            const tabName = f.targetType === "SLIDE" ? "slide" : f.targetType === "QUESTION" ? "questions" : "refs";
            navigate(`/giang-vien/khoa-hoc/${courseId}?bai=${f.lessonId}&tab=${tabName}`);
          }}
          onClose={() => setParams({})}
          onChanged={() => {
            box.reload();
            lessons.reload();
          }}
        />
      )}
    </>
  );
}
