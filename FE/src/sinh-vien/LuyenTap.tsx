import { useMemo, useState } from "react";
import { RefreshCw, Sparkles } from "lucide-react";
import { studyAssistApi } from "../api/endpoints";
import type { PracticeSet } from "../api/types";
import { Loading, useAction } from "../shared/UI";
import { useLessonPicker } from "./useLessonPicker";

/** Luyện tập từ học liệu (Figma 06 · 11): bộ câu trắc nghiệm không tính điểm, sinh từ phạm vi slide đã chọn. */
export function LuyenTap() {
  const { picker, lessonId, lesson, loading, error } = useLessonPicker();
  const [range, setRange] = useState("");
  const [set, setSet] = useState<PracticeSet>();
  const [picked, setPicked] = useState<Record<number, number>>({});
  const [checked, setChecked] = useState<Record<number, boolean>>({});
  const { run, busy } = useAction();
  const pages = lesson?.slide?.pages ?? 0;
  const ranges = useMemo(() => {
    const list = [{ key: `1-${Math.max(pages, 1)}`, label: `Cả bài · Trang 1–${Math.max(pages, 1)}` }];
    for (let p = 1; p < pages; p++) list.push({ key: `${p}-${p + 1}`, label: `Trang ${p}–${p + 1}` });
    return list;
  }, [pages]);
  if (loading) return <Loading error={error} />;
  const chosen = ranges.some((r) => r.key === range) ? range : ranges[0].key;

  const generate = async () => {
    const [from, to] = chosen.split("-").map(Number);
    const result = await run(() => studyAssistApi.practice(lessonId, from, to));
    if (result) {
      setSet(result);
      setPicked({});
      setChecked({});
    }
  };

  return (
    <>
      <div className="page-head">
        <h1>Luyện tập từ học liệu</h1>
      </div>
      <div className="card section-card practice-setup">
        {picker}
        <label className="req-field">
          <span className="label">Phạm vi slide</span>
          <select className="select" value={chosen} onChange={(e) => setRange(e.target.value)} disabled={!pages}>
            {ranges.map((r) => (
              <option key={r.key} value={r.key}>
                {r.label}
              </option>
            ))}
          </select>
        </label>
        <button className="btn primary" style={{ alignSelf: "flex-start" }} disabled={busy || !lessonId || !pages} onClick={generate}>
          <Sparkles size={18} /> Tạo bộ luyện tập
        </button>
      </div>
      {set?.questions.map((q) => {
        const answer = picked[q.number];
        const done = checked[q.number];
        return (
          <div key={q.number} className="card section-card mt">
            <h2>Câu {q.number} · Trắc nghiệm</h2>
            <p className="qa-q">{q.content}</p>
            <div className="practice-options">
              {q.options.map((o, i) => (
                <label key={i} className={`practice-option ${done && i === q.correctIndex ? "right" : ""} ${done && i === answer && i !== q.correctIndex ? "wrong" : ""}`}>
                  <input
                    type="radio"
                    className="check"
                    name={`q${q.number}`}
                    checked={answer === i}
                    disabled={done}
                    onChange={() => setPicked((p) => ({ ...p, [q.number]: i }))}
                  />
                  {String.fromCharCode(65 + i)}. {o}
                </label>
              ))}
            </div>
            {!done ? (
              <button className="btn" style={{ alignSelf: "flex-start" }} disabled={answer === undefined} onClick={() => setChecked((c) => ({ ...c, [q.number]: true }))}>
                Kiểm tra câu {q.number}
              </button>
            ) : (
              <p className={answer === q.correctIndex ? "green" : "red"}>
                {answer === q.correctIndex ? "Đúng. " : "Chưa đúng. "}
                {q.explanation}
              </p>
            )}
          </div>
        );
      })}
      {set && (
        <button className="btn mt" disabled={busy} onClick={generate}>
          <RefreshCw size={18} /> Tạo bộ mới
        </button>
      )}
      {set && set.questions.length === 0 && <div className="notice amber mt">Slide này chưa đủ nội dung chữ để tạo câu luyện tập.</div>}
    </>
  );
}
