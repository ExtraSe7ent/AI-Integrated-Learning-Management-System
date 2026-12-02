import { useCallback, useEffect, useRef, useState } from "react";
import { Award, CheckCircle2, Clock, Lock, MessageSquareWarning, RefreshCw, Save } from "lucide-react";
import { studentApi } from "../api/endpoints";
import type { Answers, AppealView, AttemptView, PostClassView, PreClassView, StudentQuestion } from "../api/types";
import { QuestionInput, ReviewItem, answered } from "../shared/Quiz";
import { Field, Loading, Modal, useAction, useLoad } from "../shared/UI";
import { clock, dateTime, due, num } from "../shared/format";

/** Câu hỏi đang làm, dãy số câu và nút Câu trước / Câu sau dùng chung cho hai loại bài tập. */
function Runner({
  questions,
  answers,
  onAnswer,
  index,
  setIndex,
  onFinish,
  finishLabel,
  disabled,
}: {
  questions: StudentQuestion[];
  answers: Answers;
  onAnswer: (id: string, value: string[]) => void;
  index: number;
  setIndex: (i: number) => void;
  onFinish: () => void;
  finishLabel: string;
  disabled?: boolean;
}) {
  const q = questions[index];
  if (!q) return null;
  return (
    <div className="quiz-body">
      <div className="row between mb">
        <span className="muted">
          Câu hỏi {index + 1} / {questions.length} · {num(q.points)} điểm
        </span>
        <div className="qnums">
          {questions.map((item, i) => (
            <button
              key={item.id}
              className={`qnum ${i === index ? "current" : answered(answers[item.id]) ? "answered" : ""}`}
              onClick={() => setIndex(i)}
              aria-label={`Câu ${i + 1}`}
            >
              {i + 1}
            </button>
          ))}
        </div>
      </div>
      <h3>{q.content}</h3>
      <QuestionInput question={q} value={answers[q.id] ?? []} onChange={(v) => onAnswer(q.id, v)} disabled={disabled} />
      <div className="row between mt">
        <button className="btn" disabled={index === 0} onClick={() => setIndex(index - 1)}>
          Câu trước
        </button>
        {index < questions.length - 1 ? (
          <button className="btn" onClick={() => setIndex(index + 1)}>
            Câu sau
          </button>
        ) : (
          <button className="btn primary" disabled={disabled} onClick={onFinish}>
            {finishLabel}
          </button>
        )}
      </div>
    </div>
  );
}

/** Saves answers a moment after the last change ("Đã lưu tự động"). */
function useAutosave(save: (answers: Answers) => Promise<unknown>) {
  const timer = useRef<number>();
  const [state, setState] = useState<"idle" | "saving" | "saved">("idle");
  const schedule = useCallback(
    (answers: Answers) => {
      window.clearTimeout(timer.current);
      setState("saving");
      timer.current = window.setTimeout(() => {
        save(answers)
          .then(() => setState("saved"))
          .catch(() => setState("idle"));
      }, 700);
    },
    [save],
  );
  useEffect(() => () => window.clearTimeout(timer.current), []);
  return { schedule, state };
}

/* ================================================================== Bài tập trước lớp (mục 2.4, Hình 13) */

export function PreClass({ lessonId, onChanged }: { lessonId: string; onChanged: () => void }) {
  const { data, setData, error } = useLoad(() => studentApi.preClass(lessonId), [lessonId]);
  const [answers, setAnswers] = useState<Answers>({});
  const [index, setIndex] = useState(0);
  const { run, busy } = useAction();
  const save = useCallback((a: Answers) => studentApi.savePre(lessonId, a), [lessonId]);
  const autosave = useAutosave(save);
  useEffect(() => {
    if (data) setAnswers(data.answers ?? {});
  }, [data]);
  if (!data) return <Loading error={error} />;
  const count = data.questions.filter((q) => answered(answers[q.id])).length;

  const head = (
    <div className="quiz-head">
      <div>
        <div className="strong">Bài tập trước lớp</div>
        <div className="small muted">{data.title}</div>
      </div>
      <div className="row">
        {!data.submitted && data.open && (
          <span className="badge">
            Đã trả lời {count}/{data.questions.length}
          </span>
        )}
        {data.dueAt && (
          <span className="row small muted">
            <Clock size={14} /> Hạn {due(data.dueAt)}
          </span>
        )}
      </div>
    </div>
  );

  if (data.submitted) return <PreDone data={data} head={head} />;
  if (!data.open)
    return (
      <div className="card flat">
        {head}
        <div className="empty">
          <Lock size={32} />
          <h3>{data.lockReason}</h3>
        </div>
      </div>
    );
  return (
    <div className="card flat">
      {head}
      <Runner
        questions={data.questions}
        answers={answers}
        index={index}
        setIndex={setIndex}
        onAnswer={(id, value) => {
          const next = { ...answers, [id]: value };
          setAnswers(next);
          autosave.schedule(next);
        }}
        finishLabel="Nộp bài"
        disabled={busy}
        onFinish={async () => {
          await save(answers).catch(() => undefined);
          const result = await run(() => studentApi.submitPre(lessonId), "Đã nộp bài tập trước lớp");
          if (result) {
            setData(result);
            onChanged();
          }
        }}
      />
    </div>
  );
}

function PreDone({ data, head }: { data: PreClassView; head: React.ReactNode }) {
  return (
    <div className="card flat">
      {head}
      <div className="empty">
        <CheckCircle2 size={36} style={{ color: "var(--green)" }} />
        <h3>
          {data.questions.length} câu hỏi · Đã hoàn thành
        </h3>
        <p>
          Nộp lúc {dateTime(data.submittedAt)} · Kết quả {num(data.score)} / {num(data.maxScore)}
        </p>
      </div>
    </div>
  );
}

/* ================================================================== Bài tập sau lớp (mục 2.5 – 2.7) */

type Mode = { kind: "intro" } | { kind: "attempt"; id: string } | { kind: "summary"; justSubmitted?: AttemptView } | { kind: "detail"; id: string };

export function PostClass({ lessonId, onChanged }: { lessonId: string; onChanged: () => void }) {
  const { data, error, reload } = useLoad(() => studentApi.postClass(lessonId), [lessonId]);
  const [mode, setMode] = useState<Mode>();
  const { run, busy } = useAction();
  useEffect(() => {
    if (data && !mode) setMode(data.attempts.length > 0 && !data.inProgress ? { kind: "summary" } : { kind: "intro" });
  }, [data, mode]);
  useEffect(() => setMode(undefined), [lessonId]);
  if (!data || !mode) return <Loading error={error} />;

  const start = async () => {
    const attempt = await run(() => studentApi.startPost(lessonId));
    if (attempt) setMode({ kind: "attempt", id: attempt.id });
  };
  const finished = (attempt: AttemptView) => {
    reload();
    onChanged();
    setMode({ kind: "summary", justSubmitted: attempt });
  };

  if (mode.kind === "attempt") return <AttemptRunner id={mode.id} title={data.title} onDone={finished} />;
  if (mode.kind === "detail") return <AttemptDetail id={mode.id} onBack={() => setMode({ kind: "summary" })} />;
  if (mode.kind === "summary")
    return (
      <Summary
        data={data}
        justSubmitted={mode.justSubmitted}
        busy={busy}
        onRetry={start}
        onDetail={(id) => setMode({ kind: "detail", id })}
        onChanged={reload}
      />
    );
  return <Intro data={data} busy={busy} onStart={start} />;
}

/** Trang giới thiệu bài tập sau lớp (Hình 14). */
function Intro({ data, busy, onStart }: { data: PostClassView; busy: boolean; onStart: () => void }) {
  return (
    <div className="card flat">
      <div className="quiz-head">
        <span className="strong">Bài tập sau lớp</span>
      </div>
      <div className="quiz-body">
        <h2 className="title-red">{data.title}</h2>
        <div className="grid-4 mt">
          <div className="stat">
            <span className="label">Thời lượng</span>
            <span className="strong">{data.durationMinutes} phút</span>
          </div>
          <div className="stat">
            <span className="label">Số câu · Điểm</span>
            <span className="strong">
              {data.questionCount} câu · {num(data.totalPoints)} điểm
            </span>
          </div>
          <div className="stat">
            <span className="label">Số lượt làm</span>
            <span className="strong">Không giới hạn</span>
          </div>
          <div className="stat">
            <span className="label">Đóng lúc</span>
            <span className="strong">{data.closeAt ? dateTime(data.closeAt) : "Không giới hạn"}</span>
          </div>
        </div>
        <h3 className="mt">Lưu ý trước khi làm</h3>
        <ul className="muted" style={{ paddingLeft: 18, lineHeight: 1.9 }}>
          <li>Đồng hồ đếm ngược từ khi bấm "Bắt đầu làm bài"; hết giờ hệ thống tự nộp bài.</li>
          <li>Đáp án được lưu tự động.</li>
          <li>Được làm lại nhiều lần nhưng chỉ lượt đầu tiên tính điểm.</li>
          <li>Câu chưa trả lời khi hết giờ bị 0 điểm.</li>
          <li>Phần tự luận do AI chấm nháp, giảng viên duyệt trước khi công bố.</li>
        </ul>
        {data.lockReason ? (
          <div className="notice mt">
            <Lock size={16} /> {data.lockReason}
          </div>
        ) : (
          <button className="btn primary mt" disabled={busy} onClick={onStart}>
            {data.inProgress ? `Tiếp tục làm bài · Lượt ${data.inProgress.number}` : "Bắt đầu làm bài"}
          </button>
        )}
      </div>
    </div>
  );
}

/** Làm bài sau lớp: nhãn lượt, đồng hồ, lưu tự động, xác nhận nộp (Hình 15 – 17). */
function AttemptRunner({ id, title, onDone }: { id: string; title: string; onDone: (a: AttemptView) => void }) {
  const { data, error } = useLoad(() => studentApi.attempt(id), [id]);
  const [answers, setAnswers] = useState<Answers>({});
  const [index, setIndex] = useState(0);
  const [confirm, setConfirm] = useState(false);
  const [now, setNow] = useState(Date.now());
  const { run, busy } = useAction();
  const save = useCallback((a: Answers) => studentApi.saveAnswers(id, a), [id]);
  const autosave = useAutosave(save);
  const submitted = useRef(false);

  const submit = useCallback(async () => {
    if (submitted.current) return;
    submitted.current = true;
    const result = await run(async () => {
      await save(answers).catch(() => undefined);
      const current = await studentApi.attempt(id);
      return current.submittedAt ? current : studentApi.submit(id);
    });
    if (result) onDone(result);
    else submitted.current = false;
  }, [answers, id, onDone, run, save]);

  useEffect(() => {
    if (!data) return;
    if (data.submittedAt) {
      onDone(data);
      return;
    }
    setAnswers(data.answers ?? {});
  }, [data, onDone]);
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(t);
  }, []);
  const left = data?.deadlineAt ? new Date(data.deadlineAt).getTime() - now : Infinity;
  useEffect(() => {
    if (data && !data.submittedAt && left <= 0) submit();
  }, [left, data, submit]);

  if (!data) return <Loading error={error} />;
  const count = data.questions.filter((q) => answered(answers[q.id])).length;
  return (
    <div className="card flat">
      <div className="quiz-head">
        <div>
          <div className="strong">{title}</div>
          <div className="row small">
            <span className={`badge ${data.official ? "red" : ""}`}>
              Lượt {data.number} · {data.official ? "Tính điểm" : "Luyện tập"}
            </span>
            <span className="muted row">
              <Save size={13} /> {autosave.state === "saving" ? "Đang lưu…" : "Đã lưu tự động"}
            </span>
          </div>
        </div>
        <div className="row">
          <span className="badge">
            Đã trả lời {count}/{data.questions.length}
          </span>
          <span className={`timer ${left < 60000 ? "red" : ""}`}>
            <Clock size={16} /> Còn lại {clock(left)}
          </span>
        </div>
      </div>
      <Runner
        questions={data.questions}
        answers={answers}
        index={index}
        setIndex={setIndex}
        onAnswer={(qid, value) => {
          const next = { ...answers, [qid]: value };
          setAnswers(next);
          autosave.schedule(next);
        }}
        finishLabel="Nộp bài"
        onFinish={() => setConfirm(true)}
        disabled={busy}
      />
      {confirm && (
        <Modal title={`Nộp bài lượt ${data.number}?`} onClose={() => setConfirm(false)}>
          <p className="muted">
            Bạn đã trả lời {count}/{data.questions.length} câu. Sau khi nộp, bạn không sửa được bài ở lượt này.
            {data.official ? " Điểm của lượt đầu tiên là điểm chính thức." : " Lượt này là lượt luyện tập, không thay đổi điểm chính thức."}
          </p>
          <div className="actions">
            <button className="btn" onClick={() => setConfirm(false)}>
              Quay lại làm tiếp
            </button>
            <button className="btn primary" disabled={busy} onClick={submit}>
              Nộp bài lượt {data.number}
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
}

/** Tổng kết các lượt, phúc khảo (Hình 19 – 21). */
function Summary({
  data,
  justSubmitted,
  busy,
  onRetry,
  onDetail,
  onChanged,
}: {
  data: PostClassView;
  justSubmitted?: AttemptView;
  busy: boolean;
  onRetry: () => void;
  onDetail: (id: string) => void;
  onChanged: () => void;
}) {
  const [appealing, setAppealing] = useState(false);
  const [response, setResponse] = useState<string>();
  const official = data.attempts.find((a) => a.official);
  const responded = official?.appealStatus === "RESPONDED";
  return (
    <div className="card flat">
      <div className="quiz-head">
        <span className="strong">Bài tập sau lớp · Tổng kết</span>
      </div>
      <div className="quiz-body">
        <h2>Tổng kết bài tập</h2>
        {justSubmitted && (
          <div className="notice green mt">
            <CheckCircle2 size={16} />
            <div className="grow">
              Điểm bạn đạt được ở lượt {justSubmitted.number} là {num(justSubmitted.score)} / {num(justSubmitted.maxScore)}
              {justSubmitted.provisional ? " (tạm tính, chờ giảng viên duyệt phần tự luận)" : ""}.
            </div>
            <button className="btn sm" onClick={() => onDetail(justSubmitted.id)}>
              Xem chi tiết
            </button>
          </div>
        )}
        <div className="grid-2 mt" style={{ gridTemplateColumns: "1.4fr 1fr", alignItems: "start" }}>
          <div>
            <div className="card flat">
              <table className="table">
                <thead>
                  <tr>
                    <th>Lượt</th>
                    <th>Nộp lúc</th>
                    <th>Điểm</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {data.attempts.map((a) => (
                    <tr key={a.id}>
                      <td>
                        <button className="link" onClick={() => onDetail(a.id)}>
                          Lượt {a.number}
                        </button>
                        <div className="small muted">{a.official ? "Chính thức" : "Luyện tập"}</div>
                      </td>
                      <td>{dateTime(a.submittedAt)}</td>
                      <td style={{ whiteSpace: "nowrap" }}>
                        <span className="strong">
                          {num(a.score)} / {num(a.maxScore)}
                        </span>
                        {a.provisional && <div className="small muted">tạm tính</div>}
                        {a.previousScore !== undefined && <div className="small muted">Trước đó {num(a.previousScore)}</div>}
                      </td>
                      <td style={{ textAlign: "right" }}>
                        {a.official &&
                          (a.appealStatus === "PENDING" ? (
                            <span className="badge amber">Chờ phản hồi phúc khảo</span>
                          ) : (
                            <button className="btn sm" onClick={() => setAppealing(true)}>
                              Phúc khảo
                            </button>
                          ))}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <button className="btn primary mt" disabled={busy || !data.open} onClick={onRetry}>
              <RefreshCw size={15} /> Làm lại
            </button>
            {!data.open && data.lockReason && <p className="small muted mt-s">{data.lockReason}</p>}
          </div>
          <div className="stack">
            <h3>Lưu ý</h3>
            <div className="row" style={{ alignItems: "flex-start" }}>
              <Award size={18} className="red" />
              <div>
                <div className="strong">Điểm chính thức</div>
                <div className="small muted">Chỉ điểm của lượt 1 được tính là điểm chính thức. Các lượt sau là luyện tập.</div>
              </div>
            </div>
            <div className="row" style={{ alignItems: "flex-start" }}>
              <MessageSquareWarning size={18} className="red" />
              <div>
                <div className="strong">Phúc khảo</div>
                {responded ? (
                  <>
                    <div className="small muted">Giảng viên đã phản hồi yêu cầu phúc khảo. Điểm Lượt 1 đã được cập nhật.</div>
                    <button className="link small" onClick={() => setResponse(official?.appealId)}>
                      Xem phản hồi
                    </button>
                  </>
                ) : (
                  <div className="small muted">Nếu thấy bài chấm chưa chính xác, bạn có thể gửi yêu cầu phúc khảo cho giảng viên.</div>
                )}
              </div>
            </div>
          </div>
        </div>
      </div>
      {appealing && official && (
        <AppealDialog attemptId={official.id} onClose={() => setAppealing(false)} onSent={() => { setAppealing(false); onChanged(); }} />
      )}
      {response && <AppealResponse id={response} onClose={() => setResponse(undefined)} />}
    </div>
  );
}

/** Hộp "Gửi yêu cầu phúc khảo · Lượt 1" (Hình 20). */
function AppealDialog({ attemptId, onClose, onSent }: { attemptId: string; onClose: () => void; onSent: () => void }) {
  const { data } = useLoad(() => studentApi.attempt(attemptId), [attemptId]);
  const [question, setQuestion] = useState("");
  const [reason, setReason] = useState("");
  const { run, busy } = useAction();
  return (
    <Modal title="Gửi yêu cầu phúc khảo · Lượt 1" onClose={onClose}>
      <p className="muted">Yêu cầu được gửi đến giảng viên phụ trách. Bạn sẽ nhận thông báo khi có kết quả.</p>
      <div className="stack mt">
        <Field label="Câu cần phúc khảo">
          <select className="select" value={question} onChange={(e) => setQuestion(e.target.value)}>
            <option value="">Chọn câu</option>
            {data?.questions.map((q) => (
              <option key={q.id} value={q.id}>
                Câu {q.number}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Lý do phúc khảo">
          <textarea className="textarea" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Nêu lý do bạn cho rằng câu này chấm chưa chính xác" />
        </Field>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || !question || !reason.trim()}
          onClick={async () => {
            const ok = await run(() => studentApi.appeal(attemptId, question, reason), "Đã gửi yêu cầu phúc khảo");
            if (ok) onSent();
          }}
        >
          Gửi yêu cầu
        </button>
      </div>
    </Modal>
  );
}

function AppealResponse({ id, onClose }: { id: string; onClose: () => void }) {
  const { data, error } = useLoad<AppealView>(() => studentApi.appealDetail(id), [id]);
  return (
    <Modal title="Phản hồi phúc khảo" onClose={onClose}>
      {!data ? (
        <Loading error={error} />
      ) : (
        <div className="stack mt">
          <div className="muted small">
            Câu {data.questionNumber} · {data.lessonTitle}
          </div>
          <div className="bubble">
            <div className="who">Lý do của bạn</div>
            {data.reason}
          </div>
          <div className="bubble mine">
            <div className="who">
              {data.respondedByName} · {dateTime(data.respondedAt)}
            </div>
            {data.response}
          </div>
          <div className="notice green">
            Điểm câu {data.questionNumber}: {num(data.oldPoints)} → {num(data.newPoints)} / {num(data.maxPoints)} · Tổng điểm lượt 1:{" "}
            {num(data.oldTotal)} → {num(data.newTotal)}
          </div>
        </div>
      )}
    </Modal>
  );
}

/** "Chi tiết bài làm · Lượt N" (Hình 18). */
export function AttemptDetail({ id, onBack, load = studentApi.attempt }: { id: string; onBack: () => void; load?: (id: string) => Promise<AttemptView> }) {
  const { data, error } = useLoad(() => load(id), [id]);
  const [index, setIndex] = useState(0);
  if (!data) return <Loading error={error} />;
  const review = data.review ?? [];
  const item = review[index];
  return (
    <div className="card flat">
      <div className="quiz-head">
        <div>
          <div className="strong">Chi tiết bài làm · Lượt {data.number}</div>
          <div className="small muted">
            {num(data.score)} / {num(data.maxScore)}
            {data.provisional ? " · tạm tính" : ""}
          </div>
        </div>
        <div className="qnums">
          {review.map((r, i) => (
            <button
              key={r.questionId}
              className={`qnum ${r.status === "CORRECT" ? "correct" : r.status === "WRONG" ? "wrong" : "partial"} ${i === index ? "current" : ""}`}
              onClick={() => setIndex(i)}
            >
              {i + 1}
            </button>
          ))}
        </div>
      </div>
      <div className="quiz-body">
        {item && <ReviewItem item={item} />}
        <div className="row between mt">
          <button className="btn" onClick={onBack}>
            Quay lại tổng kết
          </button>
          <div className="row">
            <button className="btn" disabled={index === 0} onClick={() => setIndex(index - 1)}>
              Câu trước
            </button>
            <button className="btn" disabled={index >= review.length - 1} onClick={() => setIndex(index + 1)}>
              Câu sau
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
