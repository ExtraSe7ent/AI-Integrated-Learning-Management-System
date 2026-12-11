// Thư viện test đầu-cuối chạy trong WebView của app Android qua Chrome DevTools Protocol.
// Cần: adb forward tcp:9333 localabstract:webview_devtools_remote_<pid>, BE demo ở API (mặc định http://10.0.2.2:8081 nhìn từ app).
import { execFileSync } from "node:child_process";
import { mkdirSync, writeFileSync } from "node:fs";
import path from "node:path";

export const API = process.env.E2E_API ?? "http://10.0.2.2:8081";
export const HOST_API = process.env.E2E_HOST_API ?? "http://127.0.0.1:8081";
const ADB = path.join(process.env.ANDROID_HOME ?? path.join(process.env.LOCALAPPDATA ?? "", "Android/Sdk"), "platform-tools", process.platform === "win32" ? "adb.exe" : "adb");
const OUT = process.env.E2E_OUT ?? "e2e-shots";
mkdirSync(OUT, { recursive: true });

const list = await (await fetch("http://localhost:9333/json")).json();
const ws = new WebSocket(list.find((t) => t.type === "page").webSocketDebuggerUrl);
await new Promise((r) => (ws.onopen = r));
let seq = 0;
const pending = new Map();
ws.onmessage = (m) => { const d = JSON.parse(m.data); if (d.id && pending.has(d.id)) pending.get(d.id)(d); };
const send = (method, params = {}) => new Promise((res) => { const id = ++seq; pending.set(id, res); ws.send(JSON.stringify({ id, method, params })); });
export const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
export const adb = (...a) => execFileSync(ADB, a, { maxBuffer: 1 << 26 });

export async function js(expression) {
  const r = await send("Runtime.evaluate", { expression, awaitPromise: true, returnByValue: true });
  if (r.result?.exceptionDetails) throw new Error(String(r.result.exceptionDetails.exception?.description ?? "js error").split("\n")[0]);
  return r.result?.result?.value;
}
export const reload = async () => { await send("Page.reload"); await sleep(3500); };

export async function shot(name) {
  try { writeFileSync(path.join(OUT, name + ".png"), adb("exec-out", "screencap", "-p")); } catch { /* bỏ qua */ }
}

// ---- thao tác trên trang ----
const HELPERS = `(() => {
  const vis = (e) => { const r = e.getBoundingClientRect(); const s = getComputedStyle(e); return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none'; };
  const norm = (s) => (s || '').replace(/\\s+/g, ' ').trim();
  window.__q = {
    find: (re, sel) => [...document.querySelectorAll(sel || 'button, a, [role=button], [role=tab], label, summary')].filter(vis).filter((e) => { const r = new RegExp(re, 'i'); return r.test(norm(e.innerText)) || r.test(e.getAttribute('aria-label') || ''); }),
    text: () => norm((document.querySelector('main') || document.body).innerText),
    all: () => norm(document.body.innerText),
  };
})()`;
export const ready = () => js(HELPERS);
export const text = async () => { await ready(); return js("__q.text()"); };
export const bodyText = async () => { await ready(); return js("__q.all()"); };
export const has = async (re) => new RegExp(re, "i").test(await bodyText());
export async function waitFor(re, ms = 8000) { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await has(re)) return true; await sleep(300); } return false; }
export async function click(re, sel, nth = 0) {
  await ready();
  const r = await js(`(() => { const l = __q.find(${JSON.stringify(re)}, ${JSON.stringify(sel ?? null)}); const e = l[${nth}]; if (!e) return 'none:' + l.length; e.scrollIntoView({block:'center'}); e.click(); return 'ok'; })()`);
  if (r !== "ok") throw new Error(`không thấy nút/liên kết "${re}" (${r})`);
  await sleep(700);
}
export async function nav(p, wait = 1500) {
  await js(`history.pushState({}, '', ${JSON.stringify(p)}); dispatchEvent(new PopStateEvent('popstate')); 1`);
  await sleep(wait);
}
export async function type(sel, value, nth = 0) {
  const r = await js(`(() => { const e = [...document.querySelectorAll(${JSON.stringify(sel)})].filter((x) => x.getBoundingClientRect().width > 0)[${nth}]; if (!e) return 'none'; e.focus(); const proto = e.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype; Object.getOwnPropertyDescriptor(proto, 'value').set.call(e, ${JSON.stringify(value)}); e.dispatchEvent(new Event('input', {bubbles:true})); e.dispatchEvent(new Event('change', {bubbles:true})); return 'ok'; })()`);
  if (r !== "ok") throw new Error(`không thấy ô nhập "${sel}"`);
  await sleep(300);
}
export const path_ = () => js("location.pathname + location.search");

// ---- API (chạy bằng fetch của máy chạy test, không phải của app) ----
const tokens = {};
export async function apiAs(user, method, p, body) {
  if (!tokens[user]) {
    const r = await fetch(HOST_API + "/api/auth/login", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ username: user, password: "12345678" }) });
    tokens[user] = (await r.json()).token;
  }
  const r = await fetch(HOST_API + p, { method, headers: { Authorization: "Bearer " + tokens[user], ...(body ? { "Content-Type": "application/json" } : {}) }, body: body ? JSON.stringify(body) : undefined });
  const t = await r.text();
  return { status: r.status, data: t ? JSON.parse(t) : undefined };
}

// ---- đăng nhập bằng chính màn hình đăng nhập của app ----
export async function loginUI(user, pass = "12345678") {
  await js("localStorage.removeItem('vju-token'); 1");
  await reload();
  await nav("/dang-nhap", 1200);
  await ready();
  await type("#login-username", user);
  await type("#login-password", pass);
  await click("^Đăng nhập$", "button");
  await sleep(2500);
}

// ---- khung chạy bước ----
export const results = [];
export async function step(group, name, fn) {
  const id = String(results.length + 1).padStart(3, "0");
  let ok = false, note = "";
  try { const r = await fn(); ok = r !== false; if (typeof r === "string") note = r; } catch (e) { note = e.message; }
  await shot(`${id}-${group}-${name}`.replace(/[^\w\-À-ỹ]+/g, "_"));
  results.push({ id, group, name, ok, note });
  console.log(`${ok ? "PASS" : "FAIL"} [${group}] ${name}${note ? "  → " + note : ""}`);
  return ok;
}
export function summary() {
  const fail = results.filter((r) => !r.ok);
  console.log(`\nTổng: ${results.length} bước, ${results.length - fail.length} đạt, ${fail.length} lỗi`);
  fail.forEach((f) => console.log(` - [${f.group}] ${f.name}: ${f.note}`));
  return fail.length;
}
export const close = () => ws.close();

// Bấm phần tử nhỏ nhất (lá) chứa chữ khớp; leo lên nút/liên kết/hàng gần nhất nếu có.
export async function clickText(re, nth = 0) {
  const r = await js(`(() => { const rx = new RegExp(${JSON.stringify(re)}, 'i'); const l = [...document.querySelectorAll('body *')].filter((x) => x.children.length === 0 && rx.test(x.textContent) && x.getBoundingClientRect().width > 0); const e = l[${nth}]; if (!e) return 'none'; e.scrollIntoView({block:'center'}); (e.closest('button,a,[role=button],tr') || e).click(); return 'ok'; })()`);
  if (r !== "ok") throw new Error(`không thấy chữ "${re}"`);
  await sleep(900);
}

// Đóng hộp chia sẻ của Android nếu đang hiện (ChooserActivity), rồi chắc chắn app ở phía trước.
export async function dismissChooser() {
  for (let i = 0; i < 4; i++) {
    const top = adb("shell", "dumpsys", "activity", "activities").toString().match(/topResumedActivity=.*/)?.[0] ?? "";
    if (!/Chooser|Resolver/i.test(top)) return top.includes("vn.edu.vju.learning");
    adb("shell", "input", "keyevent", "KEYCODE_BACK"); await sleep(900);
  }
  return false;
}
export const sharing = () => /Chooser|Resolver/i.test(adb("shell", "dumpsys", "activity", "activities").toString().match(/topResumedActivity=.*/)?.[0] ?? "");

// Chụp cả trang cuộn (không chỉ khung nhìn) bằng CDP.
export async function fullShot(file) {
  const m = await send("Page.getLayoutMetrics");
  const h = Math.min(Math.ceil(m.result.cssContentSize.height), 6000), w = Math.ceil(m.result.cssContentSize.width);
  const r = await send("Page.captureScreenshot", { format: "png", captureBeyondViewport: true, clip: { x: 0, y: 0, width: w, height: h, scale: 1 } });
  writeFileSync(file, Buffer.from(r.result.data, "base64"));
}
