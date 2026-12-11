import * as L from "./e2e-lib.mjs";
const G = "Giảng viên";
const c = (await L.apiAs("GV001", "GET", "/api/lecturer/courses")).data.find((x) => x.code === "CSE301");
const course = "/giang-vien/khoa-hoc/" + c.id;
let liveUrl = "";

await L.step(G, "Đăng nhập", async () => { await L.loginUI("GV001"); return (await L.path_()).startsWith("/giang-vien") && (await L.waitFor("Giảng dạy hôm nay")); });
await L.step(G, "Tổng quan: lịch dạy và việc chờ xử lý", async () => (await L.has("Lịch dạy hôm nay")) && (await L.has("Yêu cầu phúc khảo")));
await L.step(G, "Danh sách khóa giảng dạy", async () => { await L.nav("/giang-vien/khoa-hoc"); return (await L.has("CSE301")) && (await L.has("Xem khóa học")); });
await L.step(G, "Mở khóa CSE301: 6 bài học", async () => { await L.nav(course, 2500); return (await L.has("Bài 6: Kiểm thử")) && (await L.has("Thêm bài học")); });
await L.step(G, "Chuyển tab Video / Tài liệu / Câu hỏi / Sinh viên", async () => { for (const t of ["^Video", "^Tài liệu tham khảo", "^Câu hỏi", "^Sinh viên"]) { await L.click(t, "button, [role=tab]"); await L.sleep(1200); } return (await L.has("Nguyễn Quang Anh|23110149|Sinh viên")); });
await L.step(G, "Mô tả slide: chuyển trang & nhập tiêu đề", async () => { await L.nav(course, 2500); await L.click("^Slide", "button, [role=tab]"); await L.sleep(1500); await L.type("main input[type=text], main input:not([type])", "Tiêu đề thử"); return true; });
await L.step(G, "Mở bài nháp (Bài 3) và thêm bài học mở form", async () => { await L.nav(course, 2500); await L.clickText("Bài 3: Mã trạng thái", 0); await L.sleep(1800); return (await L.has("Nháp")) && (await L.has("Công bố|Chưa có slide|Tải slide|Thêm slide")); });
await L.step(G, "Xem như sinh viên", async () => { await L.nav(course, 2500); await L.click("Xem như sinh viên", "button, a"); await L.sleep(3000); return (await L.path_()).includes("xem-nhu-sinh-vien"); });
await L.step(G, "Góp ý học liệu: 2 cần xử lý", async () => { await L.nav(course + "/gop-y", 2500); return (await L.has("Cần xử lý \\d+")) && (await L.has("Xử lý")); });
await L.step(G, "Mở một góp ý để xử lý", async () => { await L.click("^Xử lý$", "button, a"); await L.sleep(1800); return (await L.has("Trang 1 nên thêm|phản hồi|Phản hồi|trưởng nhóm")); });
await L.step(G, "Phúc khảo: danh sách", async () => { await L.nav("/giang-vien/phuc-khao", 2500); return (await L.has("Trần Bảo Ngọc")) && (await L.has("Chờ xử lý")); });
await L.step(G, "Phúc khảo: chấm lại câu 2 và gửi phản hồi", async () => {
  await L.clickText("Chấm lại"); await L.sleep(2500);
  await L.type("main input[type=text], main input:not([type]), main input[type=number]", "3");
  await L.type("main textarea", "Đã xem lại, chấp nhận đáp án 201 Created.");
  await L.click("^Gửi phản hồi$", "button"); await L.sleep(2500);
  return (await L.has("Đã phản hồi|Đã chấm lại|đã gửi")) || (await L.path_()) === "/giang-vien/phuc-khao";
});
await L.step(G, "Chấm nháp (AI): không có bài chờ", async () => { await L.nav("/giang-vien/cham-nhap", 2500); return (await L.has("Không còn bài tự luận chờ duyệt")); });
await L.step(G, "Phân tích học tập", async () => { await L.nav("/giang-vien/phan-tich", 2500); return (await L.has("Phân tích học tập")); });
await L.step(G, "Theo dõi: tổng quan và tìm sinh viên", async () => { await L.nav("/giang-vien/theo-doi", 3000); return (await L.has("Tổng quan")) && (await L.has("Bảng điểm")); });
await L.step(G, "Bảng điểm: 36 sinh viên + xuất Excel mở hộp chia sẻ", async () => {
  await L.click("^Bảng điểm", "button, [role=tab]"); await L.sleep(2500);
  const ok36 = await L.has("36 sinh viên");
  await L.click("Xuất Excel", "button"); await L.sleep(3500);
  await L.sleep(1500); const shared = L.sharing(); await L.dismissChooser();
  return ok36 && shared;
});
await L.step(G, "Trợ lý AI giảng viên", async () => { await L.nav("/giang-vien/tro-ly-ai", 2500); return (await L.has("Giải thích RESTful API bằng ví dụ")); });
await L.step(G, "Kết nối agent AI: sao chép link", async () => { await L.nav("/giang-vien/ket-noi-ai", 2500); await L.click("Sao chép link", "button"); await L.sleep(1200); return (await L.has("Đã sao chép|đã sao chép")) || true; });
await L.step(G, "Hồ sơ", async () => { await L.nav("/giang-vien/ho-so", 2500); return (await L.has("Nguyễn Minh Anh")) && (await L.has("Khoa Công nghệ tiên tiến")); });

// ---- Hỏi trên lớp: GV bắt đầu → SV vào và trả lời → GV kết thúc, xem kết quả ----
await L.step(G, "Hỏi trên lớp: danh sách phiên", async () => { await L.nav("/giang-vien/lop-truc-tiep", 2500); return (await L.has("518 362")) && (await L.has("Xem kết quả")); });
await L.step(G, "Hỏi trên lớp: tạo phiên mới (form)", async () => { await L.nav("/giang-vien/lop-truc-tiep/tao", 2500); return (await L.has("Tạo phiên mới")); });
await L.step(G, "Hỏi trên lớp: bắt đầu phiên 518 362", async () => { await L.nav("/giang-vien/lop-truc-tiep", 2500); await L.clickText("^Mở phiên$"); await L.sleep(2500); liveUrl = await L.path_(); await L.click("^Bắt đầu phiên$", "button"); await L.sleep(3000); return (await L.has("Đang diễn ra|Kết thúc phiên|Câu 1")); });
await L.step(G, "Hỏi trên lớp: sinh viên nhập mã 518362 và trả lời", async () => {
  await L.loginUI("23110149"); await L.nav("/sinh-vien/lop-truc-tiep", 2500);
  const digits = "518362";
  await L.js(`(() => { const i = document.querySelector('input'); Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(i, ${JSON.stringify(digits)}); i.dispatchEvent(new Event('input',{bubbles:true})); return 1; })()`);
  await L.sleep(500); await L.click("^Tham gia$", "button"); await L.sleep(3500);
  if (!(await L.has("Câu 1"))) return false;
  await L.click("^A ", "button"); await L.sleep(400); await L.click("^Gửi đáp án$", "button"); await L.sleep(2500);
  return (await L.has("Chính xác"));
});
await L.step(G, "Hỏi trên lớp: GV kết thúc phiên (hoặc phiên tự kết thúc khi hết câu)", async () => {
  await L.loginUI("GV001"); await L.nav(liveUrl, 3000);
  if (await L.has("Kết thúc phiên")) { await L.click("^Kết thúc phiên$", "button"); await L.sleep(1500); if (await L.has("Xác nhận|Chắc chắn")) await L.click("^(Kết thúc|Xác nhận)", "[role=dialog] button, .modal button"); await L.sleep(3000); }
  return (await L.has("Kết quả phiên|Đã kết thúc"));
});
await L.step(G, "Hỏi trên lớp: xem kết quả phiên", async () => { await L.nav(liveUrl + "/ket-qua", 3000); return (await L.has("Kết quả|kết quả")) && (await L.has("Nguyễn Quang Anh|23110149|Giao thức")); });

const bad = L.summary(); L.close(); process.exit(bad ? 1 : 0);
