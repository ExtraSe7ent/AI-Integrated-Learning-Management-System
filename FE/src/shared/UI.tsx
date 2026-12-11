import { useBackClose } from "./native";
import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";
import { CheckCircle2, Inbox, X, AlertCircle } from "lucide-react";

/* ------------------------------------------------------------------ Data loading */

export function useLoad<T>(load: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T | undefined>();
  const [error, setError] = useState<string | undefined>();
  const [loading, setLoading] = useState(true);
  const [version, setVersion] = useState(0);
  useEffect(() => {
    let alive = true;
    setLoading(true);
    load()
      .then((value) => {
        if (alive) {
          setData(value);
          setError(undefined);
        }
      })
      .catch((e: Error) => alive && setError(e.message))
      .finally(() => alive && setLoading(false));
    return () => {
      alive = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, version]);
  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data, setData, error, loading, reload };
}

export function Loading({ error, children }: { error?: string; children?: ReactNode }) {
  if (error) return <div className="notice red">{error}</div>;
  return <div className="spinner">{children ?? "Đang tải…"}</div>;
}

/* ------------------------------------------------------------------ Toasts */

type Toast = { id: number; text: string; error?: boolean };
const ToastContext = createContext<(text: string, error?: boolean) => void>(() => undefined);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const push = useCallback((text: string, error?: boolean) => {
    const id = Date.now() + Math.random();
    setToasts((list) => [...list, { id, text, error }]);
    setTimeout(() => setToasts((list) => list.filter((t) => t.id !== id)), 3800);
  }, []);
  return (
    <ToastContext.Provider value={push}>
      {children}
      <div className="toasts" role="status">
        {toasts.map((t) => (
          <div key={t.id} className={`toast ${t.error ? "error" : ""}`}>
            {t.error ? <AlertCircle size={16} /> : <CheckCircle2 size={16} />}
            {t.text}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export const useToast = () => useContext(ToastContext);

/** Runs an action, shows the backend's message on failure; returns whether it succeeded. */
export function useAction() {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const run = useCallback(
    async <T,>(action: () => Promise<T>, success?: string): Promise<T | undefined> => {
      setBusy(true);
      try {
        const result = await action();
        if (success) toast(success);
        return result;
      } catch (e) {
        toast((e as Error).message, true);
        return undefined;
      } finally {
        setBusy(false);
      }
    },
    [toast],
  );
  return { run, busy };
}

/* ------------------------------------------------------------------ Overlays */

export function Modal({ title, children, onClose, wide }: { title: ReactNode; children: ReactNode; onClose: () => void; wide?: boolean }) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", key);
    return () => {
      window.removeEventListener("keydown", key);
    };
  }, [onClose]);
  useBackClose(onClose);
  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? "wide" : ""}`} role="dialog" aria-modal="true">
        <div className="row between">
          <h2>{title}</h2>
          <button className="btn ghost sm" onClick={onClose} aria-label="Đóng">
            <X size={16} />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

export function Confirm({
  title,
  children,
  confirm,
  cancel = "Hủy",
  danger,
  disabled,
  busy,
  onConfirm,
  onClose,
}: {
  title: ReactNode;
  children?: ReactNode;
  confirm: string;
  cancel?: string;
  danger?: boolean;
  disabled?: boolean;
  busy?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}) {
  return (
    <Modal title={title} onClose={onClose}>
      <div className="muted">{children}</div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          {cancel}
        </button>
        <button className={`btn ${danger ? "danger" : "primary"}`} disabled={disabled || busy} onClick={onConfirm}>
          {confirm}
        </button>
      </div>
    </Modal>
  );
}

export function Drawer({
  title,
  children,
  footer,
  onClose,
  wide,
}: {
  title: ReactNode;
  children: ReactNode;
  footer?: ReactNode;
  onClose: () => void;
  wide?: boolean;
}) {
  useBackClose(onClose);
  return (
    <>
      <div className="drawer-overlay" onClick={onClose} />
      <aside className={`drawer ${wide ? "wide" : ""}`} role="dialog" aria-modal="true">
        <header>
          <h2>{title}</h2>
          <button className="row-action" onClick={onClose} aria-label="Đóng">
            <X size={18} />
          </button>
        </header>
        <div className="body">{children}</div>
        {footer && <footer>{footer}</footer>}
      </aside>
    </>
  );
}

/* ------------------------------------------------------------------ Small pieces */

export function Empty({ title, children, icon }: { title: string; children?: ReactNode; icon?: ReactNode }) {
  return (
    <div className="empty">
      {icon ?? <Inbox size={36} />}
      <h3>{title}</h3>
      {children}
    </div>
  );
}

export function Progress({ value, green }: { value: number; green?: boolean }) {
  return (
    <div className={`progress ${green ? "green" : ""}`} role="progressbar" aria-valuenow={value} aria-valuemin={0} aria-valuemax={100}>
      <span style={{ width: `${Math.min(100, Math.max(0, value))}%` }} />
    </div>
  );
}

export function Tabs<K extends string>({
  tabs,
  value,
  onChange,
}: {
  tabs: { key: K; label: ReactNode; count?: number }[];
  value: K;
  onChange: (key: K) => void;
}) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((t) => (
        <button key={t.key} role="tab" className={value === t.key ? "on" : ""} onClick={() => onChange(t.key)}>
          {t.label}
          {t.count !== undefined && <span className="num">{t.count}</span>}
        </button>
      ))}
    </div>
  );
}

export function Pager({ page, totalPages, onChange, summary }: { page: number; totalPages: number; onChange: (p: number) => void; summary: ReactNode }) {
  return (
    <div className="pager">
      <span>{summary}</span>
      {totalPages > 1 && (
        <div className="pages">
          <button disabled={page === 0} onClick={() => onChange(page - 1)} aria-label="Trang trước">
            ‹
          </button>
          {Array.from({ length: totalPages }, (_, i) => (
            <button key={i} className={i === page ? "on" : ""} onClick={() => onChange(i)}>
              {i + 1}
            </button>
          ))}
          <button disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)} aria-label="Trang sau">
            ›
          </button>
        </div>
      )}
    </div>
  );
}

export function Field({ label, hint, error, children }: { label: ReactNode; hint?: ReactNode; error?: string; children: ReactNode }) {
  return (
    <div className="field">
      <label>{label}</label>
      {children}
      {error ? <span className="error">{error}</span> : hint ? <span className="hint">{hint}</span> : null}
    </div>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const map: Record<string, [string, string]> = {
    PUBLISHED: ["Đã công bố", "green"],
    DRAFT: ["Nháp", ""],
    ONGOING: ["Đang diễn ra", "green"],
    FINISHED: ["Đã kết thúc", ""],
    WAITING: ["Chưa bắt đầu", "amber"],
    RUNNING: ["Đang diễn ra", "green"],
    ENDED: ["Đã kết thúc", ""],
    PENDING: ["Chờ xử lý", "amber"],
    RESPONDED: ["Đã phản hồi", "green"],
  };
  const [label, tone] = map[status] ?? [status, ""];
  return <span className={`badge dot ${tone}`}>{label}</span>;
}
