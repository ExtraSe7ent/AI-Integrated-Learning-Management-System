import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { BookOpen, Send } from "lucide-react";
import { studyAssistApi } from "../api/endpoints";
import type { TutorAnswer } from "../api/types";
import { Loading, useAction } from "../shared/UI";
import { useLessonPicker } from "./useLessonPicker";

type Turn = { question: string; reply: TutorAnswer };

/** Trợ lý học tập AI (Figma 06 · 10): hỏi đáp chỉ dựa trên học liệu giảng viên đã công bố, kèm trang nguồn. */
export function TroLyAI() {
  const navigate = useNavigate();
  const { picker, courseId, lessonId, lesson, loading, error } = useLessonPicker();
  const [question, setQuestion] = useState("");
  const [turns, setTurns] = useState<Turn[]>([]);
  const { run, busy } = useAction();
  if (loading) return <Loading error={error} />;
  const openLesson = (page?: number) =>
    navigate(`/sinh-vien/khoa-hoc/${courseId}?bai=${lessonId}&muc=SLIDE${page ? `&trang=${page}` : ""}`);

  const ask = async () => {
    const text = question.trim();
    if (!text || !lessonId) return;
    const reply = await run(() => studyAssistApi.ask(lessonId, text));
    if (reply) {
      setTurns((t) => [...t, { question: text, reply }]);
      setQuestion("");
    }
  };

  return (
    <>
      <div className="page-head">
        <h1>Trợ lý học tập AI</h1>
      </div>
      <div className="assist-grid">
        <div className="card section-card">
          <h2>Học liệu đang dùng</h2>
          {picker}
          {lesson && (
            <div className="assist-source">
              <div className="cell-strong">
                {lesson.courseCode} · {lesson.title}
              </div>
              <div className="small-13 muted">{lesson.slide?.pages ?? 0} trang · Nguồn do giảng viên công bố</div>
              <button className="btn" onClick={() => openLesson()}>
                <BookOpen size={18} /> Mở bài học
              </button>
            </div>
          )}
        </div>
        <div className="card section-card">
          <h2>Hỏi đáp theo học liệu</h2>
          {turns.map((t, i) => (
            <div key={i} className="qa-turn">
              <div className="qa-q">{t.question}</div>
              <p className="qa-a">{t.reply.answer}</p>
              <div className="row wrap">
                {t.reply.pages.map((p) => (
                  <button key={p} className="btn sm" onClick={() => openLesson(p)}>
                    Nguồn · Trang {p}
                  </button>
                ))}
              </div>
            </div>
          ))}
          <p className="small-13 muted">Ngoài phạm vi: trợ lý sẽ đề nghị hỏi giảng viên thay vì tạo nguồn không có trong học liệu.</p>
          <label className="req-field">
            <span className="label">Nhập câu hỏi</span>
            <input
              className="input"
              placeholder="Hỏi về nội dung bài học…"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && ask()}
            />
          </label>
          <button className="btn primary" style={{ alignSelf: "flex-start" }} disabled={busy || !question.trim() || !lessonId} onClick={ask}>
            <Send size={18} /> Gửi câu hỏi
          </button>
          {turns.some((t) => t.reply.simulated) && (
            <p className="small-13 muted">Phản hồi trích từ học liệu; chưa kết nối mô hình AI. Hãy kiểm tra nguồn.</p>
          )}
        </div>
      </div>
    </>
  );
}
