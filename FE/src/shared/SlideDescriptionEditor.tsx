import { useEffect, useState } from "react";
import { BookOpen, Sparkles, Loader2 } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import { useAction } from "./UI";

type PageDraft = { title: string; content: string; example: string };

export function SlideDescriptionEditor({
  lessonId,
  totalPages,
  currentPage,
  onPageSelect,
  onSaved,
}: {
  lessonId: string;
  totalPages: number;
  currentPage: number;
  onPageSelect: (page: number) => void;
  onSaved?: () => void;
}) {
  const [summary, setSummary] = useState("");
  const [pages, setPages] = useState<Record<number, PageDraft>>({});
  const [loaded, setLoaded] = useState(false);
  const [dirty, setDirty] = useState(false);
  const { run, busy } = useAction();

  useEffect(() => {
    let alive = true;
    lessonApi.getSlideDescription(lessonId).then((data) => {
      if (!alive) return;
      setSummary(data.slideDescription ?? "");
      const map: Record<number, PageDraft> = {};
      for (const p of data.pages) {
        map[p.page] = { title: p.title ?? "", content: p.content ?? "", example: p.example ?? "" };
      }
      setPages(map);
      setLoaded(true);
      setDirty(false);
    });
    return () => { alive = false; };
  }, [lessonId]);

  const updatePage = (page: number, field: keyof PageDraft, value: string) => {
    setPages((prev) => ({
      ...prev,
      [page]: { ...(prev[page] ?? { title: "", content: "", example: "" }), [field]: value },
    }));
    setDirty(true);
  };

  const describedCount = Object.values(pages).filter(
    (p) => p.title.trim() || p.content.trim() || p.example.trim(),
  ).length;

  const current = pages[currentPage] ?? { title: "", content: "", example: "" };

  const save = async () => {
    const pageList: { page: number; title?: string; content?: string; example?: string }[] = [];
    for (let i = 1; i <= totalPages; i++) {
      const p = pages[i];
      if (p && (p.title.trim() || p.content.trim() || p.example.trim())) {
        pageList.push({ page: i, title: p.title || undefined, content: p.content || undefined, example: p.example || undefined });
      }
    }
    const result = await run(
      () => lessonApi.updateSlideDescription(lessonId, { slideDescription: summary || undefined, pages: pageList }),
      "Đã lưu mô tả slide",
    );
    if (result) {
      setDirty(false);
      onSaved?.();
    }
  };

  const generate = async () => {
    const result = await run(
      () => lessonApi.generateSlideDescription(lessonId),
      "Đã tạo mô tả bằng AI, bấm Lưu để áp dụng",
    );
    if (result) {
      setSummary(result.slideDescription ?? "");
      const map: Record<number, PageDraft> = {};
      for (const p of result.pages) {
        map[p.page] = { title: p.title ?? "", content: p.content ?? "", example: p.example ?? "" };
      }
      setPages(map);
      setDirty(true);
    }
  };

  const reset = async () => {
    setLoaded(false);
    const data = await lessonApi.getSlideDescription(lessonId);
    setSummary(data.slideDescription ?? "");
    const map: Record<number, PageDraft> = {};
    for (const p of data.pages) {
      map[p.page] = { title: p.title ?? "", content: p.content ?? "", example: p.example ?? "" };
    }
    setPages(map);
    setLoaded(true);
    setDirty(false);
  };

  if (!loaded) return <div className="desc-editor-loading">Đang tải…</div>;

  return (
    <div className="desc-editor">
      <div className="desc-editor-head">
        <BookOpen size={16} />
        <span className="strong">Mô tả slide</span>
        <span style={{ flex: 1 }} />
        <button className="btn sm" disabled={busy} onClick={generate}>
          {busy ? <Loader2 size={14} className="spin" /> : <Sparkles size={14} />} Tạo bằng AI
        </button>
      </div>

      <div className="desc-editor-body">
        <div className="desc-editor-section">
          <label className="desc-editor-label">Tóm tắt chung</label>
          <textarea
            className="textarea sm"
            rows={3}
            placeholder="Tóm tắt nội dung chính của toàn bộ slide..."
            value={summary}
            onChange={(e) => { setSummary(e.target.value); setDirty(true); }}
          />
        </div>

        <div className="desc-editor-section">
          <div className="row between">
            <label className="desc-editor-label">Nội dung từng trang</label>
            <span className="small muted">Đã mô tả {describedCount}/{totalPages} trang</span>
          </div>
          <div className="desc-page-btns">
            {Array.from({ length: totalPages }, (_, i) => i + 1).map((p) => {
              const filled = pages[p] && (pages[p].title.trim() || pages[p].content.trim());
              return (
                <button
                  key={p}
                  className={`desc-page-btn ${p === currentPage ? "active" : ""} ${filled ? "filled" : ""}`}
                  onClick={() => onPageSelect(p)}
                >
                  {p}
                </button>
              );
            })}
          </div>
        </div>

        <div className="desc-editor-section">
          <div className="desc-editor-page-title">
            Trang {currentPage}
            {current.title ? ` · ${current.title}` : ""}
          </div>

          <label className="desc-editor-label mt-s">Tiêu đề trang</label>
          <input
            className="input sm"
            placeholder="Tiêu đề ngắn gọn..."
            value={current.title}
            onChange={(e) => updatePage(currentPage, "title", e.target.value)}
          />

          <label className="desc-editor-label mt-s">Nội dung</label>
          <textarea
            className="textarea sm"
            rows={3}
            placeholder="Nội dung chính của trang này..."
            value={current.content}
            onChange={(e) => updatePage(currentPage, "content", e.target.value)}
          />

          <label className="desc-editor-label mt-s">Ví dụ</label>
          <textarea
            className="textarea sm"
            rows={3}
            placeholder="Ví dụ minh hoạ cho trang này..."
            value={current.example}
            onChange={(e) => updatePage(currentPage, "example", e.target.value)}
          />
        </div>
      </div>

      <div className="desc-editor-footer">
        <button className="btn sm" disabled={busy || !dirty} onClick={reset}>
          Hủy
        </button>
        <button className="btn sm primary" disabled={busy || !dirty} onClick={save}>
          Lưu slide và mô tả
        </button>
      </div>
    </div>
  );
}
