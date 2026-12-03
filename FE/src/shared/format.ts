/** Formatting used on every screen: Vietnamese decimal comma, dd/MM dates, 24-hour clock. */

export function num(value?: number | null, digits = 2): string {
  if (value === undefined || value === null || Number.isNaN(value)) return "–";
  return value.toLocaleString("vi-VN", { maximumFractionDigits: digits });
}

export function score(value?: number | null, max?: number | null): string {
  return `${num(value)} / ${num(max)}`;
}

const pad = (n: number) => String(n).padStart(2, "0");

export function date(iso?: string): string {
  if (!iso) return "–";
  const d = new Date(iso);
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`;
}

export function dayMonth(iso?: string): string {
  if (!iso) return "–";
  const d = new Date(iso);
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}`;
}

export function time(iso?: string): string {
  if (!iso) return "–";
  const d = new Date(iso);
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function dateTime(iso?: string): string {
  if (!iso) return "–";
  return `${time(iso)} · ${date(iso)}`;
}

export function due(iso?: string): string {
  if (!iso) return "Không có hạn";
  return `${time(iso)} · ${dayMonth(iso)}`;
}

/** "Hôm nay, 08:12", "Hôm qua, 14:00" or a date. */
export function lastAccess(iso?: string): string {
  if (!iso) return "Chưa truy cập";
  const d = new Date(iso);
  const today = new Date();
  const yesterday = new Date();
  yesterday.setDate(today.getDate() - 1);
  if (d.toDateString() === today.toDateString()) return `Hôm nay, ${time(iso)}`;
  if (d.toDateString() === yesterday.toDateString()) return `Hôm qua, ${time(iso)}`;
  return dateTime(iso);
}

export function ago(iso?: string): string {
  if (!iso) return "";
  const minutes = Math.round((Date.now() - new Date(iso).getTime()) / 60000);
  if (minutes < 1) return "Vừa xong";
  if (minutes < 60) return `${minutes} phút trước`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} giờ trước`;
  return dateTime(iso);
}

export function bytes(size?: number): string {
  if (!size) return "";
  if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`;
  return `${num(size / 1024 / 1024, 1)} MB`;
}

export function initials(name?: string): string {
  if (!name) return "?";
  const words = name.replace(/^(TS|ThS|PGS|GS)\.\s*/i, "").trim().split(/\s+/);
  const picked = words.length > 1 ? [words[words.length - 2], words[words.length - 1]] : [words[0]];
  return picked.map((w) => w[0]).join("").toUpperCase();
}

export function clock(ms: number): string {
  const total = Math.max(0, Math.ceil(ms / 1000));
  return `${pad(Math.floor(total / 60))}:${pad(total % 60)}`;
}

/** ISO instant to the value of an <input type="datetime-local"> in the browser's zone. */
export function toLocalInput(iso?: string): string {
  if (!iso) return "";
  const d = new Date(iso);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function fromLocalInput(value: string): string | undefined {
  return value ? new Date(value).toISOString() : undefined;
}

export const letters = ["A", "B", "C", "D", "E", "F", "G", "H"];

/** Thời lượng video: 10:24, 1:02:05. */
export function duration(seconds?: number | null): string {
  if (seconds == null || !isFinite(seconds) || seconds < 0) return "--:--";
  const s = Math.floor(seconds);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = String(s % 60).padStart(2, "0");
  return h > 0 ? `${h}:${String(m).padStart(2, "0")}:${sec}` : `${String(m).padStart(2, "0")}:${sec}`;
}
