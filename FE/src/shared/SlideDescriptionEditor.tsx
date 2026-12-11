import { useEffect, useRef, useState } from "react";
import { Check, ChevronDown, ChevronUp, Loader2, Pencil, RotateCcw, Sparkles } from "lucide-react";
import { lessonApi } from "../api/endpoints";
import type { SlidePageDesc } from "../api/types";
import { useAction } from "./UI";

type PageDraft = { title: string; content: string; example: string };
/** Figma 03 · Tải slide: chọn cách soạn → soạn tay / AI đang soạn → AI soạn xong chờ duyệt → đã duyệt. */
type Mode = "view" | "choose" | "manual" | "generating" | "ai";

const EMPTY: PageDraft = { title: "", content: "", example: "" };

function toMap(pages: SlidePageDesc[]) {
  const map: Record<number, PageDraft> = {};
  for (const p of pages) map[p.page] = { title: p.title ?? "", content: p.content ?? "", example: p.example ?? "" };
  return map;
}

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
  const [saved, setSaved] = useState<{ summary: string; pages: Record<number, PageDraft> }>();
  const [summary, setSummary] = useState("");
  const [pages, setPages] = useState<Record<number, PageDraft>>({});
  const [aiPages, setAiPages] = useState<Record<number, PageDraft>>({});
  const [mode, setMode] = useState<Mode>("choose");
  const generation = useRef(0);
  const { run, busy } = useAction();

  const load = async () => {
    const data = await lessonApi.getSlideDescription(lessonId);
    const map = toMap(data.pages);
    const s = data.slideDescription ?? "";
    setSaved({ summary: s, pages: map });
    setSummary(s);
    setPages(map);
    setMode(s.trim() || data.pages.length > 0 ? "view" : "choose");
  };

  useEffect(() => {
    setSaved(undefined);
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lessonId]);

  const updatePage = (page: number, field: keyof PageDraft, value: string) =>
    setPages((prev) => ({ ...prev, [page]: { ...(prev[page] ?? EMPTY), [field]: value } }));

  const filled = (p?: PageDraft) => !!p && !!p.content.trim();
  const allPages = Array.from({ length: totalPages }, (_, i) => i + 1);
  const describedCount = allPages.filter((p) => filled(pages[p])).length;
  const complete = summary.trim().length > 0 && allPages.every((p) => filled(pages[p]) && pages[p].example.trim());
  const current = pages[currentPage] ?? EMPTY;
  const edited = (p: number) => {
    const a = aiPages[p];
    const b = pages[p];
    return !!a && !!b && (a.content !== b.content || a.example !== b.example || a.title !== b.title);
  };

  const generate = async () => {
    const token = ++generation.current;
    setMode("generating");
    try {
      const result = await lessonApi.generateSlideDescription(lessonId);
      if (token !== generation.current) return;
      const map = toMap(result.pages);
      setSummary(result.slideDescription ?? "");
      setPages(map);
      setAiPages(map);
      setMode("ai");
    } catch {
      if (token === generation.current) setMode(saved && (saved.summary || Object.keys(saved.pages).length) ? "manual" : "choose");
    }
  };

  const cancel = () => {
    generation.current++;
    if (!saved) return;
    setSummary(saved.summary);
    setPages(saved.pages);
    setMode(saved.summary.trim() || Object.keys(saved.pages).length > 0 ? "view" : "choose");
  };

  const save = async () => {
    const pageList = allPages
      .filter((p) => pages[p] && (pages[p].title.trim() || pages[p].content.trim() || pages[p].example.trim()))
      .map((p) => ({ page: p, title: pages[p].title || undefined, content: pages[p].content || undefined, example: pages[p].example || undefined }));
    const result = await run(
      () => lessonApi.updateSlideDescription(lessonId, { slideDescription: summary || undefined, pages: pageList }),
      mode === "ai" ? "Đã duyệt và lưu mô tả slide" : "Đã lưu mô tả slide",
    );
    if (result) {
      await load();
      onSaved?.();
    }
  };

  if (!saved) return <div className="desc-editor-loading">Đang tải…</div>;

  if (mode === "view") {
    return (
      <div className="desc-editor">
        <div className="desc-editor-head">
          <span className="desc-editor-title">Mô tả slide</span>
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
            {allPages.map((p) => {
              const page = saved.pages[p];
              const open = p === currentPage;
              return (
                <div key={p} className={`desc-acc-item ${open ? "open" : ""}`}>
                  <button className="desc-acc-head" onClick={() => onPageSelect(p)}>
                    <span>
                      Trang {p}
                      {page?.title ? ` · ${page.title}` : ""}
                    </span>
                    {open ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                  </button>
                  {open && (
                    <div className="desc-acc-body">
                      {page?.content ? (
                        <>
                          <div className="desc-editor-label">Nội dung</div>
                          <p className="desc-view-text">{page.content}</p>
                        </>
                      ) : (
                        <p className="muted small-13">Chưa có mô tả cho trang này.</p>
                      )}
                      {page?.example && (
                        <div className="desc-example-box">
                          <div className="desc-editor-label red">Ví dụ</div>
                          <p className="desc-view-text">{page.example}</p>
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
          <span className="desc-editor-title">Mô tả slide</span>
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
                <small>Tự viết tóm tắt chung, nội dung và ví dụ cho từng trang.</small>
              </span>
            </button>
            <button className="desc-choice" onClick={generate}>
              <span className="desc-choice-icon">
                <Sparkles size={16} />
              </span>
              <span>
                <strong>Tạo bằng AI</strong>
                <small>AI đọc slide và soạn bản nháp. Bạn đọc lại và duyệt trước khi lưu.</small>
              </span>
            </button>
          </div>
        </div>
        <div className="desc-editor-footer">
          <p className="desc-footer-note">Slide chỉ được lưu khi đã có mô tả. Sinh viên thấy slide cùng mô tả.</p>
          <button className="btn sm" disabled>
            Hủy
          </button>
          <button className="btn sm primary" disabled>
            Lưu slide và mô tả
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
        <span className="desc-editor-title">Mô tả slide</span>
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
            <span className="grow">AI đang đọc slide và soạn mô tả…</span>
            <button className="link" onClick={cancel}>
              Hủy
            </button>
          </div>
        )}
        {ai && (
          <div className="desc-banner">
            <Sparkles size={14} />
            <span>
              AI đã soạn từ {totalPages} trang slide. Hãy đọc lại, sửa nếu cần rồi bấm Duyệt. Sinh viên chỉ thấy mô tả sau khi bạn duyệt.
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
              placeholder="Tóm tắt nội dung chính của toàn bộ slide…"
              value={summary}
              onChange={(e) => setSummary(e.target.value)}
            />
          )}
        </div>

        <div className="desc-editor-section">
          <div className="row between">
            <label className="desc-editor-label">Nội dung từng trang</label>
            {mode === "manual" && (
              <span className="small-13 muted">
                Đã mô tả {describedCount}/{totalPages} trang
              </span>
            )}
          </div>
          <div className="desc-page-btns">
            {allPages.map((p) => (
              <button
                key={p}
                className={`desc-page-btn ${p === currentPage ? "active" : ""} ${mode === "manual" && filled(pages[p]) ? "filled" : ""}`}
                onClick={() => onPageSelect(p)}
              >
                {p}
              </button>
            ))}
          </div>
          <div className="desc-editor-page-title">
            Trang {currentPage}
            {current.title ? ` · ${current.title}` : ""}
            {ai && edited(currentPage) && <span className="tag amber">Đã sửa</span>}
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
              <label className="desc-editor-label">Tiêu đề trang</label>
              <input
                className="input sm"
                placeholder="Tiêu đề ngắn gọn…"
                value={current.title}
                onChange={(e) => updatePage(currentPage, "title", e.target.value)}
              />
              <label className="desc-editor-label mt-s">Nội dung</label>
              <textarea
                className="textarea sm"
                rows={3}
                placeholder="Nội dung chính của trang này…"
                value={current.content}
                onChange={(e) => updatePage(currentPage, "content", e.target.value)}
              />
              <label className="desc-editor-label mt-s">Ví dụ</label>
              <textarea
                className="textarea sm"
                rows={3}
                placeholder="Ví dụ minh họa cho trang này…"
                value={current.example}
                onChange={(e) => updatePage(currentPage, "example", e.target.value)}
              />
            </>
          )}
        </div>
      </div>

      <div className="desc-editor-footer">
        <p className="desc-footer-note">
          {generating
            ? "Nút Duyệt sẽ bật khi AI soạn xong."
            : ai
              ? "Bạn là người quyết định nội dung sinh viên sẽ đọc."
              : complete
                ? "Đã đủ tóm tắt, nội dung và ví dụ của mọi trang."
                : `Cần có tóm tắt chung, nội dung và ví dụ của cả ${totalPages} trang để lưu.`}
        </p>
        <button className="btn sm" disabled={busy} onClick={cancel}>
          Hủy
        </button>
        <button className="btn sm primary" disabled={busy || generating || (!ai && !complete)} onClick={save}>
          {ai || generating ? "Duyệt và lưu mô tả" : "Lưu slide và mô tả"}
        </button>
      </div>
    </div>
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
