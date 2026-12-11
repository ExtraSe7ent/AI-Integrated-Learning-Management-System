import { describe, expect, it } from "vitest";
import { apiUrl, getApiBase, joinBase, setApiBase } from "./base";

describe("joinBase", () => {
  it("giữ nguyên đường dẫn khi chưa cấu hình base (bản web)", () => {
    expect(joinBase("", "/api/x")).toBe("/api/x");
    expect(joinBase(undefined, "/api/x")).toBe("/api/x");
  });
  it("ghép base và bỏ dấu / cuối", () => {
    expect(joinBase("https://h.io/", "/api/x")).toBe("https://h.io/api/x");
    expect(joinBase("http://10.0.2.2:8080", "/api/x?a=1")).toBe("http://10.0.2.2:8080/api/x?a=1");
  });
  it("giữ nguyên URL tuyệt đối và blob/data", () => {
    expect(joinBase("https://h.io", "https://other/y")).toBe("https://other/y");
    expect(joinBase("https://h.io", "blob:abc")).toBe("blob:abc");
  });
});

describe("địa chỉ BE do người dùng đặt", () => {
  it("lưu, ưu tiên hơn mặc định và xóa được", () => {
    const store = new Map<string, string>();
    (globalThis as { localStorage?: unknown }).localStorage = {
      getItem: (k: string) => store.get(k) ?? null,
      setItem: (k: string, v: string) => void store.set(k, v),
      removeItem: (k: string) => void store.delete(k),
    };
    setApiBase(" http://10.0.2.2:8080/ ");
    expect(getApiBase()).toBe("http://10.0.2.2:8080");
    expect(apiUrl("/api/x")).toBe("http://10.0.2.2:8080/api/x");
    setApiBase("");
    expect(getApiBase()).toBe("");
  });
});
