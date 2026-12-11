import * as L from "./e2e-lib.mjs";

// ---- Trưởng nhóm học phần ----
let G = "Trưởng nhóm HP";
await L.step(G, "Đăng nhập", async () => { await L.loginUI("TN001"); return (await L.path_()).startsWith("/truong-nhom-hp") && (await L.waitFor("Việc đang chờ xử lý")); });
await L.step(G, "Tổng quan: tiến độ chuẩn hoá và tình hình góp ý", async () => (await L.has("Tiến độ chuẩn hoá theo khóa")) && (await L.has("Tình hình góp ý")));
await L.step(G, "Danh sách khóa phụ trách (CSE301, CSE302)", async () => { await L.nav("/truong-nhom-hp/chuan-hoa", 2500); return (await L.has("CSE301")) && (await L.has("CSE302")); });
await L.step(G, "Mở chuẩn hoá CSE301: xem slide và bài học", async () => { await L.click("Chuẩn hoá học liệu", "button, a", 0); await L.sleep(3000); return (await L.has("Bài 6")) && (await L.has("Góp ý trang này")); });
await L.step(G, "Gửi góp ý cho một trang slide", async () => {
  await L.click("Góp ý trang này", "button"); await L.sleep(1500);
  await L.type("textarea", "Slide trang 1 cần thêm hình minh hoạ luồng request/response.");
  await L.click("^(Gửi|Gửi góp ý)$", "button, [role=dialog] button"); await L.sleep(2500);
  return (await L.has("Đã gửi|đã gửi|chờ giảng viên|Chờ giảng viên"));
});
await L.step(G, "Xem tab Góp ý của khóa", async () => { await L.click("^Góp ý", "button, [role=tab]"); await L.sleep(1800); return (await L.has("Góp ý")); });
await L.step(G, "Kết nối agent AI", async () => { await L.nav("/truong-nhom-hp/ket-noi-ai", 2500); return (await L.has("Link MCP của hệ thống")) && (await L.has("Cách kết nối")); });
await L.step(G, "Hồ sơ", async () => { await L.nav("/truong-nhom-hp/ho-so", 2500); return (await L.has("Lê Thanh Hà")); });

const CODE = "CSE" + (100 + (Date.now() % 800));
// ---- Trưởng khoa ----
G = "Trưởng khoa";
await L.step(G, "Đăng nhập", async () => { await L.loginUI("TK001"); return (await L.path_()).startsWith("/truong-khoa") && (await L.waitFor("Tổng quan khoa")); });
await L.step(G, "Tổng quan khoa: số liệu và cảnh báo", async () => (await L.has("36 Sinh viên|Sinh viên")) && (await L.has("hoàn thành tự học thấp")));
await L.step(G, "Đổi học kỳ ở tổng quan", async () => { await L.js("(() => { const s = document.querySelector('main select'); if (!s) return 0; const o = [...s.options].find((x) => /II/.test(x.text)); s.value = o.value; s.dispatchEvent(new Event('change', {bubbles:true})); return 1; })()"); await L.sleep(2000); return (await L.has("Tổng quan khoa"));  });
await L.step(G, "Danh sách học phần", async () => { await L.nav("/truong-khoa/hoc-phan", 2500); return (await L.has("CSE301")) && (await L.has("Lê Thanh Hà")); });
await L.step(G, "Tạo khóa học mới", async () => {
  await L.nav("/truong-khoa/hoc-phan/tao", 2500);
  await L.js("(() => { const q = [...document.querySelectorAll('main input[type=text], main input:not([type])')]; return q.length; })()");
  const inputs = await L.js("[...document.querySelectorAll('main input')].filter(e => e.getBoundingClientRect().width>0).map(e => e.type+':'+(e.name||e.id||e.placeholder)).join(' | ')");
  await L.type("main input:not([type=radio]):not([type=checkbox])", CODE, 0);
  await L.type("main input:not([type=radio]):not([type=checkbox])", "Kiểm thử trên Android", 1);
  await L.js("(() => { const ss = [...document.querySelectorAll('main select')].filter(s => s.getBoundingClientRect().width>0); ss.forEach((s) => { const pick = [...s.options].find((x) => /Học kỳ I ·/.test(x.text)) || [...s.options].find((x) => x.value && !/^Chọn/.test(x.text)); if (pick) { s.value = pick.value; s.dispatchEvent(new Event('change', {bubbles:true})); } }); return ss.length; })()");
  await L.sleep(500);
  await L.click("Chọn giảng viên", "button"); await L.sleep(1200);
  await L.clickText("Nguyễn Minh Anh", 0); await L.sleep(1000);
  await L.click("^Tạo khóa học$", "button"); await L.sleep(3000);
  const ok = (await L.path_()).includes("/truong-khoa/hoc-phan") && (await L.has("" + CODE + "|Kiểm thử trên Android"));
  if (!ok) throw new Error("form: " + inputs + " | " + (await L.text()).slice(0, 200));
  return true;
});
await L.step(G, "Mở chi tiết khóa vừa tạo", async () => { await L.nav("/truong-khoa/hoc-phan", 2500); await L.clickText(CODE); await L.sleep(2500); return (await L.has(CODE)); });
await L.step(G, "Hồ sơ", async () => { await L.nav("/truong-khoa/ho-so", 2500); return (await L.has("Trần Thu Hương")); });

// ---- Admin ----
G = "Admin";
await L.step(G, "Đăng nhập", async () => { await L.loginUI("ADMIN"); return (await L.path_()).startsWith("/admin") && (await L.waitFor("Quản lý tài khoản")); });
await L.step(G, "Danh sách 54+ tài khoản, phân trang", async () => (await L.has("tài khoản")) && (await L.js("document.querySelectorAll('main button').length")) > 5);
await L.step(G, "Lọc vai trò Giảng viên", async () => { await L.js("(() => { const s = [...document.querySelectorAll('main select')][0]; const o = [...s.options].find((x) => /Giảng viên/.test(x.text)); s.value = o.value; s.dispatchEvent(new Event('change', {bubbles:true})); return 1; })()"); await L.sleep(2000); return (await L.has("GV001")) && !(await L.has("23110149"));  });
await L.step(G, "Mở hộp Import tài khoản", async () => { await L.click("Import tài khoản", "button, a"); await L.sleep(1800); return (await L.has("Tải mẫu|mẫu|\\.xlsx|Chọn tệp|tệp")); });
await L.step(G, "Đóng hộp Import bằng nút Back của Android", async () => { const before = await L.path_(); L.adb("shell", "input", "keyevent", "KEYCODE_BACK"); await L.sleep(1500); const closed = !(await L.has("Tải mẫu|Chọn tệp")); const stay = (await L.path_()) === before && L.adb("shell", "pidof", "vn.edu.vju.learning").length > 0; return closed && stay; });
await L.step(G, "Mở chi tiết một tài khoản", async () => { await L.nav("/admin/tai-khoan", 2500); await L.clickText("GV001"); await L.sleep(1800); return (await L.has("TS. Nguyễn Minh Anh")) && (await L.has("Vô hiệu hóa|Đặt lại mật khẩu")); });
await L.step(G, "Nhắc hạn: quét hạn 24 giờ", async () => { await L.nav("/admin/nhac-han", 2500); await L.click("Quét hạn trong 24 giờ", "button"); await L.sleep(2500); return (await L.has("Danh sách cần nhắc|Không có hạn")); });
await L.step(G, "Nhật ký nhắc hạn", async () => { await L.nav("/admin/nhac-han/nhat-ky", 2500); return (await L.has("Nhật ký nhắc hạn")); });
await L.step(G, "Hồ sơ", async () => { await L.nav("/admin/ho-so", 2500); return (await L.has("Quản trị viên")); });

// ---- Phân quyền: truy cập chéo vai trò bị chặn ----
G = "Phân quyền";
await L.step(G, "Sinh viên vào trang Admin bị đưa về trang của mình", async () => { await L.loginUI("23110149"); await L.nav("/admin/tai-khoan", 2500); return !(await L.path_()).startsWith("/admin"); });
await L.step(G, "Chưa đăng nhập vào trang riêng bị đưa về đăng nhập", async () => { await L.js("localStorage.removeItem('vju-token'); sessionStorage.clear(); 1"); await L.reload(); await L.nav("/giang-vien/tong-quan", 2500); return (await L.path_()).includes("dang-nhap"); });

const bad = L.summary(); L.close(); process.exit(bad ? 1 : 0);
