// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from "vitest";
import { appOrigin, handleBack, isNative, openExternal, registerBackHandler } from "./native";

afterEach(() => vi.restoreAllMocks());

describe("native (chạy trong trình duyệt)", () => {
  it("không phải nền tảng native", () => {
    expect(isNative()).toBe(false);
  });
  it("openExternal mở tab mới với noopener", async () => {
    const open = vi.spyOn(window, "open").mockReturnValue(null);
    await openExternal("https://example.com/a");
    expect(open).toHaveBeenCalledWith("https://example.com/a", "_blank", "noopener");
  });
  it("appOrigin trả origin hiện tại trên web", () => {
    expect(appOrigin()).toBe(window.location.origin);
  });
  it("handleBack đóng lớp trên cùng trước, rồi trả false khi hết", () => {
    const calls: string[] = [];
    const offA = registerBackHandler(() => calls.push("a"));
    const offB = registerBackHandler(() => calls.push("b"));
    expect(handleBack()).toBe(true);
    offB();
    expect(handleBack()).toBe(true);
    offA();
    expect(handleBack()).toBe(false);
    expect(calls).toEqual(["b", "a"]);
  });
});
