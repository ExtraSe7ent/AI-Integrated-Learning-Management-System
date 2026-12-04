import { useNavigate } from "react-router-dom";
import { CalendarClock, ChevronRight, MapPin, MessageSquareWarning, NotebookPen, Users } from "lucide-react";
import { lecturerApi } from "../api/endpoints";
import { Empty, Loading, useLoad } from "../shared/UI";
import { time } from "../shared/format";

/** Giảng dạy hôm nay (mục 3.1, Hình 28). */
export function TongQuanGiangVien() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => lecturerApi.overview(), []);
  if (!data) return <Loading error={error} />;
  const up = data.upcoming;
  const isToday = up && new Date(up.startAt).toDateString() === new Date().toDateString();
  return (
    <>
      <div className="page-head">
        <h1>Giảng dạy hôm nay</h1>
      </div>
      <div className="grid-2" style={{ alignItems: "start" }}>
        <div className="stack">
          <h2>Buổi dạy sắp tới</h2>
          {up ? (
            <button className="card click" style={{ textAlign: "left" }} onClick={() => navigate(`/giang-vien/khoa-hoc/${up.courseId}`)}>
              <div className="row" style={{ alignItems: "flex-start" }}>
                <span className="course-code">{up.courseCode.replace(/\D/g, "")}</span>
                <div className="grow">
                  <div className="strong">{up.courseName}</div>
                  <div className="muted">{up.topic}</div>
                </div>
              </div>
              <div className="meta mt">
                <span>
                  <Users size={14} /> {up.studentCount} sinh viên
                </span>
                <span>
                  <MapPin size={14} /> {up.room}
                </span>
                <span className="strong red">
                  <CalendarClock size={14} /> {time(up.startAt)} {isToday ? "hôm nay" : new Date(up.startAt).toLocaleDateString("vi-VN")}
                </span>
              </div>
            </button>
          ) : (
            <div className="card muted">Không có buổi dạy sắp tới.</div>
          )}
          <h2 className="mt">Lịch dạy hôm nay</h2>
          <div className="card flat">
            {data.today.length === 0 && <Empty title="Hôm nay không có lịch dạy" />}
            {data.today.map((s, i) => (
              <div key={i} className="list-item">
                <div style={{ width: 90 }}>
                  <div className="strong">{time(s.startAt)}</div>
                  <div className="small muted">{time(s.endAt)}</div>
                </div>
                <div className="grow">
                  <div className="strong">
                    {s.courseCode} · {s.courseName}
                  </div>
                  <div className="small muted">
                    {s.room} · {s.topic}
                  </div>
                </div>
                <span className={`badge ${s.kind === "Thực hành" ? "blue" : ""}`}>{s.kind}</span>
              </div>
            ))}
          </div>
        </div>
        <div className="stack">
          <h2>Việc đang chờ xử lý</h2>
          <div className="card flat">
            <div className="list-item click" onClick={() => navigate("/giang-vien/phuc-khao")}>
              <span className="icon-box">
                <MessageSquareWarning size={16} />
              </span>
              <div className="grow">
                <div className="strong">Yêu cầu phúc khảo</div>
                <div className="small muted">{data.pendingAppeals > 0 ? `${data.pendingAppeals} yêu cầu đang chờ` : "Không có yêu cầu đang chờ"}</div>
              </div>
              <ChevronRight size={16} className="muted" />
            </div>
            {data.feedbackByCourse.map((f) => (
              <div key={f.courseId} className="list-item click" onClick={() => navigate(`/giang-vien/khoa-hoc/${f.courseId}/gop-y`)}>
                <span className="icon-box">
                  <NotebookPen size={16} />
                </span>
                <div className="grow">
                  <div className="strong">Góp ý học liệu · {f.courseCode}</div>
                  <div className="small muted">{f.count} góp ý từ trưởng nhóm cần xử lý</div>
                </div>
                <ChevronRight size={16} className="muted" />
              </div>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}
