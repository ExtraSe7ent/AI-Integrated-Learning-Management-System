/** Ghép địa chỉ BE (bản Android) với đường dẫn; để trống base thì giữ nguyên (bản web dùng proxy/rewrite). */
export function joinBase(base: string | undefined, path: string): string {
  if (!base || /^([a-z][a-z0-9+.-]*:)/i.test(path)) return path;
  return base.replace(/\/+$/, "") + path;
}

const BASE_KEY = "vju-api-base";

/** Địa chỉ BE: người dùng đặt trong app (màn đăng nhập) thì ưu tiên, nếu không dùng VITE_API_BASE. */
export function getApiBase(): string {
  try {
    return localStorage.getItem(BASE_KEY) || import.meta.env.VITE_API_BASE || "";
  } catch {
    return import.meta.env.VITE_API_BASE || "";
  }
}

export function setApiBase(value: string) {
  try {
    const v = value.trim().replace(/\/+$/, "");
    if (v) localStorage.setItem(BASE_KEY, v);
    else localStorage.removeItem(BASE_KEY);
  } catch {
    /* Giữ giá trị mặc định. */
  }
}

export const apiUrl = (path: string) => joinBase(getApiBase(), path);
