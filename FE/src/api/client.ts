import { saveAndOpen } from "../shared/native";
import { apiUrl } from "./base";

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
    return localStorage.getItem(TOKEN_KEY) ?? sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setToken(token: string | null) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else {
      localStorage.removeItem(TOKEN_KEY);
      sessionStorage.removeItem(TOKEN_KEY);
    }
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
    response = await fetch(apiUrl(path), {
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
      window.dispatchEvent(new Event("vju:unauthorized"));
    }
    throw new ApiError(response.status, message, code);
  }
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Downloads a protected file (slide, tài liệu) as a blob, sending the token. */
export async function fetchFile(path: string): Promise<Blob> {
  const token = getToken();
  const response = await fetch(apiUrl(path), { headers: token ? { Authorization: `Bearer ${token}` } : {} });
  if (!response.ok) throw new ApiError(response.status, "Không tải được tệp.");
  return response.blob();
}

export async function openFile(path: string, fileName?: string, download = false) {
  const blob = await fetchFile(path);
  await saveAndOpen(blob, fileName ?? "tep", download);
}

/**
 * Multipart upload with progress (XMLHttpRequest, since fetch has no upload progress). The request keeps going if
 * the dialog that started it is closed; abort() cancels it ("Hủy tải").
 */
export function upload<T>(path: string, form: FormData, onProgress: (loaded: number, total: number) => void) {
  const xhr = new XMLHttpRequest();
  const promise = new Promise<T>((resolve, reject) => {
    xhr.open("POST", apiUrl(path));
    const token = getToken();
    if (token) xhr.setRequestHeader("Authorization", `Bearer ${token}`);
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onProgress(e.loaded, e.total);
    };
    xhr.onload = () => {
      let parsed: { message?: string; code?: string } | undefined;
      try {
        parsed = xhr.responseText ? JSON.parse(xhr.responseText) : undefined;
      } catch {
        parsed = undefined;
      }
      if (xhr.status >= 200 && xhr.status < 300) resolve(parsed as T);
      else
        reject(
          new ApiError(
            xhr.status,
            parsed?.message ?? (xhr.status === 413 ? "Tệp vượt quá dung lượng máy chủ cho phép." : "Máy chủ từ chối yêu cầu."),
            parsed?.code,
          ),
        );
    };
    xhr.onerror = () => reject(new ApiError(0, "Không kết nối được máy chủ. Vui lòng thử lại."));
    xhr.onabort = () => reject(new ApiError(0, "Đã hủy tải lên.", "ABORTED"));
    xhr.send(form);
  });
  return { promise, abort: () => xhr.abort() };
}

/** POST that still goes out while the page is closing (vị trí đang xem video). */
export function sendKeepalive(path: string, body: unknown) {
  const token = getToken();
  try {
    fetch(apiUrl(path), {
      method: "POST",
      keepalive: true,
      headers: { "Content-Type": "application/json", ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: JSON.stringify(body),
    }).catch(() => undefined);
  } catch {
    /* The position is saved again at the next progress tick. */
  }
}
