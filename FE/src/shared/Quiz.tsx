import type { QuestionReview, StudentQuestion } from "../api/types";
import { letters, num } from "./format";

/** One question as a student answers it: trắc nghiệm (A–D), điền từ (one box per "___"), tự luận. */
export function QuestionInput({
  question,
  value,
  onChange,
  disabled,
}: {
  question: StudentQuestion;
  value: string[];
  onChange: (value: string[]) => void;
  disabled?: boolean;
}) {
  if (question.type === "MCQ") {
    return (
      <div>
        {(question.options ?? []).map((option, i) => (
          <button
            key={i}
            type="button"
            disabled={disabled}
            className={`option ${value[0] === String(i) ? "on" : ""}`}
            onClick={() => onChange([String(i)])}
          >
            <span className="letter">{letters[i]}</span>
            {option}
          </button>
        ))}
      </div>
    );
  }
  if (question.type === "FILL") {
    const parts = question.content.split(/_{3,}/);
    return (
      <div className="stack mt">
        {Array.from({ length: question.blankCount }, (_, i) => (
          <label key={i} className="field">
            <span className="small muted">Chỗ trống {i + 1}</span>
            <input
              className="input"
              disabled={disabled}
              value={value[i] ?? ""}
              placeholder={`Sau "${parts[i]?.trim().split(" ").slice(-3).join(" ") ?? ""}"`}
              onChange={(e) => {
                const next = Array.from({ length: question.blankCount }, (_, k) => value[k] ?? "");
                next[i] = e.target.value;
                onChange(next);
              }}
            />
          </label>
        ))}
      </div>
    );
  }
  return (
    <textarea
      className="textarea mt"
      style={{ minHeight: 180 }}
      disabled={disabled}
      placeholder="Nhập câu trả lời của bạn…"
      value={value[0] ?? ""}
      onChange={(e) => onChange([e.target.value])}
    />
  );
}

export const TYPE_LABEL: Record<string, string> = {
  MCQ: "Trắc nghiệm",
  FILL: "Điền từ",
  ESSAY: "Tự luận",
  MULTI: "Nhiều đáp án",
};

export const STATUS_LABEL: Record<string, string> = {
  CORRECT: "Đúng",
  PARTIAL: "Đúng một phần",
  WRONG: "Sai",
};

export function answered(value?: string[]) {
  return !!value && value.some((v) => v && v.trim());
}

/** "Chi tiết bài làm": đáp án đã chọn, đáp án đúng, điểm đạt được (Hình 18). */
export function ReviewItem({ item }: { item: QuestionReview }) {
  const tone = item.status === "CORRECT" ? "green" : item.status === "PARTIAL" ? "amber" : "red";
  const show = (values: string[]) =>
    item.type === "MCQ"
      ? values.map((v) => `${letters[Number(v)]}. ${item.options?.[Number(v)] ?? ""}`).join(", ")
      : values.filter(Boolean).join(" | ");
  return (
    <div>
      <div className="row between">
        <span className="muted small">
          Câu {item.number} · {TYPE_LABEL[item.type]}
        </span>
        <span className={`badge ${tone}`}>
          {STATUS_LABEL[item.status]} · {num(item.points)} / {num(item.max)}
        </span>
      </div>
      <h3 className="mt-s">{item.content}</h3>
      {item.type === "MCQ" ? (
        (item.options ?? []).map((option, i) => {
          const mine = item.yourAnswer[0] === String(i);
          const right = item.correctAnswer[0] === String(i);
          return (
            <div key={i} className={`option ${right ? "correct" : mine ? "wrong" : ""}`}>
              <span className="letter">{letters[i]}</span>
              <span className="grow">{option}</span>
              {mine && <span className="small muted">Bạn chọn</span>}
              {right && <span className="small green strong">Đáp án đúng</span>}
            </div>
          );
        })
      ) : (
        <div className="stack mt">
          <div className="notice">
            <div>
              <div className="small muted">Câu trả lời của bạn</div>
              <div style={{ whiteSpace: "pre-wrap" }}>{show(item.yourAnswer) || "(Chưa trả lời)"}</div>
            </div>
          </div>
          <div className="notice green">
            <div>
              <div className="small">{item.type === "ESSAY" ? "Đáp án mẫu" : "Đáp án đúng"}</div>
              <div>{show(item.correctAnswer)}</div>
            </div>
          </div>
        </div>
      )}
      {item.aiComment && (
        <div className="notice blue mt">
          <div>
            <div className="small strong">Nhận xét của AI</div>
            {item.aiComment}
          </div>
        </div>
      )}
      {item.explanation && (
        <div className="notice mt">
          <div>
            <div className="small strong">Giải thích</div>
            {item.explanation}
          </div>
        </div>
      )}
    </div>
  );
}
