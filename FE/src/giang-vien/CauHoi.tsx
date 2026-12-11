import { useEffect, useState } from "react";
import { CircleDot, MessageSquarePlus, Pencil, PenLine, Plus, Sparkles, TextCursorInput, Trash2, X } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import type { PhaseSettings, QuestionRequest, QuestionType, QuestionView } from "../api/types";
import { Confirm, Empty, Field, Loading, Modal, useAction, useLoad } from "../shared/UI";
import { TYPE_LABEL } from "../shared/Quiz";
import { fromLocalInput, letters, num, toLocalInput } from "../shared/format";

type Phase = "PRE" | "POST";

const blankCount = (text: string) => (text.match(/_{3,}/g) ?? []).length;

function answerSummary(q: QuestionView) {
  if (q.type === "MCQ") return q.correctIndex !== undefined ? `Đáp án: ${letters[q.correctIndex]}. ${q.options?.[q.correctIndex] ?? ""}` : "";
  if (q.type === "FILL") return `Đáp án: ${(q.blanks ?? []).map((b) => b.join(" / ")).join(" | ")}`;
  return `Đáp án mẫu: ${q.sampleAnswer ?? ""}`;
}

/**
 * Tab "Câu hỏi" (mục 3.5, Hình 33 – 35). editable=false gives the course leader's read-only view with a
 * "Góp ý" button on each question (mục 4.3).
 */
export function CauHoi({
  lessonId,
  slideName,
  editable,
  onChanged,
  onFeedback,
}: {
  lessonId: string;
  slideName?: string;
  editable: boolean;
  onChanged?: () => void;
  onFeedback?: (q: QuestionView) => void;
}) {
  const { data, error, reload } = useLoad(() => lessonApi.questions(lessonId), [lessonId]);
  const [phase, setPhase] = useState<Phase>("PRE");
  const [editing, setEditing] = useState<QuestionView | "new" | undefined>();
  const [newType, setNewType] = useState<QuestionType>();
  const [picking, setPicking] = useState(false);
  const [removing, setRemoving] = useState<QuestionView>();
  const [ai, setAi] = useState(false);
  const [suggestions, setSuggestions] = useState<QuestionView[]>([]);
  const { run, busy } = useAction();

  useEffect(() => setSuggestions([]), [lessonId]);
  useEffect(() => setEditing(undefined), [lessonId, phase]);
  if (!data) return <Loading error={error} />;
  const list = phase === "PRE" ? data.pre : data.post;
  const settings = phase === "PRE" ? data.preSettings : data.postSettings;
  const shownSuggestions = suggestions.filter((s) => s.phase === phase);
  const changed = () => {
    reload();
    onChanged?.();
  };

  const save = async (body: QuestionRequest, existing?: QuestionView) => {
    const ok = await run(
      () => (existing?.id ? lessonApi.updateQuestion(existing.id, body) : lessonApi.createQuestion(lessonId, body)),
      "Đã lưu câu hỏi",
    );
    if (ok) {
      setEditing(undefined);
      setNewType(undefined);
      if (existing?.aiSuggested) setSuggestions((s) => s.filter((x) => x !== existing));
      changed();
    }
  };

  return (
    <div>
      <div className="seg mb" role="tablist">
        <button role="tab" aria-selected={phase === "PRE"} className={phase === "PRE" ? "on" : ""} onClick={() => setPhase("PRE")}>
          Trước giờ học ({data.pre.length})
        </button>
        <button role="tab" aria-selected={phase === "POST"} className={phase === "POST" ? "on" : ""} onClick={() => setPhase("POST")}>
          Sau giờ học ({data.post.length})
        </button>
      </div>

      <ScheduleBar key={`${lessonId}-${phase}`} lessonId={lessonId} settings={settings} editable={editable} onSaved={changed} />

      <div className="row between wrap questions-head">
        <h2>Câu hỏi</h2>
        {editable && (
          <div className="row">
            <button className="btn" onClick={() => setAi(true)}>
              <Sparkles size={18} /> Tạo bằng AI
            </button>
            <button className="btn" onClick={() => setPicking(true)}>
              <Plus size={18} /> Thêm câu hỏi
            </button>
          </div>
        )}
      </div>

      {editing === "new" && newType && (
        <QuestionForm phase={phase} type={newType} busy={busy} onCancel={() => setEditing(undefined)} onSave={(b) => save(b)} />
      )}

      {shownSuggestions.map((s, i) =>
        editing === s ? (
          <QuestionForm key={`ai-${i}`} phase={phase} type={s.type} initial={s} busy={busy} onCancel={() => setEditing(undefined)} onSave={(b) => save(b, s)} />
        ) : (
          <QuestionCard
            key={`ai-${i}`}
            q={s}
            label={`Gợi ý ${i + 1}`}
            actions={
              <>
                <button className="btn sm" onClick={() => setEditing(s)}>
                  <Pencil size={13} /> Sửa
                </button>
                <button className="btn sm primary" disabled={busy} onClick={() => save(toRequest(s), s)}>
                  Lưu câu hỏi
                </button>
                <button className="btn ghost sm" onClick={() => setSuggestions((list) => list.filter((x) => x !== s))} aria-label="Bỏ gợi ý">
                  <X size={14} />
                </button>
              </>
            }
          />
        ),
      )}

      {list.length === 0 && shownSuggestions.length === 0 && editing !== "new" && (
        <div className="card">
          <Empty title={`Chưa có câu hỏi ${phase === "PRE" ? "trước giờ học" : "sau giờ học"}`}>
            {editable ? "Bấm \"Thêm câu hỏi\" hoặc \"Tạo bằng AI\" để soạn." : null}
          </Empty>
        </div>
      )}
      {list.map((q) =>
        editing !== "new" && editing?.id === q.id ? (
          <QuestionForm key={q.id} phase={phase} type={q.type} initial={q} busy={busy} onCancel={() => setEditing(undefined)} onSave={(b) => save(b, q)} />
        ) : (
          <QuestionCard
            key={q.id}
            q={q}
            label={`Câu ${q.number}`}
            actions={
              editable ? (
                q.pendingAction === "DELETE" ? (
                  <span className="small muted">Sẽ xóa khi cập nhật</span>
                ) : (
                  <>
                    <button className="btn sm" onClick={() => setEditing(q)}>
                      <Pencil size={13} /> Sửa
                    </button>
                    <button className="btn ghost sm" onClick={() => setRemoving(q)} aria-label="Xóa câu hỏi">
                      <Trash2 size={15} />
                    </button>
                  </>
                )
              ) : onFeedback ? (
                <button className="btn sm" onClick={() => onFeedback(q)}>
                  <MessageSquarePlus size={14} /> Góp ý
                </button>
              ) : null
            }
          />
        ),
      )}

      {picking && (
        <Modal title="Chọn loại câu hỏi" onClose={() => setPicking(false)}>
          <div className="stack mt">
            {(
              [
                ["MCQ", "Trắc nghiệm", "Chọn một đáp án đúng", <CircleDot key="i" size={18} />],
                ["FILL", "Điền từ", "Điền vào chỗ trống", <TextCursorInput key="i" size={18} />],
                ["ESSAY", "Tự luận", "Viết câu trả lời", <PenLine key="i" size={18} />],
              ] as const
            ).map(([type, title, hint, icon]) => (
              <button
                key={type}
                className="option"
                onClick={() => {
                  setNewType(type);
                  setEditing("new");
                  setPicking(false);
                }}
              >
                <span className="letter">{icon}</span>
                <span>
                  <span className="strong">{title}</span>
                  <div className="small muted">{hint}</div>
                </span>
              </button>
            ))}
          </div>
        </Modal>
      )}
      {removing && (
        <Confirm
          title="Xóa câu?"
          confirm="Xóa câu"
          danger
          busy={busy}
          onClose={() => setRemoving(undefined)}
          onConfirm={async () => {
            await run(() => lessonApi.deleteQuestion(removing.id!), "Đã xóa câu hỏi");
            setRemoving(undefined);
            changed();
          }}
        >
          Câu {removing.number}: "{removing.content}". Thao tác này không thể hoàn tác.
        </Confirm>
      )}
      {ai && (
        <AiDialog
          lessonId={lessonId}
          phase={phase}
          slideName={slideName}
          onClose={() => setAi(false)}
          onResult={(items, target) => {
            setPhase(target);
            setSuggestions((old) => [...old, ...items.map((x) => ({ ...x, phase: target, aiSuggested: true }))]);
            setAi(false);
          }}
        />
      )}
    </div>
  );
}

function toRequest(q: QuestionView): QuestionRequest {
  return {
    phase: q.phase,
    type: q.type,
    content: q.content,
    options: q.options,
    correctIndex: q.correctIndex,
    blanks: q.blanks,
    sampleAnswer: q.sampleAnswer,
    explanation: q.explanation,
    points: q.points,
  };
}

function QuestionCard({ q, label, actions }: { q: QuestionView; label: string; actions?: React.ReactNode }) {
  const badge =
    q.aiSuggested ? <span className="badge blue">AI gợi ý</span>
    : q.pendingAction === "CREATE" ? <span className="badge green">Mới</span>
    : q.pendingAction === "UPDATE" ? <span className="badge amber">Đã sửa</span>
    : q.pendingAction === "DELETE" ? <span className="badge red">Sẽ xóa</span>
    : null;
  return (
    <div className="card mb" style={q.pendingAction === "DELETE" ? { opacity: 0.6 } : undefined}>
      <div className="row between">
        <div className="row small muted">
          <span className="strong" style={{ color: "var(--ink)" }}>
            {label}
          </span>
          · {TYPE_LABEL[q.type]} · {num(q.points)} điểm {badge}
        </div>
        <div className="row">{actions}</div>
      </div>
      <div className="mt-s">{q.content}</div>
      {q.type === "MCQ" && (
        <div className="small muted mt-s">
          {(q.options ?? []).map((o, i) => (
            <span key={i} style={{ marginRight: 14, color: i === q.correctIndex ? "var(--green)" : undefined, fontWeight: i === q.correctIndex ? 600 : 400 }}>
              {letters[i]}. {o}
            </span>
          ))}
        </div>
      )}
      {q.type !== "MCQ" && <div className="small green mt-s">{answerSummary(q)}</div>}
    </div>
  );
}

/** Form soạn câu hỏi: trắc nghiệm có đúng một đáp án; điền từ tối đa 5 chỗ trống; tự luận cần đáp án mẫu. */
function QuestionForm({
  phase,
  type,
  initial,
  busy,
  onSave,
  onCancel,
}: {
  phase: Phase;
  type: QuestionType;
  initial?: QuestionView;
  busy: boolean;
  onSave: (body: QuestionRequest) => void;
  onCancel: () => void;
}) {
  const [content, setContent] = useState(initial?.content ?? "");
  const [options, setOptions] = useState<string[]>(initial?.options?.length ? initial.options : ["", "", "", ""]);
  const [correct, setCorrect] = useState<number | undefined>(initial?.correctIndex);
  const [blanks, setBlanks] = useState<string[]>((initial?.blanks ?? []).map((b) => b[0] ?? ""));
  const [extra, setExtra] = useState<string[]>((initial?.blanks ?? []).map((b) => b.slice(1).join(", ")));
  const [sample, setSample] = useState(initial?.sampleAnswer ?? "");
  const [explanation, setExplanation] = useState(initial?.explanation ?? "");
  const [points, setPoints] = useState(String(initial?.points ?? (type === "ESSAY" ? 4 : phase === "PRE" ? 1 : 3)));
  const [dirty, setDirty] = useState(false);
  const count = blankCount(content);
  const touch = <T,>(setter: (v: T) => void) => (v: T) => {
    setter(v);
    setDirty(true);
  };

  const body = (): QuestionRequest => ({
    phase,
    type,
    content,
    points: Number(points.replace(",", ".")),
    explanation: explanation || undefined,
    ...(type === "MCQ" ? { options: options.filter((o) => o.trim()), correctIndex: correct } : {}),
    ...(type === "FILL"
      ? {
          blanks: Array.from({ length: count }, (_, i) =>
            [blanks[i] ?? "", ...(extra[i] ?? "").split(",")].map((s) => s.trim()).filter(Boolean),
          ),
        }
      : {}),
    ...(type === "ESSAY" ? { sampleAnswer: sample } : {}),
  });

  const valid =
    content.trim() &&
    Number(points.replace(",", ".")) > 0 &&
    (type !== "MCQ" || (correct !== undefined && options.filter((o) => o.trim()).length >= 2 && options[correct]?.trim())) &&
    (type !== "FILL" || (count >= 1 && count <= 5 && Array.from({ length: count }, (_, i) => blanks[i]?.trim()).every(Boolean))) &&
    (type !== "ESSAY" || sample.trim());

  return (
    <div className="card mb" style={{ borderColor: "var(--red-line)" }}>
      <div className="row between mb">
        <span className="strong">
          {initial?.id ? "Sửa câu hỏi" : "Câu hỏi mới"} · {TYPE_LABEL[type]}
        </span>
        {dirty && <span className="badge amber">chưa lưu</span>}
      </div>
      <div className="stack">
        <Field
          label="Nội dung câu hỏi"
          hint={type === "FILL" ? "Gõ ___ (3 dấu gạch dưới) vào chỗ muốn sinh viên điền, tối đa 5 chỗ trống." : undefined}
          error={type === "FILL" && count > 5 ? "Một câu điền từ có tối đa 5 chỗ trống." : undefined}
        >
          <textarea className="textarea" value={content} onChange={(e) => touch(setContent)(e.target.value)} />
        </Field>
        {type === "MCQ" && (
          <div className="stack">
            <span className="small strong">Các lựa chọn · bấm vòng tròn bên trái lựa chọn đúng</span>
            {options.map((o, i) => (
              <div key={i} className="row">
                <input type="radio" name="correct" checked={correct === i} onChange={() => touch(setCorrect)(i)} aria-label={`Đáp án đúng ${letters[i]}`} style={{ accentColor: "var(--red)" }} />
                <span className="strong">{letters[i]}</span>
                <input
                  className="input"
                  value={o}
                  onChange={(e) => {
                    const next = [...options];
                    next[i] = e.target.value;
                    touch(setOptions)(next);
                  }}
                />
                {options.length > 2 && (
                  <button
                    className="btn ghost sm"
                    aria-label="Xóa lựa chọn"
                    onClick={() => {
                      touch(setOptions)(options.filter((_, k) => k !== i));
                      if (correct === i) setCorrect(undefined);
                      else if (correct !== undefined && correct > i) setCorrect(correct - 1);
                    }}
                  >
                    <X size={14} />
                  </button>
                )}
              </div>
            ))}
            {options.length < 6 && (
              <button className="link small" style={{ alignSelf: "flex-start" }} onClick={() => touch(setOptions)([...options, ""])}>
                + Thêm lựa chọn
              </button>
            )}
          </div>
        )}
        {type === "FILL" &&
          Array.from({ length: Math.min(count, 5) }, (_, i) => (
            <div key={i} className="grid-2">
              <Field label={`Chỗ trống ${i + 1} · Đáp án`}>
                <input
                  className="input"
                  value={blanks[i] ?? ""}
                  onChange={(e) => {
                    const next = [...blanks];
                    next[i] = e.target.value;
                    touch(setBlanks)(next);
                  }}
                />
              </Field>
              <Field label="Đáp án chấp nhận thêm" hint="Ngăn cách bằng dấu phẩy. Không phân biệt chữ hoa, chữ thường.">
                <input
                  className="input"
                  value={extra[i] ?? ""}
                  onChange={(e) => {
                    const next = [...extra];
                    next[i] = e.target.value;
                    touch(setExtra)(next);
                  }}
                />
              </Field>
            </div>
          ))}
        {type === "ESSAY" && (
          <Field label="Đáp án mẫu" hint="AI chấm theo đáp án mẫu và là điểm chính thức. Sinh viên thắc mắc sẽ gửi phúc khảo để bạn chấm lại.">
            <textarea className="textarea" value={sample} onChange={(e) => touch(setSample)(e.target.value)} />
          </Field>
        )}
        <div className="grid-2">
          <Field label="Giải thích (không bắt buộc)">
            <input className="input" value={explanation} onChange={(e) => touch(setExplanation)(e.target.value)} />
          </Field>
          <Field label="Điểm">
            <input className="input" value={points} onChange={(e) => touch(setPoints)(e.target.value)} inputMode="decimal" />
          </Field>
        </div>
      </div>
      <div className="row mt" style={{ justifyContent: "flex-end" }}>
        <button className="btn" onClick={onCancel}>
          Hủy
        </button>
        <button className="btn primary" disabled={busy || !valid} onClick={() => onSave(body())}>
          Lưu câu hỏi
        </button>
      </div>
    </div>
  );
}

/** "Mở lúc", "Đóng lúc" (và thời lượng, tên bài tập sau giờ học). Giờ đóng phải sau giờ mở. */
function ScheduleBar({ lessonId, settings, editable, onSaved }: { lessonId: string; settings: PhaseSettings; editable: boolean; onSaved: () => void }) {
  const [openAt, setOpenAt] = useState(toLocalInput(settings.openAt));
  const [closeAt, setCloseAt] = useState(toLocalInput(settings.closeAt));
  const [title, setTitle] = useState(settings.title ?? "");
  const [duration, setDuration] = useState(String(settings.durationMinutes ?? 30));
  const { run, busy } = useAction();
  const invalid = openAt && closeAt && new Date(closeAt) <= new Date(openAt);
  const post = settings.phase === "POST";
  return (
    <div className="card mb">
      <div className="row wrap" style={{ alignItems: "flex-end" }}>
        {post && (
          <Field label="Tên bài tập">
            <input className="input" disabled={!editable} value={title} placeholder="Bài tập sau lớp" onChange={(e) => setTitle(e.target.value)} />
          </Field>
        )}
        <Field label="Mở lúc">
          <input className="input" type="datetime-local" disabled={!editable} value={openAt} onChange={(e) => setOpenAt(e.target.value)} />
        </Field>
        <Field label="Đóng lúc" error={invalid ? "Giờ đóng phải sau giờ mở." : undefined}>
          <input className={`input ${invalid ? "invalid" : ""}`} type="datetime-local" disabled={!editable} value={closeAt} onChange={(e) => setCloseAt(e.target.value)} />
        </Field>
        {post && (
          <Field label="Thời lượng (phút)">
            <input className="input" style={{ width: 110 }} disabled={!editable} value={duration} onChange={(e) => setDuration(e.target.value)} inputMode="numeric" />
          </Field>
        )}
        {editable && (
          <button
            className="btn"
            disabled={busy || !!invalid}
            onClick={() =>
              run(async () => {
                await lessonApi.schedule(lessonId, {
                  phase: settings.phase,
                  openAt: fromLocalInput(openAt),
                  closeAt: fromLocalInput(closeAt),
                  title: post ? title : undefined,
                  durationMinutes: post ? Number(duration) : undefined,
                });
                onSaved();
              }, "Đã lưu thời gian mở, đóng")
            }
          >
            Lưu thời gian
          </button>
        )}
      </div>
    </div>
  );
}

/** Hộp "Tạo bằng AI": nhóm soạn cho, slide làm nguồn, loại câu hỏi, số câu (Hình 35). */
function AiDialog({
  lessonId,
  phase,
  slideName,
  onClose,
  onResult,
}: {
  lessonId: string;
  phase: Phase;
  slideName?: string;
  onClose: () => void;
  onResult: (items: QuestionView[], phase: Phase) => void;
}) {
  const [target, setTarget] = useState<Phase>(phase);
  const [type, setType] = useState<QuestionType>("MCQ");
  const [count, setCount] = useState(3);
  const { run, busy } = useAction();
  return (
    <Modal title="Tạo câu hỏi bằng AI" onClose={onClose}>
      <div className="stack mt">
        <Field label="Soạn cho nhóm">
          <select className="select" value={target} onChange={(e) => setTarget(e.target.value as Phase)}>
            <option value="PRE">Trước giờ học</option>
            <option value="POST">Sau giờ học</option>
          </select>
        </Field>
        <Field label="Slide làm nguồn">
          <input className="input" disabled value={slideName ?? "Bài này chưa có slide"} />
        </Field>
        <Field label="Loại câu hỏi">
          <select className="select" value={type} onChange={(e) => setType(e.target.value as QuestionType)}>
            <option value="MCQ">Trắc nghiệm</option>
            <option value="FILL">Điền từ</option>
            <option value="ESSAY">Tự luận</option>
          </select>
        </Field>
        <Field label="Số câu">
          <input className="input" type="number" min={1} max={10} value={count} onChange={(e) => setCount(Number(e.target.value))} />
        </Field>
        <p className="small muted">Câu AI gợi ý chưa được thêm vào bài; câu nào bạn bấm "Lưu câu hỏi" mới được thêm.</p>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || count < 1 || count > 10}
          onClick={async () => {
            const items = await run(() => lessonApi.suggest(lessonId, target, type, count));
            if (items) onResult(items, target);
          }}
        >
          <Sparkles size={15} /> {busy ? "Đang tạo…" : "Tạo gợi ý"}
        </button>
      </div>
    </Modal>
  );
}
