import { useEffect, useRef, useState, type ReactNode } from "react";
import { CheckCircle2, Download, Maximize2, Minimize2, Minus, Plus } from "lucide-react";
import * as pdfjs from "pdfjs-dist";
import workerUrl from "pdfjs-dist/build/pdf.worker.min.mjs?url";
import { fetchFile, openFile } from "../api/client";
import type { SlideInfo } from "../api/types";

pdfjs.GlobalWorkerOptions.workerSrc = workerUrl;

/**
 * Trình xem slide (Hình 11, 30): ô số trang, thu phóng, tải xuống, toàn màn hình. Reports the furthest page the
 * reader scrolled to so the slide activity can be marked done at the last page.
 */
export function SlideViewer({
  slide,
  startPage = 1,
  onPage,
  onPageChange,
  finished,
  actions,
  title = "Slide bài học",
}: {
  slide: SlideInfo;
  startPage?: number;
  onPage?: (page: number) => void;
  onPageChange?: (page: number) => void;
  finished?: boolean;
  actions?: ReactNode;
  title?: ReactNode;
}) {
  const container = useRef<HTMLDivElement>(null);
  const canvases = useRef<HTMLCanvasElement[]>([]);
  const [doc, setDoc] = useState<pdfjs.PDFDocumentProxy>();
  const [error, setError] = useState<string>();
  const [page, setPage] = useState(startPage);
  const [zoom, setZoom] = useState(100);
  const [full, setFull] = useState(false);
  const isPdf = slide.fileName.toLowerCase().endsWith(".pdf");
  const furthest = useRef(0);

  useEffect(() => {
    if (!isPdf) return;
    let alive = true;
    setDoc(undefined);
    setError(undefined);
    fetchFile(slide.url)
      .then((blob) => blob.arrayBuffer())
      .then((data) => pdfjs.getDocument({ data }).promise)
      .then((loaded) => alive && setDoc(loaded))
      .catch(() => alive && setError("Không mở được slide."));
    return () => {
      alive = false;
    };
  }, [slide.url, isPdf]);

  useEffect(() => {
    if (!doc || !container.current) return;
    let cancelled = false;
    const width = Math.min(container.current.clientWidth - 40, 900) * (zoom / 100);
    (async () => {
      for (let i = 1; i <= doc.numPages; i++) {
        const p = await doc.getPage(i);
        if (cancelled) return;
        const base = p.getViewport({ scale: 1 });
        const viewport = p.getViewport({ scale: (width / base.width) * window.devicePixelRatio });
        const canvas = canvases.current[i - 1];
        if (!canvas) continue;
        canvas.width = viewport.width;
        canvas.height = viewport.height;
        canvas.style.width = `${viewport.width / window.devicePixelRatio}px`;
        canvas.style.height = `${viewport.height / window.devicePixelRatio}px`;
        await p.render({ canvasContext: canvas.getContext("2d")!, viewport }).promise;
      }
      if (startPage > 1) scrollTo(startPage);
    })();
    return () => {
      cancelled = true;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [doc, zoom, full]);

  const scrollTo = (n: number) => {
    const target = canvases.current[n - 1];
    if (target && container.current) container.current.scrollTop = target.offsetTop - 18;
  };

  const onScroll = () => {
    const box = container.current;
    if (!box || !doc) return;
    const atBottom = box.scrollTop + box.clientHeight >= box.scrollHeight - 8;
    let current = 1;
    canvases.current.forEach((c, i) => {
      if (c && c.offsetTop - box.scrollTop < box.clientHeight / 2) current = i + 1;
    });
    if (atBottom) current = doc.numPages;
    setPage(current);
    onPageChange?.(current);
    if (current > furthest.current) {
      furthest.current = current;
      onPage?.(current);
    }
  };

  const pages = doc?.numPages ?? slide.pages ?? 0;

  return (
    <div className={`viewer ${full ? "full" : ""}`}>
      <div className="viewer-bar">
        <span className="grow strong">{title}</span>
        {title !== slide.fileName && <span className="muted small">{slide.fileName}</span>}
        {isPdf && (
          <>
            <input
              className="input page-input"
              value={page}
              aria-label="Trang"
              onChange={(e) => {
                const n = Number(e.target.value);
                if (n >= 1 && n <= pages) {
                  setPage(n);
                  onPageChange?.(n);
                  scrollTo(n);
                }
              }}
            />
            <span className="muted">/ {pages}</span>
            <button className="btn ghost sm" onClick={() => setZoom((z) => Math.max(50, z - 10))} aria-label="Thu nhỏ">
              <Minus size={15} />
            </button>
            <span className="small">{zoom}%</span>
            <button className="btn ghost sm" onClick={() => setZoom((z) => Math.min(200, z + 10))} aria-label="Phóng to">
              <Plus size={15} />
            </button>
          </>
        )}
        {actions}
        <button className="btn ghost sm" onClick={() => openFile(slide.url, slide.fileName, true)} aria-label="Tải xuống">
          <Download size={15} />
        </button>
        {isPdf && (
          <button className="btn ghost sm" onClick={() => setFull((f) => !f)} aria-label="Toàn màn hình">
            {full ? <Minimize2 size={15} /> : <Maximize2 size={15} />}
          </button>
        )}
      </div>
      {isPdf ? (
        <div className="viewer-pages" ref={container} onScroll={onScroll}>
          {error && <div className="notice red">{error}</div>}
          {!doc && !error && <div className="muted">Đang mở slide…</div>}
          {doc &&
            Array.from({ length: doc.numPages }, (_, i) => (
              <canvas key={i} ref={(el) => el && (canvases.current[i] = el)} aria-label={`Trang ${i + 1}`} />
            ))}
          {finished && (
            <div className="toast viewer-toast">
              <CheckCircle2 size={16} /> Bạn đã xem hết slide bài học
            </div>
          )}
        </div>
      ) : (
        <div className="empty">
          <h3>{slide.fileName}</h3>
          <p>Tệp PPTX ({slide.pages ?? 0} trang) không xem trực tiếp được trên trình duyệt. Hãy tải xuống để xem.</p>
          <button
            className="btn primary mt"
            onClick={() => {
              openFile(slide.url, slide.fileName, true);
              onPage?.(slide.pages ?? 1);
            }}
          >
            <Download size={15} /> Tải slide
          </button>
        </div>
      )}
    </div>
  );
}
