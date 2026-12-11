import { useState } from "react";
import { CheckCheck } from "lucide-react";
import { teachingAssistApi } from "../api/endpoints";
import type { EssayDraft } from "../api/types";
import { Empty, Loading, useAction, useLoad } from "../shared/UI";
import { useCoursePicker } from "./useCoursePicker";

/** Chấm nháp và phản hồi (Figma 06 · 12): giảng viên duyệt điểm tự luận do AI chấm nháp rồi công bố. */
export function ChamNhap() {
  const { picker, courseId, loading, error, empty } = useCoursePicker();
  const drafts = useLoad(() => (courseId ? teachingAssistApi.drafts(courseId) : Promise.resolve([] as EssayDraft[])), [courseId]);
  if (loading) return <Loading error={error} />;
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Chấm nháp và phản hồi</h1>
          <p>AI chấm nháp bài tự luận theo đáp án mẫu. Giảng viên xem lại, sửa điểm nếu cần rồi công bố.</p>
        </div>
      </div>
      {empty ? <Empty title="Bạn chưa phụ trách khóa học nào" /> : picker}
      {!drafts.data ? (
        <Loading error={drafts.error} />
      ) : drafts.data.length === 0 ? (
        <div className="card mt">
          <Empty title="Không còn bài tự luận chờ duyệt">Các điểm AI chấm nháp trong khóa này đã được duyệt.</Empty>
        </div>
      ) : (
        drafts.data.map((d) => <DraftCard key={d.attemptId + d.questionId} draft={d} onDone={drafts.reload} />)
      )}
    </>
  );
}

function DraftCard({ draft, onDone }: { draft: EssayDraft; onDone: () => void }) {
  const [points, setPoints] = useState(String(draft.aiPoints));
  const [comment, setComment] = useState("");
  const { run, busy } = useAction();
  const value = Number(points);
  const valid = points !== "" && value >= 0 && value <= draft.max;
  return (
    <div className="card section-card mt">
      <h2>Tự luận · Chờ giảng viên duyệt</h2>
      <p className="small-13 muted">
        {draft.lessonTitle} · {draft.studentName} ({draft.studentId})
      </p>
      <p className="qa-q">{draft.question}</p>
      <p>
        <span className="muted">Bài làm: </span>
        {draft.answer || "Không có câu trả lời."}
      </p>
      <p>
        <span className="cell-strong">
          Điểm nháp: {draft.aiPoints} / {draft.max}
        </span>
        {draft.aiComment && <span className="muted"> · {draft.aiComment}</span>}
      </p>
      <div className="grid-2 tight-2" style={{ maxWidth: 700 }}>
        <label className="req-field">
          <span className="label">Điểm giảng viên duyệt</span>
          <input className="input" type="number" min={0} max={draft.max} step={0.25} value={points} onChange={(e) => setPoints(e.target.value)} />
        </label>
        <label className="req-field">
          <span className="label">Nhận xét</span>
          <input className="input" placeholder="Nhận xét gửi sinh viên (không bắt buộc)" value={comment} onChange={(e) => setComment(e.target.value)} />
        </label>
      </div>
      <button
        className="btn primary"
        style={{ alignSelf: "flex-start" }}
        disabled={busy || !valid}
        onClick={async () => {
          if (await run(() => teachingAssistApi.approve(draft.attemptId, draft.questionId, value, comment), "Đã duyệt và công bố điểm")) onDone();
        }}
      >
        <CheckCheck size={18} /> Duyệt & công bố điểm
      </button>
    </div>
  );
}
