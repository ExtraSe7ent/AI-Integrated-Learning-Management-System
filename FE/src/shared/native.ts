import { useEffect } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { App as CapApp } from "@capacitor/app";
import { Browser } from "@capacitor/browser";
import { Capacitor, registerPlugin } from "@capacitor/core";
import { Clipboard } from "@capacitor/clipboard";
import { Directory, Filesystem } from "@capacitor/filesystem";
import { Share } from "@capacitor/share";
import { StatusBar } from "@capacitor/status-bar";

/** Lớp mỏng giữa FE và Android (Capacitor); trên trình duyệt mọi hàm giữ hành vi web cũ. */
export const isNative = () => Capacitor.isNativePlatform();

const Immersive = registerPlugin<{ enter(): Promise<void>; exit(): Promise<void> }>("Immersive");

/** Ẩn/hiện thanh trạng thái và thanh điều hướng của Android (xem slide toàn màn hình thật). Trên web không làm gì. */
export async function setImmersive(on: boolean): Promise<void> {
  if (!isNative()) return;
  try {
    if (on) {
      await StatusBar.setOverlaysWebView({ overlay: true });
      await Immersive.enter();
    } else {
      await Immersive.exit();
      await StatusBar.setOverlaysWebView({ overlay: false });
      await StatusBar.setBackgroundColor({ color: "#a4262c" });
    }
  } catch {
    /* Máy không hỗ trợ: vẫn xem được, chỉ còn thanh hệ thống. */
  }
}

function toBase64(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(reader.error);
    reader.onload = () => resolve(String(reader.result).split(",")[1] ?? "");
    reader.readAsDataURL(blob);
  });
}

/** Lưu tệp và mở: web tải về/mở tab, Android ghi vào bộ nhớ đệm rồi mở hộp chia sẻ (xem, lưu vào Drive/Tệp...). */
export async function saveAndOpen(blob: Blob, fileName: string, download = true): Promise<void> {
  if (!isNative()) {
    const url = URL.createObjectURL(blob);
    if (download) {
      const a = document.createElement("a");
      a.href = url;
      a.download = fileName;
      a.click();
    } else {
      window.open(url, "_blank", "noopener");
    }
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
    return;
  }
  const safe = fileName.replace(/[\/:*?"<>|]/g, "_");
  const path = `vju/${Date.now()}/${safe}`;
  await Filesystem.writeFile({ path, data: await toBase64(blob), directory: Directory.Cache, recursive: true });
  const { uri } = await Filesystem.getUri({ path, directory: Directory.Cache });
  await Share.share({ title: safe, url: uri, dialogTitle: safe });
}

export async function openExternal(url: string): Promise<void> {
  if (isNative()) await Browser.open({ url });
  else window.open(url, "_blank", "noopener");
}

export async function copyText(text: string): Promise<void> {
  if (isNative()) await Clipboard.write({ string: text });
  else await navigator.clipboard?.writeText(text);
}

/** Địa chỉ web dùng cho mã QR/liên kết chia sẻ: trong app là VITE_PUBLIC_WEB_URL, vì origin của WebView là https://localhost. */
export function appOrigin(): string {
  if (isNative()) return (import.meta.env.VITE_PUBLIC_WEB_URL as string | undefined) || window.location.origin;
  return window.location.origin;
}

const backStack: Array<() => void> = [];

/** Đăng ký một lớp (modal, popup) để nút Back của Android đóng nó trước. Trả hàm hủy đăng ký. */
export function registerBackHandler(handler: () => void): () => void {
  backStack.push(handler);
  return () => {
    const i = backStack.lastIndexOf(handler);
    if (i >= 0) backStack.splice(i, 1);
  };
}

/** Hook: cho lớp phủ (modal, drawer, popup) đóng bằng nút Back của Android. */
export function useBackClose(onClose: () => void, active = true) {
  useEffect(() => {
    if (!active) return;
    return registerBackHandler(onClose);
  }, [onClose, active]);
}

/** Đóng lớp trên cùng; true nếu đã xử lý. */
export function handleBack(): boolean {
  const top = backStack[backStack.length - 1];
  if (!top) return false;
  top();
  return true;
}

const ROOTS = /^\/(dang-nhap|sinh-vien\/tong-quan|giang-vien\/tong-quan|truong-nhom-hp\/tong-quan|truong-khoa\/tong-quan|admin\/tai-khoan)?$/;

/** Nút Back của Android: đóng modal → lùi một màn → thoát app ở màn gốc. Cũng đặt màu thanh trạng thái. */
export function useAndroidBack() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  useEffect(() => {
    if (!isNative()) return;
    StatusBar.setBackgroundColor({ color: "#a4262c" }).catch(() => undefined);
  }, []);
  useEffect(() => {
    if (!isNative()) return;
    const sub = CapApp.addListener("backButton", () => {
      if (handleBack()) return;
      if (ROOTS.test(pathname)) CapApp.exitApp();
      else navigate(-1);
    });
    return () => {
      sub.then((s) => s.remove());
    };
  }, [navigate, pathname]);
}
