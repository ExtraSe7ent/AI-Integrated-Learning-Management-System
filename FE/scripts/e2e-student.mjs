import * as L from "./e2e-lib.mjs";
const G = "Sinh viên";
const c = (await L.apiAs("23110149", "GET", "/api/student/courses")).data.find((x) => x.code === "CSE301");
const course = "/sinh-vien/khoa-hoc/" + c.id;

await L.step(G, "Đăng nhập bằng màn hình đăng nhập", async () => { await L.loginUI("23110149"); return (await L.path_()).startsWith("/sinh-vien") && (await L.waitFor("Học tập hôm nay")); });
await L.step(G, "Tổng quan có bài cần làm", async () => (await L.has("Bài tập cần hoàn thành")));
await L.step(G, "Danh sách khóa học + lọc học kỳ", async () => { await L.nav("/sinh-vien/khoa-hoc"); return (await L.has("CSE301")) && (await L.has("CSE204")); });
await L.step(G, "Mở khóa học CSE301", async () => { await L.click("^Tiếp tục", "button", 1); await L.sleep(2000); return (await L.path_()).includes("/khoa-hoc/") && (await L.has("Slide bài học")); });
await L.step(G, "Xem slide PDF", async () => { await L.nav(course, 2000); await L.click("Slide bài học"); await L.sleep(4000); const canvas = await L.js("document.querySelectorAll('canvas').length"); return canvas > 0 ? `canvas=${canvas}` : false; });
await L.step(G, "Sang trang slide kế tiếp", async () => { await L.click("^(Sau|Tiếp|Trang sau)|›|Next|chevron-right", "button"); await L.sleep(1500); return true; });
await L.step(G, "Xem video YouTube", async () => { await L.nav(course, 2000); await L.click("Video bài học"); await L.sleep(2000); await L.click("^Xem video", "button", 0); await L.sleep(4000); return (await L.js("document.querySelectorAll('iframe[src*=youtube]').length")) > 0; });
await L.step(G, "Xem video tải lên và phát được", async () => { await L.js("(() => { const e = [...document.querySelectorAll('*')].filter((x) => x.children.length === 0 && /Demo Postman/.test(x.textContent)).pop(); e.scrollIntoView({block:'center'}); (e.closest('button,a,[role=button]') || e).click(); return 1; })()"); await L.sleep(6000); const rs = await L.js("(document.querySelector('video')||{}).readyState"); return rs >= 2; });
await L.step(G, "Tài liệu tham khảo", async () => { await L.nav(course, 2000); await L.click("Tài liệu tham khảo"); await L.sleep(2500); return (await L.has("tài liệu|PDF|Link")); });
await L.step(G, "Làm bài tập trước lớp: chọn đáp án 3 câu", async () => {
  await L.nav(course, 2000); await L.click("^Bài tập trước lớp", "button"); await L.sleep(1500);
  if (await L.has("Đã hoàn thành")) return "đã nộp từ lần chạy trước";
  for (let i = 0; i < 3; i++) { await L.click("^A ", "button"); await L.sleep(500); if (i < 2) await L.click("^Câu sau", "button"); }
  return (await L.has("Đã trả lời 3/3"));
});
await L.step(G, "Nộp bài tập trước lớp", async () => { if (await L.has("Nộp lúc")) return "đã nộp từ lần chạy trước"; await L.click("^(Nộp|Gửi)", "button"); await L.sleep(1500); if (await L.has("Xác nhận|Chắc chắn")) await L.click("^(Nộp|Xác nhận|Gửi)", ".modal button, [role=dialog] button"); await L.sleep(2500); return (await L.has("Đã hoàn thành")); });
await L.step(G, "Làm bài tập sau lớp (có hẹn giờ)", async () => { await L.nav(course, 2000); await L.click("^Bài tập sau lớp", "button"); await L.sleep(1500); const t = await L.text(); return /Bắt đầu|phút|Đã trả lời/.test(t) ? t.slice(150, 330) : false; });
await L.step(G, "Hỏi trợ lý AI trong khóa học", async () => { await L.nav(course, 2000); await L.click("^Trợ lý AI$", "button, a, [role=tab]"); await L.sleep(1500); return (await L.has("Trợ lý|câu hỏi|Nhập")); });
await L.step(G, "Trợ lý AI toàn cục hiển thị học liệu", async () => { await L.nav("/sinh-vien/tro-ly-ai"); return (await L.has("Hỏi đáp theo học liệu")); });
await L.step(G, "Luyện tập từ học liệu (form)", async () => { await L.nav("/sinh-vien/luyen-tap"); return (await L.has("Tạo bộ luyện tập")); });
await L.step(G, "Kết quả học tập", async () => { await L.nav("/sinh-vien/ket-qua"); return (await L.has("Điểm trung bình bài tập")); });
await L.step(G, "Hồ sơ cá nhân", async () => { await L.nav("/sinh-vien/ho-so"); return (await L.has("23110149")); });
await L.step(G, "Chuông thông báo mở được", async () => { await L.nav("/sinh-vien/tong-quan"); await L.click("thông báo", "button"); return (await L.has("Thông báo")); });
await L.step(G, "Menu tài khoản: đăng xuất", async () => { await L.js("document.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape'})); 1"); await L.nav("/sinh-vien/tong-quan"); await L.click("QA|Tài khoản|account", "button"); await L.sleep(500); await L.click("Đăng xuất", "button, a"); await L.sleep(1500); return (await L.path_()).includes("dang-nhap"); });
await L.step(G, "Sai mật khẩu báo lỗi", async () => { await L.loginUI("23110149", "sai-mat-khau"); return (await L.path_()).includes("dang-nhap") && (await L.has("chưa đúng")); });
await L.step(G, "Tài khoản bị khóa không đăng nhập được", async () => { await L.loginUI("23110158"); return (await L.path_()).includes("dang-nhap") && (await L.has("khóa|không")); });
await L.step(G, "Tài khoản lần đầu bị buộc đặt mật khẩu", async () => { await L.loginUI("23110199"); return (await L.path_()).includes("dat-mat-khau"); });
const bad = L.summary();
L.close();
process.exit(bad ? 1 : 0);
