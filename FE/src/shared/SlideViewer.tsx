import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { CheckCircle2, ChevronLeft, ChevronRight, Download, Maximize2, Minimize2 } from "lucide-react";
import * as pdfjs from "pdfjs-dist/legacy/build/pdf.mjs";
import workerUrl from "pdfjs-dist/legacy/build/pdf.worker.min.mjs?url";
import { fetchFile, openFile } from "../api/client";
import { setImmersive, useBackClose } from "./native";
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
  // Nút điều khiển phủ lên slide (điện thoại): tự ẩn sau vài giây, chạm vào slide để hiện lại.
  const [ui, setUi] = useState(true);
  const [vp, setVp] = useState(0);
  const hideTimer = useRef<number>();
  const touch = useRef<{ x: number; y: number }>();

  const poke = useCallback(() => {
    setUi(true);
    window.clearTimeout(hideTimer.current);
    hideTimer.current = window.setTimeout(() => setUi(false), 2800);
  }, []);
  useEffect(() => {
    poke();
    return () => window.clearTimeout(hideTimer.current);
  }, [poke]);
  useEffect(() => {
    const bump = () => setVp((n) => n + 1);
    window.addEventListener("resize", bump);
    window.addEventListener("orientationchange", bump);
    return () => {
      window.removeEventListener("resize", bump);
      window.removeEventListener("orientationchange", bump);
    };
  }, []);
  useBackClose(() => setFull(false), full);
  useEffect(() => {
    if (!full) return;
    setImmersive(true);
    return () => {
      setImmersive(false);
    };
  }, [full]);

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

  const renderPage = useCallback(async (doc: pdfjs.PDFDocumentProxy, pageNum: number, canvas: HTMLCanvasElement, maxWidth: number, maxHeight = Infinity) => {
    const p = await doc.getPage(pageNum);
    const base = p.getViewport({ scale: 1 });
    const scale = Math.min(maxWidth / base.width, maxHeight / base.height) * window.devicePixelRatio;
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
    const narrow = window.innerWidth <= 820 || window.innerHeight <= 520;
    // Điện thoại: slide phủ kín chiều ngang khung; toàn màn hình: vừa khít cả chiều ngang lẫn chiều dọc.
    const maxWidth = full ? window.innerWidth - (narrow ? 0 : 80) : narrow ? (parent?.clientWidth ?? 360) : Math.min((parent?.clientWidth ?? 800) - 20, 900);
    const maxHeight = full ? window.innerHeight - (narrow ? 0 : 160) : Infinity;
    (async () => {
      if (cancelled) return;
      await renderPage(doc, page, canvas, maxWidth, maxHeight);
    })();
    return () => { cancelled = true; };
  }, [doc, page, full, vp, renderPage]);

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
      if ((e.target as HTMLElement | null)?.tagName === "INPUT") return;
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

  const onTouchStart = (e: React.TouchEvent) => {
    const t = e.touches[0];
    touch.current = { x: t.clientX, y: t.clientY };
  };
  const onTouchEnd = (e: React.TouchEvent) => {
    const start = touch.current;
    touch.current = undefined;
    if ((e.target as HTMLElement).closest("button") || !start) return;
    const t = e.changedTouches[0];
    const dx = t.clientX - start.x;
    const dy = t.clientY - start.y;
    if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy) * 1.5) {
      goTo(dx < 0 ? page + 1 : page - 1);
      poke();
    } else if (Math.abs(dx) < 10 && Math.abs(dy) < 10) {
      if (ui) {
        window.clearTimeout(hideTimer.current);
        setUi(false);
      } else poke();
    }
  };

  const slideArea = (
    <div className={`slide-single ${full ? "slide-full" : ""}`}>
      <div className="slide-stage" onTouchStart={onTouchStart} onTouchEnd={onTouchEnd}>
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
          <span className="slide-count">
            {page} / {pages}
          </span>
        )}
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
      <div className={`viewer full ${ui ? "" : "ui-off"}`}>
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
    <div className={`viewer ${ui ? "" : "ui-off"}`}>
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
