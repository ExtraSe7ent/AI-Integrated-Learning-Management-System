import { appOrigin, copyText } from "../shared/native";
import { useEffect, useRef, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import QRCode from "qrcode";
import { Check, ChevronRight, Clock, Copy, Download, GripVertical, Info, Pencil, Play, Plus, Sparkles, Square, Trash2, X } from "lucide-react";
import { lecturerApi, lessonApi, liveApi } from "../api/endpoints";
import type { LiveHostView, LiveQuestionView, LiveResultView, LiveType } from "../api/types";
import { download } from "../shared/excel";
import { Empty, Field, Loading, Modal, StatusBadge, useAction, useLoad, useToast } from "../shared/UI";
import { date, initials, letters, num, time } from "../shared/format";
import { TYPE_LABEL } from "../shared/Quiz";

const spaced = (code: string) => `${code.slice(0, 3)} ${code.slice(3)}`;
const duration = (seconds: number) => {
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return m > 0 ? `${m} phút${s ? ` ${s} giây` : ""}` : `${s} giây`;
};

/** Danh sách phiên Hỏi trên lớp (mục 3.7 bước 1, Hình 37). */
export function DanhSachPhien() {
  const navigate = useNavigate();
  const [course, setCourse] = useState("");
  const [range, setRange] = useState("");
  const courses = useLoad(() => lecturerApi.courses({}), []);
  const from = range ? new Date(Date.now() - Number(range) * 86400000).toISOString() : undefined;
  const { data, error } = useLoad(() => liveApi.sessions({ courseId: course || undefined, from }), [course, range]);
  return (
    <>
      <div className="page-head">
        <h1>Hỏi trên lớp</h1>
        <button className="btn primary" onClick={() => navigate("/giang-vien/lop-truc-tiep/tao")}>
          <Plus size={15} /> Tạo phiên mới
        </button>
      </div>
      <div className="filters labeled">
        <label className="req-field" style={{ width: 280 }}>
          <span className="label">Môn học</span>
        <select className="select" value={course} onChange={(e) => setCourse(e.target.value)}>
          <option value="">Tất cả môn học</option>
          {courses.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.code} · {c.name}
            </option>
          ))}
        </select>
        </label>
        <label className="req-field" style={{ width: 300 }}>
          <span className="label">Khoảng thời gian</span>
          <select className="select" value={range} onChange={(e) => setRange(e.target.value)}>
            <option value="">Mọi thời gian</option>
            <option value="7">7 ngày qua</option>
            <option value="30">30 ngày qua</option>
          </select>
        </label>
      </div>
      {!data ? (
        <Loading error={error} />
      ) : (
        <div className="card flat">
          {data.length === 0 ? (
            <Empty title="Chưa có phiên nào">Bấm "Tạo phiên mới" để đặt câu hỏi cho sinh viên ngay trong giờ học.</Empty>
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Mã phiên</th>
                  <th>Bài học · Khóa học</th>
                  <th>Ngày diễn ra</th>
                  <th>Trạng thái</th>
                  <th>Tham gia</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {data.map((s) => (
                  <tr key={s.id}>
                    <td className="strong">{spaced(s.code)}</td>
                    <td>
                      <div className="strong">{s.title}</div>
                      <div className="small muted">
                        {s.lessonTitle} · {s.courseCode}
                      </div>
                    </td>
                    <td>{date(s.date)}</td>
                    <td>
                      <StatusBadge status={s.status} />
                    </td>
                    <td>
                      {s.joined}/{s.enrolled}
                    </td>
                    <td>
                      {s.status === "ENDED" ? (
                        <button className="btn sm" onClick={() => navigate(`/giang-vien/lop-truc-tiep/${s.id}/ket-qua`)}>
                          Xem kết quả
                        </button>
                      ) : (
                        <button className="btn sm" onClick={() => navigate(`/giang-vien/lop-truc-tiep/${s.id}`)}>
                          {s.status === "WAITING" ? "Mở phiên" : "Theo dõi"}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </>
  );
}

type Draft = Omit<LiveQuestionView, "id" | "number">;

/** Tạo phiên: chọn khóa học, bài học và soạn câu hỏi (mục 3.7 bước 2 – 5, Hình 38). */
export function TaoPhien() {
  const navigate = useNavigate();
  const courses = useLoad(() => lecturerApi.courses({}), []);
  const [courseId, setCourseId] = useState("");
  const lessons = useLoad(() => (courseId ? lessonApi.list(courseId) : Promise.resolve([])), [courseId]);
  const [lessonId, setLessonId] = useState("");
  const [questions, setQuestions] = useState<Draft[]>([]);
  const [adding, setAdding] = useState(false);
  const [editing, setEditing] = useState<number>();
  const [dragging, setDragging] = useState<number>();
  const [aiOpen, setAiOpen] = useState(false);
  const [suggestions, setSuggestions] = useState<Draft[]>([]);
  const [editingSuggestion, setEditingSuggestion] = useState<Draft>();
  const { run, busy } = useAction();
  const total = questions.reduce((sum, q) => sum + q.seconds, 0);

  return (
    <>
      <div className="crumbs">
        <Link to="/giang-vien/lop-truc-tiep">Hỏi trên lớp</Link> <ChevronRight size={13} /> Tạo phiên
      </div>
      <div className="page-head">
        <h1>Tạo phiên mới</h1>
        <div className="row">
          <button className="btn" onClick={() => navigate("/giang-vien/lop-truc-tiep")}>
            Hủy
          </button>
          <button
            className="btn primary"
            disabled={busy || !lessonId || questions.length === 0}
            onClick={async () => {
              const created = await run(() => liveApi.create({ courseId, lessonId, questions }), "Đã tạo phiên");
              if (created) navigate(`/giang-vien/lop-truc-tiep/${created.session.id}`, { replace: true });
            }}
          >
            Tạo phiên
          </button>
        </div>
      </div>
      <div className="info-banner">
        <Info size={16} />
        <div>
          <strong>Sau khi tạo phiên</strong>
          <span>Hệ thống cấp một mã gồm 6 số. Sinh viên nhập mã này để tham gia. Bạn bấm "Bắt đầu phiên" khi sẵn sàng.</span>
        </div>
      </div>
      <div className="live-form">
        <div className="live-form-fields">
          <Field label="Khóa học">
            <select
              className="select"
              value={courseId}
              onChange={(e) => {
                setCourseId(e.target.value);
                setLessonId("");
              }}
            >
              <option value="">Chọn khóa học</option>
              {courses.data?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.code} · {c.name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Bài học">
            <select className="select" value={lessonId} disabled={!courseId} onChange={(e) => setLessonId(e.target.value)}>
              <option value="">Chọn bài học</option>
              {lessons.data?.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.title}
                </option>
              ))}
            </select>
          </Field>
        </div>
      </div>
      {lessonId && (
        <>
          <div className="section-title row between">
            <h2>Câu hỏi của phiên</h2>
            <div className="row">
              <button className="btn" disabled={busy} onClick={() => setAiOpen(true)}>
                <Sparkles size={15} /> Tạo bằng AI
              </button>
              <button className="btn" onClick={() => setAdding(true)}>
                <Plus size={15} /> Thêm câu hỏi
              </button>
            </div>
          </div>
          {adding && <LiveQuestionForm onCancel={() => setAdding(false)} onSave={(q) => { setQuestions((list) => [...list, q]); setAdding(false); }} />}
          {suggestions.map((s, i) =>
            editingSuggestion === s ? (
              <LiveQuestionForm
                key={`ai-${i}`}
                initial={s}
                saveLabel="Lưu thay đổi"
                onCancel={() => setEditingSuggestion(undefined)}
                onSave={(q) => {
                  setSuggestions((list) => list.map((x) => (x === s ? q : x)));
                  setEditingSuggestion(undefined);
                }}
              />
            ) : (
              <div key={`ai-${i}`} className="card mb">
                <div className="row between">
                  <div className="row small muted">
                    <span className="strong" style={{ color: "var(--ink)" }}>
                      Gợi ý {i + 1}
                    </span>
                    · {TYPE_LABEL[s.type]} <span className="badge blue">AI gợi ý</span>
                  </div>
                  <div className="row">
                    <button className="btn sm" onClick={() => setEditingSuggestion(s)}>
                      <Pencil size={13} /> Sửa
                    </button>
                    <button
                      className="btn sm primary"
                      onClick={() => {
                        setQuestions((list) => [...list, s]);
                        setSuggestions((list) => list.filter((x) => x !== s));
                      }}
                    >
                      Thêm vào phiên
                    </button>
                    <button className="btn ghost sm" onClick={() => setSuggestions((list) => list.filter((x) => x !== s))} aria-label="Bỏ gợi ý">
                      <X size={14} />
                    </button>
                  </div>
                </div>
                <div className="mt-s">{s.content}</div>
                <div className="small muted mt-s">
                  Đáp án đúng:{" "}
                  {s.type === "FILL" ? s.correct.join(", ") : s.correct.map((c) => `${letters[Number(c)]}. ${s.options?.[Number(c)]}`).join(", ")}
                </div>
                <span className="badge">
                  <Clock size={12} /> {s.seconds} giây
                </span>
              </div>
            ),
          )}
          {questions.length === 0 && suggestions.length === 0 && !adding && (
            <div className="empty-dashed">
              <strong>Phiên chưa có câu hỏi nào</strong>
              <span>Thêm ít nhất 1 câu hỏi để tạo phiên.</span>
            </div>
          )}
          {questions.length > 0 && (
            <div className="live-qlist">
              {questions.map((q, i) =>
                editing === i ? (
                  <LiveQuestionForm
                    key={i}
                    initial={q}
                    saveLabel="Lưu thay đổi"
                    onCancel={() => setEditing(undefined)}
                    onSave={(next) => {
                      setQuestions((list) => list.map((x, k) => (k === i ? next : x)));
                      setEditing(undefined);
                    }}
                  />
                ) : (
                  <div
                    key={i}
                    className={`live-qrow ${dragging === i ? "dragging" : ""}`}
                    draggable
                    onDragStart={() => setDragging(i)}
                    onDragEnd={() => setDragging(undefined)}
                    onDragOver={(e) => {
                      e.preventDefault();
                      if (dragging === undefined || dragging === i) return;
                      setQuestions((list) => {
                        const next = [...list];
                        const [moved] = next.splice(dragging, 1);
                        next.splice(i, 0, moved);
                        return next;
                      });
                      setDragging(i);
                    }}
                  >
                    <GripVertical size={16} className="grip" aria-label="Kéo để đổi thứ tự" />
                    <span className="num">{i + 1}</span>
                    <div className="grow">
                      <div className="strong">{q.content}</div>
                      <div className="small-13 muted">
                        {TYPE_LABEL[q.type]} · Đáp án đúng:{" "}
                        {q.type === "FILL" ? q.correct.join(", ") : q.correct.map((c) => q.options?.[Number(c)]).join(", ")}
                      </div>
                    </div>
                    <span className="tag gray">
                      <Clock size={12} /> {q.seconds} giây
                    </span>
                    <button className="btn sm" onClick={() => setEditing(i)}>
                      Sửa
                    </button>
                    <button className="row-action" onClick={() => setQuestions((list) => list.filter((_, k) => k !== i))} aria-label="Xóa câu hỏi">
                      <Trash2 size={16} />
                    </button>
                  </div>
                ),
              )}
              <div className="live-qfoot">
                <Clock size={14} /> {questions.length} câu · tổng thời gian trả lời {duration(total)}
              </div>
            </div>
          )}
        </>
      )}
      {aiOpen && (
        <LiveAiDialog
          lessonId={lessonId}
          onClose={() => setAiOpen(false)}
          onResult={(items) => {
            setSuggestions((old) => [...old, ...items]);
            setAiOpen(false);
          }}
        />
      )}
    </>
  );
}

function LiveAiDialog({ lessonId, onClose, onResult }: { lessonId: string; onClose: () => void; onResult: (items: Draft[]) => void }) {
  const [count, setCount] = useState(3);
  const { run, busy } = useAction();
  return (
    <Modal title="Tạo câu hỏi bằng AI" onClose={onClose}>
      <div className="stack mt">
        <Field label="Số câu">
          <input className="input" type="number" min={1} max={10} value={count} onChange={(e) => setCount(Number(e.target.value))} />
        </Field>
        <p className="small muted">Câu AI gợi ý chưa được thêm vào phiên; câu nào bạn bấm "Thêm vào phiên" mới được thêm.</p>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || count < 1 || count > 10}
          onClick={async () => {
            const items = await run(() => liveApi.suggest(lessonId, count));
            if (items) onResult(items.map(({ id: _id, number: _n, ...rest }) => rest));
          }}
        >
          <Sparkles size={15} /> {busy ? "Đang tạo…" : "Tạo gợi ý"}
        </button>
      </div>
    </Modal>
  );
}

function LiveQuestionForm({
  initial,
  saveLabel = "Thêm vào phiên",
  onSave,
  onCancel,
}: {
  initial?: Draft;
  saveLabel?: string;
  onSave: (q: Draft) => void;
  onCancel: () => void;
}) {
  const [type, setType] = useState<LiveType>(initial?.type ?? "MCQ");
  const [content, setContent] = useState(initial?.content ?? "");
  const [options, setOptions] = useState([...(initial?.options ?? []), "", "", "", ""].slice(0, 4));
  const [correct, setCorrect] = useState<string[]>(initial && initial.type !== "FILL" ? initial.correct : []);
  const [accepted, setAccepted] = useState(initial && initial.type === "FILL" ? initial.correct.join(", ") : "");
  const [seconds, setSeconds] = useState(initial?.seconds ?? 20);
  const [explanation, setExplanation] = useState(initial?.explanation ?? "");
  const filled = options.filter((o) => o.trim());
  const valid =
    content.trim() &&
    (type === "FILL" ? accepted.split(",").some((a) => a.trim()) : filled.length >= 2 && correct.length > 0 && correct.every((c) => options[Number(c)]?.trim()));
  return (
    <div className="card mb" style={{ borderColor: "var(--red-line)" }}>
      <div className="grid-3">
        <Field label="Dạng câu hỏi">
          <select
            className="select"
            value={type}
            onChange={(e) => {
              setType(e.target.value as LiveType);
              setCorrect([]);
            }}
          >
            <option value="MCQ">Trắc nghiệm (một đáp án)</option>
            <option value="MULTI">Nhiều đáp án</option>
            <option value="FILL">Điền đáp án ngắn</option>
          </select>
        </Field>
        <Field label="Thời gian trả lời">
          <select className="select" value={seconds} onChange={(e) => setSeconds(Number(e.target.value))}>
            {[10, 20, 30, 45, 60, 90].map((s) => (
              <option key={s} value={s}>
                {s} giây
              </option>
            ))}
          </select>
        </Field>
      </div>
      <div className="stack mt">
        <Field label="Nội dung câu hỏi">
          <textarea className="textarea" style={{ minHeight: 60 }} value={content} onChange={(e) => setContent(e.target.value)} />
        </Field>
        {type === "FILL" ? (
          <Field label="Đáp án đúng" hint="Ngăn cách các đáp án chấp nhận bằng dấu phẩy, ví dụ: 404, 404 Not Found">
            <input className="input" value={accepted} onChange={(e) => setAccepted(e.target.value)} />
          </Field>
        ) : (
          options.map((o, i) => (
            <div key={i} className="row">
              <input
                type={type === "MCQ" ? "radio" : "checkbox"}
                name="live-correct"
                style={{ accentColor: "var(--red)" }}
                checked={correct.includes(String(i))}
                onChange={() =>
                  setCorrect((c) => (type === "MCQ" ? [String(i)] : c.includes(String(i)) ? c.filter((x) => x !== String(i)) : [...c, String(i)]))
                }
                aria-label={`Đáp án đúng ${letters[i]}`}
              />
              <span className="strong">{letters[i]}</span>
              <input
                className="input"
                value={o}
                onChange={(e) => {
                  const next = [...options];
                  next[i] = e.target.value;
                  setOptions(next);
                }}
              />
            </div>
          ))
        )}
        <Field label="Giải thích (hiện cho sinh viên sau khi hết giờ)">
          <input className="input" value={explanation} onChange={(e) => setExplanation(e.target.value)} />
        </Field>
      </div>
      <div className="row mt" style={{ justifyContent: "flex-end" }}>
        <button className="btn" onClick={onCancel}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={!valid}
          onClick={() =>
            onSave({
              type,
              content: content.trim(),
              options: type === "FILL" ? [] : options.map((o) => o.trim()).filter(Boolean),
              correct: type === "FILL" ? accepted.split(",").map((a) => a.trim()).filter(Boolean) : correct,
              explanation: explanation || undefined,
              seconds,
            })
          }
        >
          {saveLabel}
        </button>
      </div>
    </div>
  );
}

/** Phòng chờ với mã tham gia, QR và điều khiển phiên đang diễn ra (mục 3.7 bước 5 – 9, Hình 39 – 40). */
export function DieuKhienPhien() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const [view, setView] = useState<LiveHostView>();
  const [error, setError] = useState<string>();
  const [qr, setQr] = useState<string>();
  const [now, setNow] = useState(Date.now());
  const fetchedAt = useRef(Date.now());
  const { run, busy } = useAction();

  useEffect(() => {
    let alive = true;
    const tick = () =>
      liveApi
        .host(id)
        .then((v) => {
          if (!alive) return;
          fetchedAt.current = Date.now();
          setView(v);
        })
        .catch((e: Error) => alive && setError(e.message));
    tick();
    const poll = setInterval(tick, 1500);
    const clock = setInterval(() => setNow(Date.now()), 250);
    return () => {
      alive = false;
      clearInterval(poll);
      clearInterval(clock);
    };
  }, [id]);
  const code = view?.session.code;
  useEffect(() => {
    if (code) QRCode.toDataURL(`${appOrigin()}/sinh-vien/lop-truc-tiep?ma=${code}`, { margin: 1, width: 180 }).then(setQr);
  }, [code]);
  useEffect(() => {
    if (view?.state.phase === "ENDED") navigate(`/giang-vien/lop-truc-tiep/${id}/ket-qua`, { replace: true });
  }, [view?.state.phase, id, navigate]);

  if (!view) return <Loading error={error} />;
  const { session, state } = view;
  const remaining = Math.max(0, state.remainingMs - (now - fetchedAt.current));
  const q = state.index >= 0 ? view.questions[state.index] : undefined;
  const stats = view.current;

  return (
    <>
      <div className="crumbs">
        <Link to="/giang-vien/lop-truc-tiep">Hỏi trên lớp</Link> <ChevronRight size={13} /> Phiên {spaced(session.code)}
      </div>
      <div className="page-head">
        <div>
          <div className="row">
            <div className="title-red">Phiên {spaced(session.code)}</div>
            <StatusBadge status={session.status} />
          </div>
          <p>
            {session.lessonTitle} · {session.courseCode} · {date(session.date)}
          </p>
        </div>
        {session.status === "WAITING" ? (
          <button className="btn primary" disabled={busy} onClick={() => run(async () => setView(await liveApi.start(id)))}>
            <Play size={15} /> Bắt đầu phiên
          </button>
        ) : (
          <button className="btn danger" disabled={busy} onClick={() => run(async () => setView(await liveApi.end(id)), "Phiên đã kết thúc")}>
            <Square size={15} /> Kết thúc phiên
          </button>
        )}
      </div>

      {state.phase === "WAITING" && (
        <div className="grid-2" style={{ gridTemplateColumns: "1.3fr 1fr" }}>
          <div className="card row" style={{ alignItems: "center", gap: 24 }}>
            <div className="grow">
              <div className="muted">Mã tham gia</div>
              <div className="big-code">{spaced(session.code)}</div>
              <p className="small muted">Sinh viên mở mục "Lớp học trực tiếp" và nhập mã này để vào phiên.</p>
              <button
                className="btn sm mt-s"
                onClick={() => copyText(session.code).then(() => toast("Đã sao chép mã"))}
              >
                <Copy size={14} /> Sao chép mã
              </button>
            </div>
            {qr && (
              <div style={{ textAlign: "center" }}>
                <img src={qr} alt="Mã QR tham gia phiên" width={150} height={150} />
                <div className="small muted">Quét để vào phiên</div>
              </div>
            )}
          </div>
          <div className="card">
            <div className="row between mb">
              <div>
                <span className="title-red">{view.participants.length}</span>
                <span className="muted"> / {session.enrolled} sinh viên đã vào</span>
              </div>
              <span className="badge dot green">Cập nhật trực tiếp</span>
            </div>
            <div className="name-chips">
              {view.participants.map((n) => (
                <span key={n}>{n}</span>
              ))}
            </div>
          </div>
        </div>
      )}

      {state.phase === "COUNTDOWN" && (
        <div className="card" style={{ textAlign: "center" }}>
          <p className="muted">Phiên bắt đầu sau</p>
          <div className="countdown">{Math.max(1, Math.ceil(remaining / 1000))}</div>
        </div>
      )}

      {(state.phase === "QUESTION" || state.phase === "REVEAL" || state.phase === "FINISHED") && q && (
        <>
          <div className="live-progress" aria-label={`Câu ${state.index + 1} trên ${state.total}`}>
            <span>
              Câu {state.index + 1} / {state.total}
            </span>
            {Array.from({ length: state.total }, (_, i) => (
              <i key={i} className={i <= state.index ? "done" : ""} />
            ))}
          </div>
          <div className="live-grid">
            <div className="card live-q">
              <div className="row between">
                <span className="tag red">
                  Câu {state.index + 1} · {TYPE_LABEL[q.type]}
                </span>
                {state.phase === "QUESTION" ? (
                  <span className={`live-timer ${remaining < 5000 ? "urgent" : ""}`}>
                    <Clock size={20} /> <b>{clock(remaining)}</b> còn lại
                  </span>
                ) : (
                  <span className="tag gray">{state.phase === "FINISHED" ? "Đã hết câu hỏi" : "Hết giờ"}</span>
                )}
              </div>
              <h2 className="live-q-title">{q.content}</h2>
              <div className="live-time-bar">
                <span style={{ width: `${state.phase === "QUESTION" ? Math.min(100, (remaining * 100) / (q.seconds * 1000)) : 0}%` }} />
              </div>
              {(q.type === "FILL" ? [`Đúng (${q.correct.join(" / ")})`, "Sai"] : (q.options ?? []).map((o) => o)).map((label, i) => {
                const reveal = state.phase !== "QUESTION";
                const right = q.type === "FILL" ? i === 0 : q.correct.includes(String(i));
                const count = stats?.optionCounts[i] ?? 0;
                return (
                  <div key={i} className="live-opt">
                    <div className="live-opt-head">
                      <span>
                        {label}
                        {reveal && right && (
                          <span className="tag green">
                            <Check size={12} /> Đáp án đúng
                          </span>
                        )}
                      </span>
                      <span className="small-13 muted">
                        {count} sinh viên · {pct(count, stats?.answered)}%
                      </span>
                    </div>
                    <div className={`live-opt-bar ${reveal && right ? "correct" : ""}`}>
                      <span style={{ width: `${pct(count, stats?.answered)}%` }} />
                    </div>
                  </div>
                );
              })}
              {state.phase === "QUESTION" ? (
                <p className="live-note">
                  <Info size={14} /> Hệ thống tự chấm theo đáp án đúng bạn đã nhập. Hết giờ sẽ hiện đáp án đúng.
                </p>
              ) : (
                <>
                  {stats && <p className="live-note strong">Tỉ lệ trả lời đúng {pct(stats.correctCount, stats.participants)}%</p>}
                  {q.explanation && <div className="notice">Giải thích: {q.explanation}</div>}
                </>
              )}
            </div>
            <div className="live-side">
              <div className="card live-answered">
                <div className="row between">
                  <span className="muted">Đã trả lời</span>
                  <span>
                    <b>{stats?.answered ?? 0}</b> / {stats?.participants ?? view.participants.length} sinh viên
                  </span>
                </div>
                <div className="live-answered-bar">
                  <span style={{ width: `${pct(stats?.answered, stats?.participants ?? view.participants.length)}%` }} />
                </div>
              </div>
              <div className="card live-rank">
                <div className="row between">
                  <h3>Bảng xếp hạng</h3>
                  {state.index > 0 && <span className="small-13 muted">Sau câu {state.index}</span>}
                </div>
                {view.leaderboard.length === 0 ? (
                  <p className="small-13 muted">Chưa có điểm.</p>
                ) : (
                  <ol className="rank-list">
                    {view.leaderboard.slice(0, 5).map((r) => (
                      <li key={r.studentId}>
                        <span className={`pos ${r.rank === 1 ? "first" : ""}`}>{r.rank}</span>
                        <span className="avatar-xs">{initials(r.name)}</span>
                        <span className="grow">{r.name}</span>
                        <span className="score">{r.score.toLocaleString("vi-VN")}</span>
                      </li>
                    ))}
                  </ol>
                )}
              </div>
            </div>
          </div>
        </>
      )}

      {state.phase === "WAITING" && (
        <>
          <div className="section-title">
            <h2>Câu hỏi của phiên</h2>
            <span className="badge">
              {view.questions.length} câu · {duration(view.totalSeconds)}
            </span>
          </div>
          <div className="card flat">
            {view.questions.map((item) => (
              <div key={item.id} className="list-item">
                <span className="strong">{item.number}</span>
                <div className="grow">
                  <div>{item.content}</div>
                  <div className="small muted">
                    {TYPE_LABEL[item.type]} · Đáp án:{" "}
                    {item.type === "FILL" ? item.correct.join(", ") : item.correct.map((c) => item.options?.[Number(c)]).join(", ")}
                  </div>
                </div>
                <span className="badge">
                  <Clock size={12} /> {item.seconds} giây
                </span>
              </div>
            ))}
          </div>
        </>
      )}
    </>
  );
}

const pct = (part?: number, total?: number) => (!total ? 0 : Math.round(((part ?? 0) * 100) / total));
const clock = (ms: number) => {
  const s = Math.ceil(ms / 1000);
  return `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
};

/** Kết quả phiên: tổng quan và từng câu, xuất kết quả (mục 3.7 bước 10 – 11, Hình 41). */
export function KetQuaPhien() {
  const { id = "" } = useParams();
  const { data, error } = useLoad(() => liveApi.results(id), [id]);
  const [tab, setTab] = useState<"overview" | "questions">("overview");
  if (!data) return <Loading error={error} />;
  const exportExcel = () =>
    download(
      `ket-qua-phien-${data.session.code}.xlsx`,
      "Kết quả",
      ["Hạng", "Mã sinh viên", "Họ và tên", "Số câu đúng", "Tổng điểm"],
      data.ranking.map((r) => [r.rank, r.studentId, r.name, r.correct, r.score]),
    );
  return (
    <>
      <div className="crumbs">
        <Link to="/giang-vien/lop-truc-tiep">Hỏi trên lớp</Link> <ChevronRight size={13} /> Kết quả phiên {spaced(data.session.code)}
      </div>
      <div className="page-head">
        <div>
          <div className="row">
            <h1>Phiên {spaced(data.session.code)}</h1>
            <span className="tag gray">Đã kết thúc</span>
          </div>
          <p>
            {data.session.lessonTitle} · {data.session.courseCode} · {date(data.session.date)}
          </p>
        </div>
        <button className="btn" onClick={exportExcel}>
          <Download size={15} /> Xuất kết quả
        </button>
      </div>
      <div className="seg inline mb">
        <button className={tab === "overview" ? "on" : ""} onClick={() => setTab("overview")}>
          Tổng quan
        </button>
        <button className={tab === "questions" ? "on" : ""} onClick={() => setTab("questions")}>
          Câu hỏi ({data.questionCount})
        </button>
      </div>
      {tab === "overview" ? (
        <>
          <div className="card result-strip">
            <div>
              <span>Sinh viên tham gia</span>
              <b>
                {data.participants} / {data.enrolled}
              </b>
              <small>{pct(data.participants, data.enrolled)}% sĩ số</small>
            </div>
            <div>
              <span>Tỉ lệ trả lời đúng</span>
              <b>{data.correctRate}%</b>
              <small>trung bình cả phiên</small>
            </div>
            <div>
              <span>Thời lượng phiên</span>
              <b>{duration(data.durationSeconds)}</b>
              <small>bắt đầu lúc {time(data.session.date)}</small>
            </div>
            <div>
              <span>Số câu hỏi</span>
              <b>{data.questionCount}</b>
              <small>{data.questions.length} câu đã hỏi</small>
            </div>
          </div>
          <div className="result-cols">
            <div className="card result-card">
              <div className="row between">
                <h3>Top 5 sinh viên</h3>
                <span className="small-13 muted">Xếp theo điểm</span>
              </div>
              {data.ranking.length === 0 ? (
                <Empty title="Chưa có sinh viên nào trả lời" />
              ) : (
                <table className="table">
                  <thead>
                    <tr>
                      <th style={{ width: 64 }}>Hạng</th>
                      <th>Sinh viên</th>
                      <th>Câu đúng</th>
                      <th style={{ textAlign: "right" }}>Điểm</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.ranking.slice(0, 5).map((r) => (
                      <tr key={r.studentId}>
                        <td>
                          <span className={`rank-pos ${r.rank === 1 ? "first" : ""}`}>{r.rank}</span>
                        </td>
                        <td>
                          <span className="row" style={{ gap: 10 }}>
                            <span className="avatar-xs">{initials(r.name)}</span>
                            {r.name}
                          </span>
                        </td>
                        <td>
                          {r.correct}/{data.questionCount}
                        </td>
                        <td className="result-score">{r.score.toLocaleString("vi-VN")}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
            <MostWrong data={data} onDetail={() => setTab("questions")} />
          </div>
        </>
      ) : (
        <div className="stack">
          {data.questions.map((q) => (
            <div className="card live-q" key={q.number}>
              <div className="row between">
                <span className="tag red">
                  Câu {q.number} · {TYPE_LABEL[q.type]}
                </span>
                <div className="row">
                  {q.mostWrong && <span className="tag red">Sai nhiều nhất</span>}
                  <span className="tag green">Đúng {q.correctRate}%</span>
                  <span className="tag gray">TB {num(q.averageSeconds, 1)} giây</span>
                </div>
              </div>
              <h3 className="live-q-title">{q.content}</h3>
              <ResultOptions q={q} participants={data.participants} />
            </div>
          ))}
        </div>
      )}
    </>
  );
}

type ResultQuestion = LiveResultView["questions"][number];

function ResultOptions({ q, participants }: { q: ResultQuestion; participants: number }) {
  const labels = q.type === "FILL" ? [`Đúng (${q.correct.join(" / ")})`, "Sai"] : (q.options ?? []).map((o, i) => `${letters[i]}. ${o}`);
  return (
    <>
      {labels.map((label, i) => {
        const right = q.type === "FILL" ? i === 0 : q.correct.includes(String(i));
        const count = q.distribution[i] ?? 0;
        return (
          <div key={i} className="live-opt">
            <div className="live-opt-head">
              <span>
                {label}
                {right && (
                  <span className="tag green">
                    <Check size={12} /> Đáp án đúng
                  </span>
                )}
              </span>
              <span className="small-13 muted">
                {count} sinh viên · {pct(count, participants)}%
              </span>
            </div>
            <div className={`live-opt-bar ${right ? "correct" : "plain"}`}>
              <span style={{ width: `${pct(count, participants)}%` }} />
            </div>
          </div>
        );
      })}
    </>
  );
}

/** "Câu bị trả lời sai nhiều nhất" (Figma 03 · 11 Kết quả phiên · Tổng quan). */
function MostWrong({ data, onDetail }: { data: LiveResultView; onDetail: () => void }) {
  const q = data.questions.find((x) => x.mostWrong) ?? [...data.questions].sort((a, b) => a.correctRate - b.correctRate)[0];
  return (
    <div className="card result-card">
      <h3>Câu bị trả lời sai nhiều nhất</h3>
      {!q ? (
        <Empty title="Chưa có câu hỏi" />
      ) : (
        <>
          <div className="row" style={{ gap: 8 }}>
            <span className="tag gray">
              Câu {q.number} · {TYPE_LABEL[q.type]}
            </span>
            <span className="tag red">Đúng {q.correctRate}%</span>
          </div>
          <p className="strong" style={{ margin: 0 }}>
            {q.content}
          </p>
          <ResultOptions q={q} participants={data.participants} />
          <div>
            <button className="btn sm" onClick={onDetail}>
              Xem chi tiết câu hỏi
            </button>
          </div>
        </>
      )}
    </div>
  );
}
