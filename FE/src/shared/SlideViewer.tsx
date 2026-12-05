import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { CheckCircle2, ChevronLeft, ChevronRight, Download, Maximize2, Minimize2 } from "lucide-react";
import * as pdfjs from "pdfjs-dist";
import workerUrl from "pdfjs-dist/build/pdf.worker.min.mjs?url";
import { fetchFile, openFile } from "../api/client";
import type { SlideInfo } from "../api/types";

pdfjs.GlobalWorkerOptions.workerSrc = workerUrl;

/**
 * Trình xem slide (Hình 11, 30): hiển thị từng trang một với nút chuyển trái/phải, thanh thumbnail phía dưới,
 * toàn màn hình kiểu PowerPoint (Esc thoát, mũi tên trái/phải chuyển trang).
 */
export function SlideViewer({
  slide,
  startPage = 1,
  controlledPage,
  onPage,
  onPageChange,
  finished,
  actions,
  title = "Slide bài học",
  description,
}: {
  slide: SlideInfo;
  startPage?: number;
  controlledPage?: number;
  onPage?: (page: number) => void;
  onPageChange?: (page: number) => void;
  finished?: boolean;
  actions?: ReactNode;
  title?: ReactNode;
  description?: ReactNode;
}) {
  const mainCanvas = useRef<HTMLCanvasElement>(null);
  const thumbStrip = useRef<HTMLDivElement>(null);
  const [doc, setDoc] = useState<pdfjs.PDFDocumentProxy>();
  const [error, setError] = useState<string>();
  const [page, setPage] = useState(startPage);
  const [full, setFull] = useState(false);
  const isPdf = slide.fileName.toLowerCase().endsWith(".pdf");
  const furthest = useRef(startPage);
  const [thumbs, setThumbs] = useState<string[]>([]);

  useEffect(() => {
    if (!isPdf) return;
    let alive = true;
    setDoc(undefined);
    setError(undefined);
    setThumbs([]);
    fetchFile(slide.url)
      .then((blob) => blob.arrayBuffer())
      .then((data) => pdfjs.getDocument({ data }).promise)
      .then((loaded) => alive && setDoc(loaded))
      .catch(() => alive && setError("Không mở được slide."));
    return () => { alive = false; };
  }, [slide.url, isPdf]);

  const renderPage = useCallback(async (doc: pdfjs.PDFDocumentProxy, pageNum: number, canvas: HTMLCanvasElement, maxWidth: number) => {
    const p = await doc.getPage(pageNum);
    const base = p.getViewport({ scale: 1 });
    const scale = (maxWidth / base.width) * window.devicePixelRatio;
    const viewport = p.getViewport({ scale });
    canvas.width = viewport.width;
    canvas.height = viewport.height;
    canvas.style.width = `${viewport.width / window.devicePixelRatio}px`;
    canvas.style.height = `${viewport.height / window.devicePixelRatio}px`;
    await p.render({ canvasContext: canvas.getContext("2d")!, viewport }).promise;
  }, []);

  useEffect(() => {
    if (!doc || !mainCanvas.current) return;
    let cancelled = false;
    const canvas = mainCanvas.current;
    const parent = canvas.parentElement;
    const maxWidth = full ? window.innerWidth - 80 : Math.min((parent?.clientWidth ?? 800) - 20, 900);
    (async () => {
      if (cancelled) return;
      await renderPage(doc, page, canvas, maxWidth);
    })();
    return () => { cancelled = true; };
  }, [doc, page, full, renderPage]);

  useEffect(() => {
    if (!doc) return;
    let cancelled = false;
    (async () => {
      const urls: string[] = [];
      for (let i = 1; i <= doc.numPages; i++) {
        if (cancelled) return;
        const p = await doc.getPage(i);
        const base = p.getViewport({ scale: 1 });
        const viewport = p.getViewport({ scale: 120 / base.width });
        const c = document.createElement("canvas");
        c.width = viewport.width;
        c.height = viewport.height;
        await p.render({ canvasContext: c.getContext("2d")!, viewport }).promise;
        urls.push(c.toDataURL("image/jpeg", 0.6));
      }
      if (!cancelled) setThumbs(urls);
    })();
    return () => { cancelled = true; };
  }, [doc]);

  const goTo = useCallback((n: number) => {
    if (!doc || n < 1 || n > doc.numPages) return;
    setPage(n);
    onPageChange?.(n);
    if (n > furthest.current) {
      furthest.current = n;
      onPage?.(n);
    }
  }, [doc, onPage, onPageChange]);

  useEffect(() => {
    if (controlledPage && controlledPage !== page && doc && controlledPage >= 1 && controlledPage <= doc.numPages) {
      goTo(controlledPage);
    }
  }, [controlledPage]);

  useEffect(() => {
    const handler = (e: KeyboardEvent) => {
      if (e.key === "ArrowRight" || e.key === "ArrowDown") { e.preventDefault(); goTo(page + 1); }
      else if (e.key === "ArrowLeft" || e.key === "ArrowUp") { e.preventDefault(); goTo(page - 1); }
      else if (e.key === "Escape" && full) { e.preventDefault(); setFull(false); }
    };
    window.addEventListener("keydown", handler);
    return () => window.removeEventListener("keydown", handler);
  }, [page, full, goTo]);

  useEffect(() => {
    if (thumbStrip.current) {
      const active = thumbStrip.current.children[page - 1] as HTMLElement;
      active?.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
    }
  }, [page]);

  const pages = doc?.numPages ?? slide.pages ?? 0;

  if (!isPdf) {
    return (
      <div className="viewer">
        <div className="viewer-bar">
          <span className="grow strong">{title}</span>
        </div>
        <div className="empty">
          <h3>{slide.fileName}</h3>
          <p>Tệp PPTX ({slide.pages ?? 0} trang) không xem trực tiếp được trên trình duyệt. Hãy tải xuống để xem.</p>
          <button className="btn primary mt" onClick={() => { openFile(slide.url, slide.fileName, true); onPage?.(slide.pages ?? 1); }}>
            <Download size={15} /> Tải slide
          </button>
        </div>
      </div>
    );
  }

  const slideArea = (
    <div className={`slide-single ${full ? "slide-full" : ""}`}>
      <div className="slide-stage">
        {pages > 1 && (
          <button className="slide-arrow left" onClick={() => goTo(page - 1)} disabled={page <= 1} aria-label="Trang trước">
            <ChevronLeft size={24} />
          </button>
        )}
        <div className="slide-canvas-wrap">
          {error && <div className="notice red">{error}</div>}
          {!doc && !error && <div className="muted" style={{ padding: 40 }}>Đang mở slide…</div>}
          <canvas ref={mainCanvas} aria-label={`Trang ${page}`} />
        </div>
        {pages > 1 && (
          <button className="slide-arrow right" onClick={() => goTo(page + 1)} disabled={page >= pages} aria-label="Trang sau">
            <ChevronRight size={24} />
          </button>
        )}
      </div>
      {thumbs.length > 0 && (
        <div className="slide-thumbs" ref={thumbStrip}>
          {thumbs.map((src, i) => (
            <button key={i} className={`slide-thumb ${i + 1 === page ? "on" : ""}`} onClick={() => goTo(i + 1)}>
              <img src={src} alt={`Trang ${i + 1}`} />
            </button>
          ))}
        </div>
      )}
      {finished && !full && (
        <div className="toast viewer-toast" style={{ margin: "8px auto" }}>
          <CheckCircle2 size={16} /> Bạn đã xem hết slide bài học
        </div>
      )}
    </div>
  );

  if (full) {
    return (
      <div className="viewer full">
        <div className="viewer-bar">
          <span className="grow strong">{slide.fileName}</span>
          <span className="small muted">Trang {page} / {pages}</span>
          <button className="btn ghost sm" onClick={() => openFile(slide.url, slide.fileName, true)} aria-label="Tải xuống"><Download size={15} /></button>
          <button className="btn ghost sm" onClick={() => setFull(false)} aria-label="Thoát toàn màn hình"><Minimize2 size={15} /></button>
        </div>
        {slideArea}
      </div>
    );
  }

  return (
    <div className="viewer">
      <div className="viewer-bar">
        <span className="grow strong">{slide.fileName}</span>
        {slide.pending && <span className="badge green">Đã tải lên</span>}
        <button className="slide-nav-btn" onClick={() => goTo(page - 1)} disabled={page <= 1} aria-label="Trang trước"><ChevronLeft size={16} /></button>
        <input className="input page-input" value={page} aria-label="Trang" onChange={(e) => { const n = Number(e.target.value); if (n >= 1 && n <= pages) goTo(n); }} />
        <span className="muted">/ {pages}</span>
        <button className="slide-nav-btn" onClick={() => goTo(page + 1)} disabled={page >= pages} aria-label="Trang sau"><ChevronRight size={16} /></button>
        {actions}
        <button className="btn ghost sm" onClick={() => openFile(slide.url, slide.fileName, true)} aria-label="Tải xuống"><Download size={15} /></button>
        <button className="btn ghost sm" onClick={() => setFull(true)} aria-label="Toàn màn hình"><Maximize2 size={15} /></button>
      </div>
      <div className="slide-layout">
        {slideArea}
        {description && <div className="slide-desc">{description}</div>}
      </div>
    </div>
  );
}
