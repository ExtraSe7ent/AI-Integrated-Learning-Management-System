import { useEffect, useState } from "react";
import { Info, List, MessageSquarePlus, Pencil, PenLine, Plus, Sparkles, Trash2, Type, X } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import type { PhaseSettings, QuestionRequest, QuestionType, QuestionView } from "../api/types";
import { Confirm, Empty, Field, Loading, Modal, useAction, useLoad } from "../shared/UI";
import { TYPE_LABEL } from "../shared/Quiz";
import { fromLocalInput, letters, num, toLocalInput } from "../shared/format";

type Phase = "PRE" | "POST";

const blankCount = (text: string) => (text.match(/_{3,}/g) ?? []).length;

function answerSummary(q: QuestionView) {
  if (q.type === "MCQ") return q.correctIndex !== undefined ? `Đáp án đúng: ${q.options?.[q.correctIndex] ?? ""}` : "";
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
            <div className="menu-wrap">
              <button className="btn" aria-haspopup="menu" aria-expanded={picking} onClick={() => setPicking((v) => !v)}>
                <Plus size={18} /> Thêm câu hỏi
              </button>
              {picking && (
                <>
                  <div className="menu-backdrop" onClick={() => setPicking(false)} />
                  <div className="menu-pop" role="menu">
                    {(
                      [
                        ["MCQ", "Trắc nghiệm", "Chọn một đáp án đúng", <List key="i" size={16} />],
                        ["FILL", "Điền từ", "Điền vào chỗ trống", <Type key="i" size={16} />],
                        ["ESSAY", "Tự luận", "Viết câu trả lời. AI chấm nháp", <PenLine key="i" size={16} />],
                      ] as const
                    ).map(([type, title, hint, icon]) => (
                      <button
                        key={type}
                        role="menuitem"
                        onClick={() => {
                          setNewType(type);
                          setEditing("new");
                          setPicking(false);
                        }}
                      >
                        <span className="menu-icon">{icon}</span>
                        <span>
                          <strong>{title}</strong>
                          <small>{hint}</small>
                        </span>
                      </button>
                    ))}
                  </div>
                </>
              )}
            </div>
          </div>
        )}
      </div>

      {editing === "new" && newType && (
        <QuestionForm
          phase={phase}
          type={newType}
          number={list.length + 1}
          busy={busy}
          onType={setNewType}
          onCancel={() => setEditing(undefined)}
          onSave={(b) => save(b)}
        />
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
          <QuestionForm
            key={q.id}
            phase={phase}
            type={q.type}
            number={q.number}
            initial={q}
            busy={busy}
            onDelete={() => setRemoving(q)}
            onCancel={() => setEditing(undefined)}
            onSave={(b) => save(b, q)}
          />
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
    q.aiSuggested ? <span className="tag red">AI gợi ý</span>
    : q.pendingAction === "CREATE" ? <span className="tag green">Mới</span>
    : q.pendingAction === "UPDATE" ? <span className="tag amber">Đã sửa</span>
    : q.pendingAction === "DELETE" ? <span className="tag red">Sẽ xóa</span>
    : null;
  return (
    <div className={`q-row ${q.aiSuggested ? "ai" : ""}`} style={q.pendingAction === "DELETE" ? { opacity: 0.6 } : undefined}>
      <span className="q-num" title={label}>
        {q.aiSuggested ? <Sparkles size={13} /> : q.number}
      </span>
      <div className="grow">
        <div className="q-content">
          {q.content} {badge}
        </div>
        <div className="small-13 muted">
          {TYPE_LABEL[q.type]} · {num(q.points)} điểm · {answerSummary(q)}
        </div>
      </div>
      <div className="row">{actions}</div>
    </div>
  );
}

/** Form soạn câu hỏi: trắc nghiệm có đúng một đáp án; điền từ tối đa 5 chỗ trống; tự luận cần đáp án mẫu. */
function QuestionForm({
  phase,
  type,
  number,
  initial,
  busy,
  onType,
  onDelete,
  onSave,
  onCancel,
}: {
  phase: Phase;
  type: QuestionType;
  number?: number;
  initial?: QuestionView;
  busy: boolean;
  onType?: (type: QuestionType) => void;
  onDelete?: () => void;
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
    <div className="q-editor">
      <div className="q-editor-head">
        <strong>{number ? `Câu ${number}` : initial?.aiSuggested ? "Gợi ý của AI" : "Câu hỏi mới"}</strong>
        <div className="seg inline q-type" role="radiogroup" aria-label="Loại câu hỏi">
          {(
            [
              ["MCQ", <List key="i" size={14} />],
              ["FILL", <Type key="i" size={14} />],
              ["ESSAY", <PenLine key="i" size={14} />],
            ] as const
          ).map(([t, icon]) => (
            <button
              key={t}
              role="radio"
              aria-checked={t === type}
              className={t === type ? "on" : ""}
              disabled={!onType && t !== type}
              onClick={() => onType?.(t)}
            >
              {icon} {TYPE_LABEL[t]}
            </button>
          ))}
        </div>
        {dirty && <span className="tag amber">Chưa lưu</span>}
        <span className="grow" />
        {(onDelete || !initial) && (
          <button className="link red" onClick={onDelete ?? onCancel}>
            <Trash2 size={14} /> Xóa câu
          </button>
        )}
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
            <span className="field-label">Các lựa chọn</span>
            <div className="q-hint">
              <Info size={14} />
              <div>
                <strong>Cách chọn đáp án đúng</strong>
                <span>Bấm vào vòng tròn bên trái lựa chọn đúng. Mỗi câu chỉ có một đáp án đúng.</span>
              </div>
            </div>
            {options.map((o, i) => (
              <div key={i} className={`q-option ${correct === i ? "right" : ""}`}>
                <input type="radio" name="correct" checked={correct === i} onChange={() => touch(setCorrect)(i)} aria-label={`Đáp án đúng ${letters[i]}`} />
                <input
                  className="input"
                  placeholder={`Lựa chọn ${letters[i]}`}
                  value={o}
                  onChange={(e) => {
                    const next = [...options];
                    next[i] = e.target.value;
                    touch(setOptions)(next);
                  }}
                />
                {correct === i && <span className="tag green">Đáp án đúng</span>}
                {options.length > 2 && (
                  <button
                    className="row-action"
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
              <button className="link small red" style={{ alignSelf: "flex-start" }} onClick={() => touch(setOptions)([...options, ""])}>
                <Plus size={14} /> Thêm lựa chọn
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
        <Field label="Giải thích (không bắt buộc)">
          <input className="input" value={explanation} onChange={(e) => touch(setExplanation)(e.target.value)} />
        </Field>
      </div>
      <div className="q-editor-foot">
        <label className="q-points">
          Điểm
          <input className="input" value={points} onChange={(e) => touch(setPoints)(e.target.value)} inputMode="decimal" aria-label="Điểm" />
        </label>
        <span className="grow" />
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
