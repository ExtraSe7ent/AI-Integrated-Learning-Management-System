import { useEffect, useRef, useState } from "react";
import { Check, ChevronDown, ChevronUp, Loader2, Pencil, Plus, RotateCcw, Sparkles, Trash2 } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import type { VideoDescription } from "../api/types";
import { useAction } from "./UI";

type Part = { startSeconds: number; title: string; content: string; example: string };
/** Figma 03 · Tải video: chọn cách soạn → soạn tay / AI đang soạn → AI soạn xong chờ duyệt → đã duyệt. */
type Mode = "view" | "choose" | "manual" | "generating" | "ai";

const fmt = (s: number) => `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
const parse = (v: string) => {
  const m = v.trim().match(/^(\d{1,3}):([0-5]?\d)$/);
  return m ? Number(m[1]) * 60 + Number(m[2]) : undefined;
};

function toParts(d: VideoDescription): Part[] {
  return d.chapters
    .map((c) => ({ startSeconds: c.startSeconds, title: c.title ?? "", content: c.content ?? "", example: c.example ?? "" }))
    .sort((a, b) => a.startSeconds - b.startSeconds);
}

/** Chia đều video thành vài phần (khoảng 2 phút một phần, tối đa 6) khi chưa có phần nào. */
function defaultParts(duration?: number): Part[] {
  const total = duration && duration > 0 ? duration : 0;
  const n = total ? Math.max(1, Math.min(6, Math.ceil(total / 120))) : 1;
  return Array.from({ length: n }, (_, i) => ({ startSeconds: Math.floor((i * total) / n), title: "", content: "", example: "" }));
}

export function VideoDescriptionEditor({ referenceId, onSaved }: { referenceId: string; onSaved?: () => void }) {
  const [saved, setSaved] = useState<VideoDescription>();
  const [summary, setSummary] = useState("");
  const [parts, setParts] = useState<Part[]>([]);
  const [aiParts, setAiParts] = useState<Part[]>([]);
  const [selected, setSelected] = useState(0);
  const [mode, setMode] = useState<Mode>("choose");
  const generation = useRef(0);
  const { run, busy } = useAction();

  const apply = (d: VideoDescription) => {
    setSaved(d);
    setSummary(d.summary ?? "");
    setParts(d.chapters.length ? toParts(d) : defaultParts(d.durationSeconds));
    setSelected(0);
    setMode((d.summary ?? "").trim() || d.chapters.length ? "view" : "choose");
  };

  useEffect(() => {
    setSaved(undefined);
    lessonApi.getVideoDescription(referenceId).then(apply);
  }, [referenceId]);

  const duration = saved?.durationSeconds ?? 0;
  const end = (i: number) => (i + 1 < parts.length ? parts[i + 1].startSeconds : duration);
  const range = (i: number) => (duration ? `${fmt(parts[i].startSeconds)} – ${fmt(end(i))}` : fmt(parts[i].startSeconds));
  const update = (i: number, field: keyof Part, value: string | number) =>
    setParts((prev) => prev.map((p, k) => (k === i ? { ...p, [field]: value } : p)));
  const filled = (p?: Part) => !!p && !!p.content.trim();
  const describedCount = parts.filter(filled).length;
  const ordered = parts.every((p, i) => i === 0 || p.startSeconds > parts[i - 1].startSeconds);
  const complete = summary.trim().length > 0 && parts.length > 0 && ordered && parts.every((p) => filled(p) && p.example.trim());
  const current = parts[selected];
  const edited = (i: number) => {
    const a = aiParts[i];
    const b = parts[i];
    return !!a && !!b && (a.content !== b.content || a.example !== b.example || a.title !== b.title);
  };

  const addPart = () => {
    const last = parts[parts.length - 1];
    const start = last ? Math.min(duration ? duration - 1 : last.startSeconds + 60, last.startSeconds + Math.max(30, Math.floor((end(parts.length - 1) - last.startSeconds) / 2))) : 0;
    setParts((prev) => [...prev, { startSeconds: start, title: "", content: "", example: "" }]);
    setSelected(parts.length);
  };
  const removePart = () => {
    setParts((prev) => prev.filter((_, i) => i !== selected));
    setSelected((s) => Math.max(0, s - 1));
  };

  const generate = async () => {
    const token = ++generation.current;
    setMode("generating");
    try {
      const result = await lessonApi.generateVideoDescription(referenceId);
      if (token !== generation.current) return;
      const list = toParts(result);
      setSummary(result.summary ?? "");
      setParts(list);
      setAiParts(list);
      setSelected(0);
      setMode("ai");
    } catch {
      if (token === generation.current) setMode("manual");
    }
  };

  const cancel = () => {
    generation.current++;
    if (saved) apply(saved);
  };

  const save = async () => {
    const result = await run(
      () =>
        lessonApi.updateVideoDescription(referenceId, {
          summary: summary || undefined,
          chapters: parts.map((p) => ({ startSeconds: p.startSeconds, title: p.title || undefined, content: p.content || undefined, example: p.example || undefined })),
        }),
      mode === "ai" ? "Đã duyệt và lưu mô tả video" : "Đã lưu mô tả video",
    );
    if (result) {
      apply(result);
      onSaved?.();
    }
  };

  if (!saved) return <div className="desc-editor-loading">Đang tải…</div>;

  if (mode === "view") {
    const list = toParts(saved);
    return (
      <div className="desc-editor">
        <div className="desc-editor-head">
          <span className="desc-editor-title">Mô tả video</span>
          <span className="tag green">
            <Check size={12} /> Đã duyệt
          </span>
          <span className="grow" />
          <button className="btn sm" onClick={() => setMode("manual")}>
            <Pencil size={14} /> Sửa
          </button>
        </div>
        <div className="desc-editor-body">
          {saved.summary && (
            <div className="desc-editor-section">
              <div className="desc-editor-label">Tóm tắt chung</div>
              <p className="desc-view-text">{saved.summary}</p>
            </div>
          )}
          <div className="desc-editor-section desc-accordion">
            {list.map((p, i) => {
              const open = i === selected;
              return (
                <div key={i} className={`desc-acc-item ${open ? "open" : ""}`}>
                  <button className="desc-acc-head" onClick={() => setSelected(i)}>
                    <span>
                      Phần {i + 1} · {fmt(p.startSeconds)}
                      {p.title ? ` · ${p.title}` : ""}
                    </span>
                    {open ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                  </button>
                  {open && (
                    <div className="desc-acc-body">
                      {p.content ? (
                        <>
                          <div className="desc-editor-label">Nội dung</div>
                          <p className="desc-view-text">{p.content}</p>
                        </>
                      ) : (
                        <p className="muted small-13">Chưa có mô tả cho phần này.</p>
                      )}
                      {p.example && (
                        <div className="desc-example-box">
                          <div className="desc-editor-label red">Ví dụ</div>
                          <p className="desc-view-text">{p.example}</p>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      </div>
    );
  }

  if (mode === "choose") {
    return (
      <div className="desc-editor">
        <div className="desc-editor-head">
          <span className="desc-editor-title">Mô tả video</span>
          <span className="tag gray">Bắt buộc</span>
        </div>
        <div className="desc-editor-body">
          <div className="desc-editor-section desc-choices">
            <button className="desc-choice" onClick={() => setMode("manual")}>
              <span className="desc-choice-icon">
                <Pencil size={16} />
              </span>
              <span>
                <strong>Soạn thủ công</strong>
                <small>Tự chia phần, viết tóm tắt chung, nội dung và ví dụ cho từng phần.</small>
              </span>
            </button>
            <button className="desc-choice" onClick={generate}>
              <span className="desc-choice-icon">
                <Sparkles size={16} />
              </span>
              <span>
                <strong>Tạo bằng AI</strong>
                <small>AI dựa vào tiêu đề video và slide của bài để soạn bản nháp. Bạn đọc lại và duyệt trước khi lưu.</small>
              </span>
            </button>
          </div>
        </div>
        <div className="desc-editor-footer">
          <p className="desc-footer-note">Sinh viên thấy video cùng mô tả sau khi bạn lưu.</p>
          <button className="btn sm" disabled>
            Hủy
          </button>
          <button className="btn sm primary" disabled>
            Lưu video và mô tả
          </button>
        </div>
      </div>
    );
  }

  const generating = mode === "generating";
  const ai = mode === "ai";
  return (
    <div className="desc-editor">
      <div className="desc-editor-head">
        <span className="desc-editor-title">Mô tả video</span>
        {ai && (
          <span className="tag red">
            <Sparkles size={12} /> AI gợi ý
          </span>
        )}
        <span className="grow" />
        {mode === "manual" && (
          <button className="btn sm" onClick={generate}>
            <Sparkles size={14} /> Tạo bằng AI
          </button>
        )}
        {ai && (
          <button className="btn sm" onClick={generate}>
            <RotateCcw size={14} /> Tạo lại
          </button>
        )}
      </div>

      <div className="desc-editor-body">
        {generating && (
          <div className="desc-banner">
            <Loader2 size={14} className="spin" />
            <span className="grow">AI đang soạn mô tả video…</span>
            <button className="link" onClick={cancel}>
              Hủy
            </button>
          </div>
        )}
        {ai && (
          <div className="desc-banner">
            <Sparkles size={14} />
            <span>
              AI đã chia video thành {parts.length} phần và soạn mô tả. Hãy xem lại, sửa nếu cần rồi bấm Duyệt. Sinh viên chỉ thấy mô tả sau khi bạn duyệt.
            </span>
          </div>
        )}

        <div className="desc-editor-section">
          <label className="desc-editor-label">Tóm tắt chung</label>
          {generating ? (
            <Skeleton lines={3} />
          ) : (
            <textarea
              className="textarea sm"
              rows={4}
              placeholder="Tóm tắt nội dung chính của toàn bộ video…"
              value={summary}
              onChange={(e) => setSummary(e.target.value)}
            />
          )}
        </div>

        <div className="desc-editor-section">
          <div className="row between">
            <label className="desc-editor-label">Nội dung từng phần</label>
            {mode === "manual" && (
              <span className="small-13 muted">
                Đã mô tả {describedCount}/{parts.length} phần
              </span>
            )}
          </div>
          <div className="desc-page-btns">
            {parts.map((p, i) => (
              <button
                key={i}
                className={`desc-page-btn ${i === selected ? "active" : ""} ${mode === "manual" && filled(p) ? "filled" : ""}`}
                onClick={() => setSelected(i)}
              >
                {i + 1}
              </button>
            ))}
            {!generating && parts.length < 12 && (
              <button className="desc-page-btn" onClick={addPart} aria-label="Thêm phần">
                <Plus size={14} />
              </button>
            )}
          </div>
          {current && (
            <>
              <div className="desc-editor-page-title">
                Phần {selected + 1} · {range(selected)}
                {current.title ? ` · ${current.title}` : ""}
                {ai && edited(selected) && <span className="tag amber">Đã sửa</span>}
              </div>
              {generating ? (
                <>
                  <label className="desc-editor-label">Nội dung</label>
                  <Skeleton lines={2} />
                  <label className="desc-editor-label mt-s">Ví dụ</label>
                  <Skeleton lines={2} />
                </>
              ) : (
                <>
                  <div className="desc-part-meta">
                    <label>
                      <span className="desc-editor-label">Bắt đầu (phút:giây)</span>
                      <TimeInput
                        value={current.startSeconds}
                        max={duration ? duration - 1 : undefined}
                        onChange={(v) => update(selected, "startSeconds", v)}
                      />
                    </label>
                    <label className="grow">
                      <span className="desc-editor-label">Tiêu đề phần</span>
                      <input
                        className="input sm"
                        placeholder="Tiêu đề ngắn gọn…"
                        value={current.title}
                        onChange={(e) => update(selected, "title", e.target.value)}
                      />
                    </label>
                    {parts.length > 1 && (
                      <button className="row-action" onClick={removePart} aria-label="Xóa phần này" title="Xóa phần này">
                        <Trash2 size={16} />
                      </button>
                    )}
                  </div>
                  <label className="desc-editor-label mt-s">Nội dung</label>
                  <textarea
                    className="textarea sm"
                    rows={3}
                    placeholder="Nội dung chính của phần này…"
                    value={current.content}
                    onChange={(e) => update(selected, "content", e.target.value)}
                  />
                  <label className="desc-editor-label mt-s">Ví dụ</label>
                  <textarea
                    className="textarea sm"
                    rows={3}
                    placeholder="Ví dụ minh họa cho phần này…"
                    value={current.example}
                    onChange={(e) => update(selected, "example", e.target.value)}
                  />
                </>
              )}
            </>
          )}
        </div>
      </div>

      <div className="desc-editor-footer">
        <p className="desc-footer-note">
          {generating
            ? "Nút Duyệt sẽ bật khi AI soạn xong."
            : !ordered
              ? "Mốc bắt đầu của các phần phải tăng dần."
              : ai
                ? "Bạn là người quyết định nội dung sinh viên sẽ đọc."
                : complete
                  ? "Đã đủ tóm tắt, nội dung và ví dụ của mọi phần."
                  : `Cần có tóm tắt chung, nội dung và ví dụ của cả ${parts.length} phần để lưu.`}
        </p>
        <button className="btn sm" disabled={busy} onClick={cancel}>
          Hủy
        </button>
        <button className="btn sm primary" disabled={busy || generating || !ordered || (!ai && !complete)} onClick={save}>
          {ai || generating ? "Duyệt và lưu mô tả" : "Lưu video và mô tả"}
        </button>
      </div>
    </div>
  );
}

function TimeInput({ value, max, onChange }: { value: number; max?: number; onChange: (v: number) => void }) {
  const [text, setText] = useState(fmt(value));
  useEffect(() => setText(fmt(value)), [value]);
  return (
    <input
      className="input sm desc-time"
      value={text}
      inputMode="numeric"
      aria-label="Thời điểm bắt đầu"
      onChange={(e) => setText(e.target.value)}
      onBlur={() => {
        const v = parse(text);
        if (v === undefined) return setText(fmt(value));
        onChange(max !== undefined ? Math.min(v, max) : v);
      }}
    />
  );
}

function Skeleton({ lines }: { lines: number }) {
  return (
    <div className="desc-skeleton">
      {Array.from({ length: lines }, (_, i) => (
        <span key={i} style={{ width: i === lines - 1 ? "60%" : "100%" }} />
      ))}
    </div>
  );
}
