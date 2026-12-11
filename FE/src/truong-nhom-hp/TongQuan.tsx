import { useNavigate } from "react-router-dom";
import { CheckCircle2, ChevronRight, Clock, MessageSquare, RefreshCw, Reply } from "lucide-react";
import { leaderApi } from "../api/endpoints";
import { Loading, Progress, useLoad } from "../shared/UI";
import { dateTime } from "../shared/format";

/** Tổng quan chuẩn hoá (mục 4.1, Hình 48) – thiết kế Figma 538:15. */
export function TongQuanTruongNhom() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => leaderApi.overview(), []);
  if (!data) return <Loading error={error} />;
  const first = data.courses[0];
  const open = (feedbackId?: string, lessonId?: string) =>
    first && navigate(`/truong-nhom-hp/chuan-hoa/${first.id}${feedbackId ? `?gopy=${feedbackId}` : lessonId ? `?bai=${lessonId}` : ""}`);
  const tasks = [
    {
      show: data.lecturerResponded > 0,
      icon: <MessageSquare size={20} />,
      title: "Giảng viên đã phản hồi",
      detail: `${data.lecturerResponded} góp ý chờ bạn xác nhận hoặc mở lại`,
      go: () => open(data.firstRespondedId),
    },
    {
      show: data.unseen > 0,
      icon: <Clock size={20} />,
      title: "Góp ý giảng viên chưa xem",
      detail: `${data.unseen} góp ý gửi từ ${dateTime(data.unseenSince)}, có thể nhắc giảng viên`,
      go: () => open(data.firstUnseenId),
    },
    {
      show: data.needReReview > 0,
      icon: <RefreshCw size={20} />,
      title: "Học liệu cần rà lại",
      detail: `${data.needReReview} học liệu giảng viên vừa cập nhật sau lần rà soát`,
      go: () => open(undefined, data.firstReReviewLessonId),
    },
  ].filter((t) => t.show);
  return (
    <>
      <div className="page-head">
        <h1>Tổng quan</h1>
      </div>

      <h2 className="section-h first">Việc đang chờ xử lý</h2>
      <div className="card task-list">
        {tasks.length === 0 && <div className="task-row muted">Không có việc nào đang chờ.</div>}
        {tasks.map((t) => (
          <div key={t.title} className="task-row click" onClick={t.go}>
            <span className="icon-tile sand lg">{t.icon}</span>
            <div className="grow">
              <div className="name">{t.title}</div>
              <div className="sub">{t.detail}</div>
            </div>
            <span className="feedback-dot" />
            <ChevronRight size={20} />
          </div>
        ))}
      </div>

      <h2 className="section-h">Tiến độ chuẩn hoá theo khóa</h2>
      <div className="stack">
        {data.courses.map((c) => (
          <button key={c.id} className="card progress-card" onClick={() => navigate(`/truong-nhom-hp/chuan-hoa/${c.id}`)}>
            <span className="course-tile">{c.code.replace(/\D/g, "")}</span>
            <span className="info">
              <span className="sub">
                {c.lecturerName} · {c.studentCount} sinh viên
              </span>
              <span className="name">{c.name}</span>
              <span className="progress-row">
                <Progress value={c.progress ?? 0} />
                <span className="sub">{c.openFeedback} góp ý đang mở</span>
              </span>
            </span>
            <span className="grow" />
            <span className="reviewed">
              <span className="sub">Đã rà soát</span>
              <span className="value">
                {c.reviewedLessons}/{c.lessonCount} bài
              </span>
            </span>
            <ChevronRight size={20} />
          </button>
        ))}
      </div>

      <h2 className="section-h">Tình hình góp ý</h2>
      <div className="grid-4 kpis-row">
        <div className="card kpi">
          <span className="icon-tile xl" style={{ background: "#f1e2dd", color: "var(--red)" }}><MessageSquare size={20} /></span>
          <div>
            <div className="value">{data.stats.open}</div>
            <div className="label">Đang mở</div>
          </div>
        </div>
        <div className="card kpi">
          <span className="icon-tile gray xl"><Clock size={20} /></span>
          <div>
            <div className="value">{data.stats.waitingLecturer}</div>
            <div className="label">Chờ giảng viên</div>
          </div>
        </div>
        <div className="card kpi">
          <span className="icon-tile sand xl"><Reply size={20} /></span>
          <div>
            <div className="value red">{data.stats.lecturerResponded}</div>
            <div className="label">Giảng viên đã phản hồi</div>
          </div>
        </div>
        <div className="card kpi">
          <span className="icon-tile gray xl"><CheckCircle2 size={20} /></span>
          <div>
            <div className="value">{data.stats.closed}</div>
            <div className="label">Đã đóng</div>
          </div>
        </div>
      </div>
    </>
  );
}
