// Rà tràn ngang của mọi màn hình theo từng vai trò, chạy ngay trong WebView của app đang mở trên emulator/máy thật.
// Cách dùng: adb forward tcp:9333 localabstract:webview_devtools_remote_<pid>  rồi  node scripts/mobile-overflow-check.mjs [http://10.0.2.2:8081]
// Kết thúc mã 1 nếu còn màn nào rộng hơn khung hình.
const API = process.argv[2] ?? "http://10.0.2.2:8081";
const list = await (await fetch("http://localhost:9333/json")).json();
const ws = new WebSocket(list.find((t) => t.type === "page").webSocketDebuggerUrl);
await new Promise((r) => (ws.onopen = r));
let seq = 0;
const pending = new Map();
ws.onmessage = (m) => {
  const d = JSON.parse(m.data);
  if (d.id && pending.has(d.id)) pending.get(d.id)(d);
};
const send = (method, params = {}) => new Promise((res) => { const id = ++seq; pending.set(id, res); ws.send(JSON.stringify({ id, method, params })); });
const evalJs = async (expression) => {
  const r = await send("Runtime.evaluate", { expression, awaitPromise: true, returnByValue: true });
  if (r.result?.exceptionDetails) throw new Error(JSON.stringify(r.result.exceptionDetails.exception?.description ?? r.result.exceptionDetails));
  return r.result?.result?.value;
};
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const AUDIT = `async (routes) => {
  const out = [];
  for (const path of routes) {
    history.pushState({}, '', path); dispatchEvent(new PopStateEvent('popstate'));
    await new Promise((s) => setTimeout(s, 1800));
    const w = document.documentElement.clientWidth; const bad = [];
    document.querySelectorAll('main *, header *').forEach((e) => {
      const b = e.getBoundingClientRect();
      if (b.right > w + 1 && b.width > 0) {
        let p = e.parentElement, scroll = false;
        while (p && p !== document.body) { const o = getComputedStyle(p).overflowX; if (o === 'auto' || o === 'scroll' || o === 'hidden') { scroll = true; break; } p = p.parentElement; }
        if (!scroll) bad.push(e.tagName.toLowerCase() + '.' + String(e.className || '').split(' ')[0] + '@' + Math.round(b.right));
      }
    });
    out.push({ path: path.replace(/[0-9a-f]{8}-[0-9a-f-]{27}/g, 'ID'), sw: document.documentElement.scrollWidth, w, bad: [...new Set(bad)].slice(0, 5), ok: document.documentElement.scrollWidth <= w + 1 });
  }
  return out;
}`;

const ROLES = [
  { user: "23110149", home: "/sinh-vien/tong-quan", routes: (c) => ["/sinh-vien/tong-quan", "/sinh-vien/khoa-hoc", `/sinh-vien/khoa-hoc/${c}`, `/sinh-vien/khoa-hoc/${c}?muc=PRE`, "/sinh-vien/lop-truc-tiep", "/sinh-vien/ket-qua", "/sinh-vien/tro-ly-ai", "/sinh-vien/luyen-tap", "/sinh-vien/ho-so"] },
  { user: "GV001", home: "/giang-vien/tong-quan", routes: (c, ids) => ["/giang-vien/tong-quan", "/giang-vien/khoa-hoc", `/giang-vien/khoa-hoc/${c}`, `/giang-vien/khoa-hoc/${c}/gop-y`, "/giang-vien/lop-truc-tiep", "/giang-vien/lop-truc-tiep/tao", `/giang-vien/lop-truc-tiep/${ids.session}`, `/giang-vien/lop-truc-tiep/${ids.session}/ket-qua`, "/giang-vien/theo-doi", "/giang-vien/phuc-khao", `/giang-vien/phuc-khao/${ids.appeal}`, "/giang-vien/tro-ly-ai", "/giang-vien/cham-nhap", "/giang-vien/phan-tich", "/giang-vien/ket-noi-ai", "/giang-vien/ho-so"] },
  { user: "TN001", home: "/truong-nhom-hp/tong-quan", routes: (c) => ["/truong-nhom-hp/tong-quan", "/truong-nhom-hp/chuan-hoa", `/truong-nhom-hp/chuan-hoa/${c}`, "/truong-nhom-hp/ket-noi-ai", "/truong-nhom-hp/ho-so"] },
  { user: "TK001", home: "/truong-khoa/tong-quan", routes: (c) => ["/truong-khoa/tong-quan", "/truong-khoa/hoc-phan", "/truong-khoa/hoc-phan/tao", `/truong-khoa/hoc-phan/${c}`, "/truong-khoa/ho-so"] },
  { user: "ADMIN", home: "/admin/tai-khoan", routes: () => ["/admin/tai-khoan", "/admin/nhac-han", "/admin/nhac-han/nhat-ky", "/admin/ho-so"] },
];

let failed = 0;
for (const role of ROLES) {
  const info = await evalJs(`(async () => {
    const H0 = { 'Content-Type': 'application/json' };
    const r = await fetch('${API}/api/auth/login', { method: 'POST', headers: H0, body: JSON.stringify({ username: '${role.user}', password: '12345678' }) }).then((x) => x.json());
    localStorage.setItem('vju-token', r.token);
    const H = { Authorization: 'Bearer ' + r.token };
    const get = (p) => fetch('${API}' + p, { headers: H }).then((x) => x.ok ? x.json() : []).catch(() => []);
    const courses = await get('/api/' + ('${role.user}' === 'GV001' ? 'lecturer' : '${role.user}' === 'TN001' ? 'leader' : '${role.user}' === 'TK001' ? 'dean' : 'student') + '/courses');
    const c = (courses.find ? courses.find((x) => x.code === 'CSE301') : null) || (courses[0] || {});
    const sessions = await get('/api/live/sessions'); const appeals = await get('/api/lecturer/appeals');
    return { course: c.id, session: sessions[0]?.id, appeal: appeals[0]?.id };
  })()`);
  await send("Page.reload");
  await sleep(4000);
  const rows = await evalJs(`(${AUDIT})(${JSON.stringify(role.routes(info.course, info))})`);
  console.log(`\n== ${role.user}`);
  for (const r of rows) {
    if (!r.ok) failed++;
    console.log(`${r.ok ? "OK  " : "FAIL"} ${r.path}  sw=${r.sw}/${r.w}${r.bad.length ? "  " + r.bad.join(",") : ""}`);
  }
}
ws.close();
console.log(failed ? `\n${failed} màn bị tràn ngang` : "\nTất cả màn hình vừa khung hình");
process.exit(failed ? 1 : 0);
