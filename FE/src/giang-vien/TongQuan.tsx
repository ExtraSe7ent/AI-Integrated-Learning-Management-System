import { useNavigate } from "react-router-dom";
import { ChevronRight, Clock, MapPin, NotebookPen, Users } from "lucide-react";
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
  const soon = (iso: string) => new Date(iso).getTime() > Date.now();
  return (
    <>
      <div className="page-head">
        <h1>Giảng dạy hôm nay</h1>
      </div>
      <h2 className="section-h first">Buổi dạy sắp tới</h2>
      {up ? (
        <button className="card progress-card" onClick={() => navigate(`/giang-vien/khoa-hoc/${up.courseId}`)}>
          <span className="course-tile">{up.courseCode.replace(/\D/g, "")}</span>
          <span className="info">
            <span className="sub">{up.topic}</span>
            <span className="name">{up.courseName}</span>
            <span className="meta">
              <span>
                <Users size={15} /> {up.studentCount} sinh viên
              </span>
              <span>
                <MapPin size={15} /> {up.room}
              </span>
            </span>
          </span>
          <span className="grow" />
          <span className="reviewed">
            <span className="sub">{isToday ? "Hôm nay" : new Date(up.startAt).toLocaleDateString("vi-VN")}</span>
            <span className="value">{time(up.startAt)}</span>
          </span>
        </button>
      ) : (
        <div className="card muted">Không có buổi dạy sắp tới.</div>
      )}
      <div className="grid-2 overview-cols">
        <div>
          <h2 className="section-h">Lịch dạy hôm nay</h2>
          <div className="card task-list">
            {data.today.length === 0 && <Empty title="Hôm nay không có lịch dạy" />}
            {data.today.map((s, i) => (
              <div key={i} className="slot-row">
                <div className="slot-time">
                  <div className="cell-strong">{time(s.startAt)}</div>
                  <div className="small-13 muted">{time(s.endAt)}</div>
                </div>
                <div className="grow">
                  <div className="cell-strong">{s.courseName}</div>
                  <div className="small-13 muted">
                    {s.room} · {s.kind}
                  </div>
                </div>
                <span className={`tag ${soon(s.startAt) ? "gray" : "red"}`}>{soon(s.startAt) ? "Sắp tới" : "Hôm nay"}</span>
              </div>
            ))}
          </div>
        </div>
        <div>
          <h2 className="section-h">Việc đang chờ xử lý</h2>
          <div className="card task-list">
            <div className="task-row click" onClick={() => navigate("/giang-vien/phuc-khao")}>
              <span className="icon-tile sand lg">
                <Clock size={20} />
              </span>
              <div className="grow">
                <div className="name">Yêu cầu phúc khảo</div>
                <div className="sub">{data.pendingAppeals > 0 ? `${data.pendingAppeals} yêu cầu đang chờ` : "Không có yêu cầu đang chờ"}</div>
              </div>
              {data.pendingAppeals > 0 && <span className="feedback-dot" />}
              <ChevronRight size={20} />
            </div>
            {data.feedbackByCourse.map((f) => (
              <div key={f.courseId} className="task-row click" onClick={() => navigate(`/giang-vien/khoa-hoc/${f.courseId}/gop-y`)}>
                <span className="icon-tile sand lg">
                  <NotebookPen size={20} />
                </span>
                <div className="grow">
                  <div className="name">Góp ý học liệu · {f.courseCode}</div>
                  <div className="sub">{f.count} góp ý từ trưởng nhóm cần xử lý</div>
                </div>
                <span className="feedback-dot" />
                <ChevronRight size={20} />
              </div>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}
