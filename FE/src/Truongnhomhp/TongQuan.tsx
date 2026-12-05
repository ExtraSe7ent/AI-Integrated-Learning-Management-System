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
      icon: <MessageSquare size={16} />,
      title: "Giảng viên đã phản hồi",
      detail: `${data.lecturerResponded} góp ý chờ bạn xác nhận hoặc mở lại`,
      go: () => open(data.firstRespondedId),
    },
    {
      show: data.unseen > 0,
      icon: <Clock size={16} />,
      title: "Góp ý giảng viên chưa xem",
      detail: `${data.unseen} góp ý gửi từ ${dateTime(data.unseenSince)}, có thể nhắc giảng viên`,
      go: () => open(data.firstUnseenId),
    },
    {
      show: data.needReReview > 0,
      icon: <RefreshCw size={16} />,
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

      {/* Việc đang chờ xử lý */}
      <h2 className="mb">Việc đang chờ xử lý</h2>
      <div className="card flat">
        {tasks.length === 0 && <div className="list-item muted">Không có việc nào đang chờ.</div>}
        {tasks.map((t) => (
          <div key={t.title} className="list-item click" onClick={t.go}>
            <span className="icon-box">{t.icon}</span>
            <div className="grow">
              <div className="strong">{t.title}</div>
              <div className="small muted">{t.detail}</div>
            </div>
            <span className="feedback-dot" />
            <ChevronRight size={16} className="muted" />
          </div>
        ))}
      </div>

      <div className="grid-2 mt" style={{ alignItems: "start" }}>
        {/* Tiến độ chuẩn hoá theo khóa */}
        <div>
          <h2 className="mb">Tiến độ chuẩn hoá theo khóa</h2>
          <div className="stack">
            {data.courses.map((c) => (
              <button key={c.id} className="card click" style={{ textAlign: "left" }} onClick={() => navigate(`/truong-nhom-hp/chuan-hoa/${c.id}`)}>
                <div className="row" style={{ alignItems: "flex-start" }}>
                  <span className="course-code">{c.code.replace(/\D/g, "")}</span>
                  <div className="grow">
                    <div className="small muted">{c.lecturerName} · {c.studentCount} sinh viên</div>
                    <div className="strong">{c.name}</div>
                  </div>
                  <div style={{ textAlign: "right" }}>
                    <div className="small muted">Đã rà soát</div>
                    <div className="red strong" style={{ fontSize: 20 }}>{c.reviewedLessons}/{c.lessonCount} bài</div>
                  </div>
                </div>
                <div className="mt-s">
                  <Progress value={c.progress ?? 0} />
                </div>
                <div className="small red mt-s">{c.openFeedback} góp ý đang mở</div>
              </button>
            ))}
          </div>
        </div>

        {/* Tình hình góp ý */}
        <div>
          <h2 className="mb">Tình hình góp ý</h2>
          <div className="grid-2">
            <div className="card stat row" style={{ gap: 12 }}>
              <span className="icon-box" style={{ background: "var(--red-soft)", color: "var(--red)" }}><MessageSquare size={16} /></span>
              <div>
                <span className="value">{data.stats.open}</span>
                <span className="label">Đang mở</span>
              </div>
            </div>
            <div className="card stat row" style={{ gap: 12 }}>
              <span className="icon-box"><Clock size={16} /></span>
              <div>
                <span className="value">{data.stats.waitingLecturer}</span>
                <span className="label">Chờ giảng viên</span>
              </div>
            </div>
            <div className="card stat row" style={{ gap: 12 }}>
              <span className="icon-box" style={{ background: "var(--amber-soft)", color: "var(--amber)" }}><Reply size={16} /></span>
              <div>
                <span className="value red">{data.stats.lecturerResponded}</span>
                <span className="label">Giảng viên đã phản hồi</span>
              </div>
            </div>
            <div className="card stat row" style={{ gap: 12 }}>
              <span className="icon-box" style={{ background: "var(--sage)", color: "var(--green)" }}><CheckCircle2 size={16} /></span>
              <div>
                <span className="value">{data.stats.closed}</span>
                <span className="label">Đã đóng</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
