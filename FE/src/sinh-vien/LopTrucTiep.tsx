import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { CheckCircle2, Clock, Hourglass, Trophy, XCircle } from "lucide-react";
import { liveApi } from "../api/endpoints";
import type { MyLiveResult, StudentLiveView } from "../api/types";
import { ApiError } from "../api/client";
import { useAction } from "../shared/UI";
import { letters, num } from "../shared/format";
import { TYPE_LABEL } from "../shared/Quiz";

/** "Hãy nhập mã để làm bài" (mục 2.8 bước 1 – 2, Hình 22). */
export function NhapMa() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const prefill = (params.get("ma") ?? "").replace(/\D/g, "").slice(0, 6);
  const [digits, setDigits] = useState<string[]>(Array.from({ length: 6 }, (_, i) => prefill[i] ?? ""));
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);
  const refs = useRef<(HTMLInputElement | null)[]>([]);
  const code = digits.join("");

  const set = (i: number, value: string) => {
    const clean = value.replace(/\D/g, "");
    if (clean.length > 1) {
      const next = clean.slice(0, 6).split("");
      setDigits([...next, ...Array(6 - next.length).fill("")]);
      refs.current[Math.min(next.length, 5)]?.focus();
      return;
    }
    const next = [...digits];
    next[i] = clean;
    setDigits(next);
    setError(undefined);
    if (clean && i < 5) refs.current[i + 1]?.focus();
  };

  const join = async () => {
    setBusy(true);
    try {
      const { sessionId } = await liveApi.join(code);
      navigate(`/sinh-vien/lop-truc-tiep/${sessionId}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Mã không đúng hoặc phiên đã kết thúc.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="card" style={{ maxWidth: 560, margin: "40px auto", textAlign: "center", padding: "40px 32px" }}>
      <h1 style={{ textTransform: "none" }}>Hãy nhập mã để làm bài</h1>
      <p className="muted mt-s mb">Nhập mã 6 số do giảng viên cung cấp trên màn chiếu.</p>
      <div className={`code-boxes ${error ? "invalid" : ""}`}>
        {digits.map((d, i) => (
          <input
            key={i}
            ref={(el) => (refs.current[i] = el)}
            inputMode="numeric"
            aria-label={`Số thứ ${i + 1}`}
            value={d}
            onChange={(e) => set(i, e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Backspace" && !d && i > 0) refs.current[i - 1]?.focus();
              if (e.key === "Enter" && code.length === 6) join();
            }}
          />
        ))}
      </div>
      {error && <div className="notice red mt" style={{ justifyContent: "center" }}>{error}</div>}
      <button className="btn primary mt" style={{ minWidth: 200 }} disabled={busy || code.length !== 6} onClick={join}>
        Tham gia
      </button>
    </div>
  );
}

/** Phòng chờ, câu hỏi, kết quả câu, kết thúc và bảng xếp hạng (mục 2.8 bước 3 – 9, Hình 23 – 26). */
export function PhienTrucTiep() {
  const { sessionId = "" } = useParams();
  const navigate = useNavigate();
  const [view, setView] = useState<StudentLiveView>();
  const [error, setError] = useState<string>();
  const [choice, setChoice] = useState<string[]>([]);
  const [now, setNow] = useState(Date.now());
  const fetchedAt = useRef(Date.now());
  const { run, busy } = useAction();

  useEffect(() => {
    let alive = true;
    const tick = () =>
      liveApi
        .state(sessionId)
        .then((v) => {
          if (!alive) return;
          fetchedAt.current = Date.now();
          setView(v);
        })
        .catch((e: Error) => alive && setError(e.message));
    tick();
    const poll = setInterval(tick, 1000);
    const clockTimer = setInterval(() => setNow(Date.now()), 250);
    return () => {
      alive = false;
      clearInterval(poll);
      clearInterval(clockTimer);
    };
  }, [sessionId]);

  const questionId = view?.question?.id;
  useEffect(() => setChoice([]), [questionId]);

  if (error) return <div className="notice red">{error}</div>;
  if (!view) return <div className="spinner">Đang vào phiên…</div>;
  const { state } = view;
  const remaining = Math.max(0, state.remainingMs - (now - fetchedAt.current));

  if (state.phase === "ENDED" && view.result) return <Ended view={view} result={view.result} onHome={() => navigate("/sinh-vien/tong-quan")} />;

  const header = (
    <div className="row between mb">
      <div>
        <div className="small muted">
          {view.courseCode} · {view.courseName}
        </div>
        <h2>{view.title}</h2>
      </div>
      {(state.phase === "QUESTION" || state.phase === "REVEAL") && (
        <div className="row">
          <span className="badge">
            Câu {state.index + 1} / {state.total}
          </span>
          {state.phase === "QUESTION" && (
            <span className={`timer ${remaining < 5000 ? "red" : ""}`}>
              <Clock size={16} /> {Math.ceil(remaining / 1000)} giây
            </span>
          )}
        </div>
      )}
    </div>
  );

  if (state.phase === "WAITING")
    return (
      <div className="card" style={{ maxWidth: 640, margin: "30px auto", textAlign: "center", padding: 40 }}>
        {header}
        <Hourglass size={40} className="red" style={{ margin: "10px auto" }} />
        <h2>Vui lòng chờ giảng viên bắt đầu</h2>
        <p className="muted mt-s">Bạn đã vào phòng chờ của phiên "{view.title}".</p>
      </div>
    );
  if (state.phase === "COUNTDOWN")
    return (
      <div className="card" style={{ maxWidth: 640, margin: "30px auto", textAlign: "center", padding: 40 }}>
        <p className="muted">Phiên bắt đầu sau</p>
        <div className="countdown">{Math.max(1, Math.ceil(remaining / 1000))}</div>
      </div>
    );
  if (state.phase === "FINISHED")
    return (
      <div className="card" style={{ maxWidth: 640, margin: "30px auto", textAlign: "center", padding: 40 }}>
        {header}
        <CheckCircle2 size={40} className="green" style={{ margin: "10px auto" }} />
        <h2>Bạn đã trả lời xong các câu hỏi</h2>
        <p className="muted mt-s">Chờ giảng viên kết thúc phiên để xem kết quả và thứ hạng.</p>
      </div>
    );

  const q = view.question!;
  const answered = !!view.myAnswer;
  const reveal = state.phase === "REVEAL";
  const selected = view.myAnswer ?? choice;
  const toggle = (i: string) => {
    if (answered || reveal) return;
    if (q.type === "MULTI") setChoice((c) => (c.includes(i) ? c.filter((x) => x !== i) : [...c, i]));
    else setChoice([i]);
  };

  return (
    <div className="card" style={{ maxWidth: 760, margin: "0 auto" }}>
      {header}
      <div className="small muted">
        {TYPE_LABEL[q.type]}
        {q.type === "MULTI" && " · chọn tất cả đáp án đúng"}
      </div>
      <h2 className="mt-s">{q.content}</h2>
      {q.type === "FILL" ? (
        <input
          className="input mt"
          placeholder="Nhập đáp án ngắn"
          disabled={answered || reveal}
          value={selected[0] ?? ""}
          onChange={(e) => setChoice([e.target.value])}
        />
      ) : (
        (q.options ?? []).map((option, i) => {
          const key = String(i);
          const isCorrect = reveal && view.correct?.includes(key);
          const isWrong = reveal && selected.includes(key) && !view.correct?.includes(key);
          return (
            <button
              key={i}
              className={`option ${selected.includes(key) ? "on" : ""} ${isCorrect ? "correct" : ""} ${isWrong ? "wrong" : ""}`}
              onClick={() => toggle(key)}
              disabled={answered || reveal}
            >
              <span className="letter">{letters[i]}</span>
              {option}
            </button>
          );
        })
      )}
      {reveal ? (
        <div className="stack mt">
          <div className={`notice ${view.lastCorrect ? "green" : "red"}`}>
            {view.lastCorrect ? <CheckCircle2 size={18} /> : <XCircle size={18} />}
            <strong>{view.lastCorrect ? "Chính xác!" : answered ? "Chưa đúng" : "Hết giờ"}</strong>
            {q.type === "FILL" && <span>· Đáp án: {view.correct?.join(" / ")}</span>}
          </div>
          {view.explanation && (
            <div className="notice">
              <div>
                <div className="small strong">Giải thích của giảng viên</div>
                {view.explanation}
              </div>
            </div>
          )}
        </div>
      ) : answered ? (
        <div className="notice blue mt">Đã gửi đáp án. Chờ hết giờ để xem kết quả.</div>
      ) : (
        <button
          className="btn primary mt"
          disabled={busy || choice.length === 0 || !choice.some((c) => c.trim())}
          onClick={() => run(async () => setView(await liveApi.answer(sessionId, q.id, choice)))}
        >
          Gửi đáp án
        </button>
      )}
    </div>
  );
}

function Ended({ view, result, onHome }: { view: StudentLiveView; result: MyLiveResult; onHome: () => void }) {
  const [review, setReview] = useState<number>();
  if (review !== undefined) {
    const item = result.review[review];
    return (
      <div className="card" style={{ maxWidth: 760, margin: "0 auto" }}>
        <div className="row between mb">
          <span className="badge">
            Câu {item.number} / {result.review.length}
          </span>
          <span className={`badge ${item.correctAnswer ? "green" : "red"}`}>{item.correctAnswer ? "Chính xác" : "Chưa đúng"}</span>
        </div>
        <h2>{item.content}</h2>
        {item.type === "FILL" ? (
          <div className="stack mt">
            <div className="notice">Bạn trả lời: {item.yourAnswer.join(", ") || "(không trả lời)"}</div>
            <div className="notice green">Đáp án: {item.correct.join(" / ")}</div>
          </div>
        ) : (
          (item.options ?? []).map((o, i) => (
            <div
              key={i}
              className={`option ${item.correct.includes(String(i)) ? "correct" : item.yourAnswer.includes(String(i)) ? "wrong" : ""}`}
            >
              <span className="letter">{letters[i]}</span>
              {o}
            </div>
          ))
        )}
        {item.explanation && <div className="notice mt">Giải thích của giảng viên: {item.explanation}</div>}
        <div className="row between mt">
          <button className="btn" onClick={() => setReview(undefined)}>
            Quay lại kết quả
          </button>
          <div className="row">
            <button className="btn" disabled={review === 0} onClick={() => setReview(review - 1)}>
              Câu trước
            </button>
            <button className="btn" disabled={review >= result.review.length - 1} onClick={() => setReview(review + 1)}>
              Câu sau
            </button>
          </div>
        </div>
      </div>
    );
  }
  return (
    <div style={{ maxWidth: 820, margin: "0 auto" }}>
      <div className="card" style={{ textAlign: "center" }}>
        <Trophy size={40} className="red" style={{ margin: "0 auto 8px" }} />
        <h1 style={{ textTransform: "none" }}>Phiên đã kết thúc</h1>
        <p className="muted">{view.title}</p>
        <h3 className="mt">Kết quả của bạn</h3>
        <div className="grid-4 mt">
          <div className="stat">
            <span className="value">
              {result.rank}/{result.participants}
            </span>
            <span className="label">Hạng của bạn</span>
          </div>
          <div className="stat">
            <span className="value">{result.score.toLocaleString("vi-VN")}</span>
            <span className="label">Tổng điểm</span>
          </div>
          <div className="stat">
            <span className="value">
              {result.correct}/{result.total}
            </span>
            <span className="label">Số câu đúng</span>
          </div>
          <div className="stat">
            <span className="value">{num(result.averageSeconds, 1)}s</span>
            <span className="label">Thời gian trả lời TB</span>
          </div>
        </div>
      </div>
      <div className="card mt">
        <h3 className="mb">Bảng xếp hạng</h3>
        <ol className="rank-list">
          {result.leaderboard.map((r) => (
            <li key={r.studentId} className={r.rank === result.rank ? "me" : ""}>
              <span className="pos">{r.rank}</span>
              <span className="grow">{r.name}</span>
              <span className="muted small">{r.correct} câu đúng</span>
              <span className="strong">{r.score.toLocaleString("vi-VN")}</span>
            </li>
          ))}
        </ol>
        <div className="row mt">
          <button className="btn" onClick={() => setReview(0)}>
            Xem lại câu hỏi
          </button>
          <button className="btn primary" onClick={onHome}>
            Về Tổng quan
          </button>
        </div>
      </div>
    </div>
  );
}
