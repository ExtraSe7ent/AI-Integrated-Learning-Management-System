import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AlertCircle, ArrowUpRight, ChevronDown, ChevronRight, Clock, FileText } from "lucide-react";
import { studentApi } from "../api/endpoints";
import { Empty, Loading, Progress, useLoad } from "../shared/UI";
import { date, due } from "../shared/format";

const VISIBLE = 5;

/** Học tập hôm nay (mục 2.1, Hình 9). */
export function TongQuan() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => studentApi.overview(), []);
  const [course, setCourse] = useState("");
  const [expanded, setExpanded] = useState(false);
  const courses = useMemo(() => {
    const map = new Map<string, string>();
    data?.tasks.forEach((t) => map.set(t.courseId, t.courseName));
    return [...map.entries()];
  }, [data]);
  if (!data) return <Loading error={error} />;
  const tasks = data.tasks.filter((t) => !course || t.courseId === course);
  const shown = expanded ? tasks : tasks.slice(0, VISIBLE);
  const c = data.continueLearning;

  return (
    <>
      <div className="page-head">
        <h1>Học tập hôm nay</h1>
      </div>
      <h2 className="mb">Tiếp tục học</h2>
      {c ? (
        <button
          className="card click"
          style={{ maxWidth: 460, width: "100%", textAlign: "left" }}
          onClick={() => navigate(`/sinh-vien/khoa-hoc/${c.courseId}?bai=${c.lessonId}`)}
        >
          <div className="row" style={{ alignItems: "flex-start" }}>
            <span className="course-code">{c.courseCode.replace(/\D/g, "")}</span>
            <div className="grow">
              <div className="small muted">{c.courseName}</div>
              <div className="strong">{c.lessonTitle}</div>
            </div>
            <ArrowUpRight size={16} className="muted" />
          </div>
          <div className="row mt">
            <div className="grow">
              <Progress value={c.progress} />
            </div>
            <span className="small muted">{c.progress}%</span>
          </div>
        </button>
      ) : (
        <div className="card muted">Bạn chưa được thêm vào khóa học nào.</div>
      )}

      <div className="section-title row between">
        <div className="row">
          <h2>Bài tập cần hoàn thành</h2>
          <span className="badge">{tasks.length}</span>
        </div>
        <select className="select" style={{ width: 220 }} value={course} onChange={(e) => setCourse(e.target.value)} aria-label="Môn học">
          <option value="">Môn học</option>
          {courses.map(([id, name]) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))}
        </select>
      </div>
      <div className="card flat">
        {tasks.length === 0 && <Empty title="Không có bài tập nào cần hoàn thành" />}
        {shown.map((t) => (
          <div
            key={t.lessonId + t.phase}
            className={`list-item click ${t.urgency === "URGENT" ? "urgent" : ""}`}
            onClick={() => navigate(`/sinh-vien/khoa-hoc/${t.courseId}?bai=${t.lessonId}&muc=${t.phase}`)}
          >
            <span className="icon-box">
              <FileText size={16} />
            </span>
            <div className="grow">
              <div className="strong">{t.title}</div>
              <div className="small muted">{t.courseName}</div>
            </div>
            <span className={`row small ${t.urgency === "URGENT" ? "red strong" : t.urgency === "SOON" ? "" : "muted"}`}>
              {t.urgency === "URGENT" && <AlertCircle size={14} />}
              {t.urgency === "SOON" && <Clock size={14} style={{ color: "var(--amber)" }} />}
              {due(t.dueAt)}
            </span>
            <ChevronRight size={16} className="muted" />
          </div>
        ))}
        {tasks.length > VISIBLE && (
          <div className="list-item" style={{ justifyContent: "center" }}>
            <button className="link" onClick={() => setExpanded((e) => !e)}>
              {expanded ? "Thu gọn" : `Xem thêm ${tasks.length - VISIBLE} bài`} <ChevronDown size={14} />
            </button>
          </div>
        )}
      </div>

      {data.appeals && data.appeals.length > 0 && (
        <>
          <div className="section-title row between">
            <div className="row">
              <h2>Yêu cầu phúc khảo</h2>
              <span className="badge">{data.appeals.length}</span>
            </div>
          </div>
          <div className="card flat">
            <table className="table">
              <thead>
                <tr>
                  <th>Câu hỏi và khóa học</th>
                  <th>Ngày gửi</th>
                  <th>Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {data.appeals.map((a) => (
                  <tr key={a.id} className="click" onClick={() => navigate(`/sinh-vien/khoa-hoc/${a.courseId}?tab=phuc-khao&id=${a.id}`)}>
                    <td>
                      <div className="strong">{a.question}</div>
                      <div className="small muted">{a.courseName}</div>
                    </td>
                    <td className="small muted">{date(a.createdAt)}</td>
                    <td>
                      <span className={`badge ${a.status === "REVIEWED" ? "green" : "sand"}`}>
                        {a.status === "REVIEWED" ? "Đã phản hồi" : "Đang chờ"}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </>
  );
}
