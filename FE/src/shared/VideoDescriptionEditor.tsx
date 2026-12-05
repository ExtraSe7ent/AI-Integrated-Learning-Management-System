import { useEffect, useState } from "react";
import { BookOpen, Loader2 } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import { useAction } from "./UI";

type ChapterDraft = { startSeconds: number; title: string; content: string };

export function VideoDescriptionEditor({
  referenceId,
  chapters: initialChapters,
  onSaved,
}: {
  referenceId: string;
  chapters: { startSeconds: number; title?: string }[];
  onSaved?: () => void;
}) {
  const [drafts, setDrafts] = useState<ChapterDraft[]>([]);
  const [loaded, setLoaded] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [selected, setSelected] = useState(0);
  const { run, busy } = useAction();

  useEffect(() => {
    let alive = true;
    lessonApi.getVideoChapters(referenceId).then((data) => {
      if (!alive) return;
      if (data.length > 0) {
        setDrafts(data.map((c) => ({ startSeconds: c.startSeconds, title: c.title ?? "", content: c.content ?? "" })));
      } else if (initialChapters.length > 0) {
        setDrafts(initialChapters.map((c) => ({ startSeconds: c.startSeconds, title: c.title ?? "", content: "" })));
      }
      setLoaded(true);
      setDirty(false);
    });
    return () => { alive = false; };
  }, [referenceId]);

  const update = (idx: number, field: keyof ChapterDraft, value: string | number) => {
    setDrafts((prev) => prev.map((d, i) => (i === idx ? { ...d, [field]: value } : d)));
    setDirty(true);
  };

  const describedCount = drafts.filter((d) => d.title.trim() || d.content.trim()).length;
  const current = drafts[selected];

  const save = async () => {
    const result = await run(
      () => lessonApi.updateVideoChapters(referenceId, drafts.filter((d) => d.title.trim() || d.content.trim())),
      "Đã lưu mô tả video",
    );
    if (result) {
      setDirty(false);
      onSaved?.();
    }
  };

  const reset = async () => {
    setLoaded(false);
    const data = await lessonApi.getVideoChapters(referenceId);
    if (data.length > 0) {
      setDrafts(data.map((c) => ({ startSeconds: c.startSeconds, title: c.title ?? "", content: c.content ?? "" })));
    }
    setLoaded(true);
    setDirty(false);
  };

  const fmt = (s: number) => {
    const m = Math.floor(s / 60);
    const sec = s % 60;
    return `${String(m).padStart(2, "0")}:${String(sec).padStart(2, "0")}`;
  };

  if (!loaded) return <div className="desc-editor-loading">Đang tải…</div>;
  if (drafts.length === 0) return <div className="desc-editor-loading muted">Video chưa có phân đoạn.</div>;

  return (
    <div className="desc-editor">
      <div className="desc-editor-head">
        <BookOpen size={16} />
        <span className="strong">Mô tả video</span>
      </div>

      <div className="desc-editor-body">
        <div className="desc-editor-section">
          <div className="row between">
            <label className="desc-editor-label">Nội dung từng phần</label>
            <span className="small muted">Đã mô tả {describedCount}/{drafts.length} phần</span>
          </div>
          <div className="desc-page-btns">
            {drafts.map((_, i) => {
              const filled = drafts[i] && (drafts[i].title.trim() || drafts[i].content.trim());
              return (
                <button
                  key={i}
                  className={`desc-page-btn ${i === selected ? "active" : ""} ${filled ? "filled" : ""}`}
                  onClick={() => setSelected(i)}
                >
                  {i + 1}
                </button>
              );
            })}
          </div>
        </div>

        {current && (
          <div className="desc-editor-section">
            <div className="desc-editor-page-title">
              Phần {selected + 1} · {fmt(current.startSeconds)}
              {current.title ? ` · ${current.title}` : ""}
            </div>

            <label className="desc-editor-label mt-s">Tiêu đề</label>
            <input
              className="input sm"
              placeholder="Tiêu đề phần này..."
              value={current.title}
              onChange={(e) => update(selected, "title", e.target.value)}
            />

            <label className="desc-editor-label mt-s">Nội dung</label>
            <textarea
              className="textarea sm"
              rows={4}
              placeholder="Nội dung chính của phần này..."
              value={current.content}
              onChange={(e) => update(selected, "content", e.target.value)}
            />
          </div>
        )}
      </div>

      <div className="desc-editor-footer">
        <button className="btn sm" disabled={busy || !dirty} onClick={reset}>
          Hủy
        </button>
        <button className="btn sm primary" disabled={busy || !dirty} onClick={save}>
          {busy && <Loader2 size={14} className="spin" />} Lưu mô tả video
        </button>
      </div>
    </div>
  );
}
