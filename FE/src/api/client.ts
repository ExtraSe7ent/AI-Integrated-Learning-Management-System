const TOKEN_KEY = "vju-token";

export class ApiError extends Error {
  status: number;
  code?: string;
  constructor(status: number, message: string, code?: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export function getToken() {
  try {
    return sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setToken(token: string | null) {
  try {
    if (token) sessionStorage.setItem(TOKEN_KEY, token);
    else sessionStorage.removeItem(TOKEN_KEY);
  } catch {
    /* The session then lasts only until reload. */
  }
}

type Options = { method?: string; body?: unknown; form?: FormData };

/** JSON call to the backend; errors carry the backend's Vietnamese message. */
export async function api<T = unknown>(path: string, options: Options = {}): Promise<T> {
  const token = getToken();
  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (options.body !== undefined) headers["Content-Type"] = "application/json";
  let response: Response;
  try {
    response = await fetch(path, {
      method: options.method ?? (options.body !== undefined || options.form ? "POST" : "GET"),
      headers,
      body: options.form ?? (options.body === undefined ? undefined : JSON.stringify(options.body)),
    });
  } catch {
    throw new ApiError(0, "Không kết nối được máy chủ. Vui lòng thử lại.");
  }
  const text = await response.text();
  if (!response.ok) {
    let message = response.status === 403 ? "Bạn không có quyền thực hiện thao tác này." : "Máy chủ từ chối yêu cầu.";
    let code: string | undefined;
    try {
      const parsed = JSON.parse(text);
      message = parsed.message || message;
      code = parsed.code;
    } catch {
      /* Keep the generic message for non-JSON errors. */
    }
    if (response.status === 401 && token && !path.startsWith("/api/auth/login")) {
      setToken(null);
      window.location.assign("/dang-nhap");
    }
    throw new ApiError(response.status, message, code);
  }
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Downloads a protected file (slide, tài liệu) as a blob, sending the token. */
export async function fetchFile(path: string): Promise<Blob> {
  const token = getToken();
  const response = await fetch(path, { headers: token ? { Authorization: `Bearer ${token}` } : {} });
  if (!response.ok) throw new ApiError(response.status, "Không tải được tệp.");
  return response.blob();
}

export async function openFile(path: string, fileName?: string, download = false) {
  const blob = await fetchFile(path);
  const url = URL.createObjectURL(blob);
  if (download) {
    const a = document.createElement("a");
    a.href = url;
    a.download = fileName ?? "tep";
    a.click();
  } else {
    window.open(url, "_blank", "noopener");
  }
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}
