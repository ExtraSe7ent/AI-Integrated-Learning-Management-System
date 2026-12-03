import { useSyncExternalStore } from "react";
import { lessonApi } from "../api/endpoints";
import type { ReferenceView } from "../api/types";
import { bytes } from "./format";

/**
 * Video đang tải lên (mục 3.11 bước 5 – 6). Giữ ngoài hộp thoại "Thêm video": giảng viên đóng hộp thoại, chuyển tab
 * hay sang bài khác thì video vẫn tiếp tục tải lên. Khi tải xong mà hộp thoại đã đóng, tên hiển thị đã nhập được lưu
 * và danh sách tài liệu được tải lại.
 */
export type VideoUpload = {
  key: string;
  lessonId: string;
  /** Video "Lỗi xử lý" đang được tải lại. */
  referenceId?: string;
  fileName: string;
  size: number;
  loaded: number;
  startedAt: number;
  sentTitle: string;
  title: string;
  status: "uploading" | "done" | "error";
  error?: string;
  result?: ReferenceView;
  /** Hộp thoại "Thêm video" còn mở cho lượt tải này. */
  attached: boolean;
};

export const VIDEO_TYPES = ["mp4", "m4v", "mov", "webm"];
export const VIDEO_MAX_MB = 500;

/** Lý do không nhận tệp video, hoặc undefined khi hợp lệ. */
export function checkVideo(file: File): string | undefined {
  const ext = file.name.split(".").pop()?.toLowerCase() ?? "";
  if (!VIDEO_TYPES.includes(ext)) return "Chỉ nhận video MP4, MOV hoặc WebM.";
  if (file.size > VIDEO_MAX_MB * 1024 * 1024) return `Video vượt quá dung lượng cho phép (tối đa ${VIDEO_MAX_MB} MB).`;
  return undefined;
}

export function isVideoFile(file: File) {
  return VIDEO_TYPES.includes(file.name.split(".").pop()?.toLowerCase() ?? "") || file.type.startsWith("video/");
}

export function defaultTitle(fileName: string) {
  const dot = fileName.lastIndexOf(".");
  return (dot > 0 ? fileName.slice(0, dot) : fileName).replace(/[_]+/g, " ").trim();
}

let uploads: VideoUpload[] = [];
const aborts = new Map<string, () => void>();
const listeners = new Set<() => void>();
const finished = new Set<(lessonId: string) => void>();

function emit() {
  uploads = [...uploads];
  listeners.forEach((l) => l());
}

function patch(key: string, change: Partial<VideoUpload>) {
  uploads = uploads.map((u) => (u.key === key ? { ...u, ...change } : u));
  listeners.forEach((l) => l());
}

function get(key: string) {
  return uploads.find((u) => u.key === key);
}

export function remove(key: string) {
  uploads = uploads.filter((u) => u.key !== key);
  aborts.delete(key);
  emit();
}

/** Hộp thoại đóng khi video tải xong: lưu tên hiển thị đã sửa rồi báo danh sách tải lại. */
async function settle(key: string) {
  const u = get(key);
  if (!u || u.attached || u.status !== "done" || !u.result) return;
  if (u.title.trim() && u.title.trim() !== u.sentTitle && !u.referenceId) {
    await lessonApi.updateReference(u.result.id, u.title.trim()).catch(() => undefined);
  }
  remove(key);
  finished.forEach((f) => f(u.lessonId));
}

export function startUpload(lessonId: string, file: File, title: string, referenceId?: string): string {
  const key = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  uploads = [
    ...uploads,
    {
      key,
      lessonId,
      referenceId,
      fileName: file.name,
      size: file.size,
      loaded: 0,
      startedAt: Date.now(),
      sentTitle: title,
      title,
      status: "uploading",
      attached: !referenceId,
    },
  ];
  emit();
  const progress = (loaded: number) => patch(key, { loaded });
  const request = referenceId
    ? lessonApi.reuploadVideo(referenceId, file, progress)
    : lessonApi.uploadVideo(lessonId, file, title, progress);
  aborts.set(key, request.abort);
  request.promise
    .then((result) => {
      patch(key, { status: "done", loaded: file.size, result });
      settle(key);
    })
    .catch((e: { message?: string; code?: string }) => {
      if (e.code === "ABORTED") remove(key);
      else patch(key, { status: "error", error: e.message ?? "Tải lên không thành công." });
    });
  return key;
}

export function setTitle(key: string, title: string) {
  patch(key, { title });
}

/** Đóng hộp thoại nhưng để video tải tiếp. */
export function detach(key: string) {
  patch(key, { attached: false });
  settle(key);
}

/** "Hủy tải". */
export function cancel(key: string) {
  aborts.get(key)?.();
  remove(key);
}

export function onUploadFinished(listener: (lessonId: string) => void) {
  finished.add(listener);
  return () => {
    finished.delete(listener);
  };
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export function useUploads(): VideoUpload[] {
  return useSyncExternalStore(subscribe, () => uploads);
}

/** "54 MB / 86 MB · còn khoảng 20 giây". */
export function uploadProgressText(u: VideoUpload) {
  const elapsed = (Date.now() - u.startedAt) / 1000;
  const rate = elapsed > 1 && u.loaded > 0 ? u.loaded / elapsed : 0;
  const left = rate > 0 ? (u.size - u.loaded) / rate : undefined;
  const remain =
    left === undefined ? "" : left < 60 ? ` · còn khoảng ${Math.max(1, Math.round(left))} giây` : ` · còn khoảng ${Math.round(left / 60)} phút`;
  return `${u.loaded > 0 ? bytes(u.loaded) : "0 KB"} / ${bytes(u.size)}${u.status === "uploading" ? remain : ""}`;
}

export function percent(u: VideoUpload) {
  return u.size > 0 ? Math.min(100, Math.round((u.loaded / u.size) * 100)) : 0;
}

/** "Thêm video" sau khi tải xong: lưu tên hiển thị nếu đã sửa. */
export async function confirmUpload(key: string) {
  const u = get(key);
  if (!u?.result) return;
  if (u.title.trim() && u.title.trim() !== u.sentTitle) {
    await lessonApi.updateReference(u.result.id, u.title.trim());
  }
  remove(key);
}

/** "Hủy" trong hộp thoại: đang tải thì dừng, đã tải xong thì gỡ video vừa tạo. */
export async function discardUpload(key: string) {
  const u = get(key);
  if (!u) return;
  if (u.status === "uploading") cancel(key);
  else {
    if (u.status === "done" && u.result) await lessonApi.deleteReference(u.result.id).catch(() => undefined);
    remove(key);
  }
}
