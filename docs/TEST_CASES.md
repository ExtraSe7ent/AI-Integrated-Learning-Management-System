# BỘ TEST CASE – VJU Learning LMS

**Phiên bản:** 1.0
**Ngày tạo:** 04/12/2026
**Mô hình test:** Thủ công (manual testing)
**Mật khẩu chung:** `12345678`

---

## Tài khoản test

| Mã | Vai trò | Tên | Ghi chú |
|---|---|---|---|
| ADMIN | Admin | Admin VJU | Quản lý tài khoản |
| TK001 | Trưởng khoa | Trần Đức Minh | Khoa CNTT |
| GV001 | Giảng viên | Lê Thu Hà | |
| GV002 | Giảng viên | Phạm Quang Huy | |
| GV003 | Giảng viên | Nguyễn Bảo Ngọc | |
| TN001 | Trưởng nhóm HP | Hoàng Gia Bảo | |
| TN002 | Trưởng nhóm HP | Vũ Khánh Linh | |
| 23110149 | Sinh viên | Đặng Minh Tuấn | |
| 23110150 | Sinh viên | Bùi Thảo Vy | |
| 23110151 | Sinh viên | Đỗ Hải Nam | |
| 23110152–23110198 | Sinh viên | (các SV khác) | Dùng cho ghi danh hàng loạt |
| 23110199 | Sinh viên | Lý Hoàng Yến | Tài khoản first-login (chưa đổi mật khẩu) |

---

## PHẦN A – HAPPY CASES (Luồng chính)

---

### FLOW 1: Quản lý tài khoản (Admin)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-A01 | Đăng nhập | Đăng nhập Admin | Hệ thống mới khởi động, chỉ có tài khoản mẫu | 1. Vào /dang-nhap<br>2. Nhập mã: ADMIN, mật khẩu: 12345678<br>3. Nhấn Đăng nhập | ADMIN / 12345678 | Chuyển đến trang quản lý tài khoản (/admin/tai-khoan). Hiển thị danh sách 54 tài khoản. | |
| TC-A02 | Tài khoản | Tìm kiếm tài khoản | Đã đăng nhập Admin | 1. Nhập "GV001" vào ô tìm kiếm<br>2. Xem kết quả | GV001 | Hiển thị tài khoản GV001 – Lê Thu Hà – Giảng viên | |
| TC-A03 | Tài khoản | Tạo tài khoản đơn lẻ | Đã đăng nhập Admin | 1. Nhấn "Thêm tài khoản"<br>2. Nhập mã: TEST01, tên: Test User, email: test@vju.ac.kr, vai trò: Sinh viên<br>3. Nhấn Lưu | TEST01 / Test User / test@vju.ac.kr / Sinh viên | Tài khoản mới xuất hiện trong danh sách. Mật khẩu mặc định 12345678. | |
| TC-A04 | Tài khoản | Vô hiệu hóa tài khoản | Đã đăng nhập Admin, có tài khoản TEST01 | 1. Tìm tài khoản TEST01<br>2. Nhấn vô hiệu hóa<br>3. Xác nhận | TEST01 | Tài khoản TEST01 hiển thị trạng thái "Đã vô hiệu". Đăng nhập bằng TEST01 bị từ chối. | |
| TC-A05 | Tài khoản | Import tài khoản hàng loạt (CSV) | Đã đăng nhập Admin | 1. Nhấn "Nhập từ CSV"<br>2. Chọn file CSV với 3 tài khoản mới<br>3. Xem kết quả kiểm tra<br>4. Xác nhận import | File CSV 3 dòng: mã, tên, email, vai trò | Hiển thị 3 tài khoản hợp lệ. Nhấn xác nhận → 3 tài khoản mới được tạo thành công. | |

---

### FLOW 2: Tạo và quản lý khóa học (Trưởng khoa → Giảng viên → Trưởng nhóm HP → Sinh viên)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-B01 | Đăng nhập | Đăng nhập Trưởng khoa | Hệ thống chạy, 0 khóa học | 1. Vào /dang-nhap<br>2. Nhập TK001 / 12345678<br>3. Nhấn Đăng nhập | TK001 / 12345678 | Chuyển đến Tổng quan khoa. Stat cards: 00 Khóa học, 0 Sinh viên, 0% Hoàn thành. Bảng khóa học trống. | |
| TC-B02 | Khóa học | TK tạo khóa học mới | Đăng nhập TK001 | 1. Nhấn "+ Tạo khóa học"<br>2. Nhập: Mã HP: CSE301, Tên: Nhập môn CNPM, Tín chỉ: 3, Học kỳ: HK1 2026-2027<br>3. Chọn GV: GV001<br>4. Nhấn Tạo | CSE301 / Nhập môn CNPM / 3 TC / GV001 | Khóa học CSE301 xuất hiện trong danh sách. Trạng thái: Chờ ghi danh. | |
| TC-B03 | Khóa học | TK gán trưởng nhóm HP | Đã tạo CSE301, đăng nhập TK001 | 1. Vào chi tiết CSE301<br>2. Chọn trưởng nhóm HP: TN001<br>3. Lưu | TN001 | Trưởng nhóm HP hiển thị: TN001 – Hoàng Gia Bảo. | |
| TC-B04 | Khóa học | TK ghi danh sinh viên | Đã tạo CSE301, đăng nhập TK001 | 1. Vào chi tiết CSE301<br>2. Nhấn "Ghi danh sinh viên"<br>3. Thêm: 23110149, 23110150, 23110151<br>4. Xác nhận | 3 mã SV | 3 sinh viên xuất hiện trong danh sách ghi danh. Stat "Sinh viên" ở tổng quan cập nhật. | |
| TC-B05 | Khóa học | TK tạo khóa học thứ 2 | Đăng nhập TK001 | 1. Nhấn "+ Tạo khóa học"<br>2. Nhập: Mã: CSE302, Tên: Cấu trúc dữ liệu, GV: GV002<br>3. Gán TNHP: TN002<br>4. Ghi danh 23110149, 23110152 | CSE302 / CTDL / GV002 / TN002 | Khóa học thứ 2 xuất hiện. Tổng quan: 02 Khóa học. SV 23110149 có 2 khóa. | |
| TC-B06 | Tổng quan | TK xem tổng quan sau khi tạo khóa | Đã tạo 2 khóa, ghi danh SV | 1. Vào Tổng quan khoa | | Stat cards cập nhật: 02 Khóa học, số SV phù hợp. Bảng hiển thị 2 dòng CSE301, CSE302 với tên GV, số SV đúng. Phần "Việc cần xử lý" có task nếu có khóa chưa gán GV hoặc chưa ghi danh. | |
| TC-B07 | Xác nhận GV | GV đăng nhập thấy khóa được gán | Đăng nhập GV001 | 1. Đăng nhập GV001<br>2. Vào "Khóa giảng dạy" | GV001 / 12345678 | Hiển thị khóa CSE301 trong danh sách. Số SV: 3. Trạng thái phù hợp. **GV002** đăng nhập chỉ thấy CSE302 (không thấy CSE301). | |
| TC-B08 | Xác nhận TNHP | TNHP đăng nhập thấy khóa được gán | Đăng nhập TN001 | 1. Đăng nhập TN001<br>2. Xem Tổng quan<br>3. Vào Chuẩn hoá | TN001 / 12345678 | Tổng quan hiển thị CSE301 trong "Tiến độ chuẩn hoá theo khóa" (GV: Lê Thu Hà, 3 SV). Vào Chuẩn hoá thấy CSE301. **TN002** đăng nhập chỉ thấy CSE302 (không thấy CSE301). | |
| TC-B09 | Xác nhận SV | SV đăng nhập thấy khóa đã ghi danh | Đăng nhập 23110149 | 1. Đăng nhập 23110149<br>2. Vào "Khóa học của tôi" | 23110149 / 12345678 | Hiển thị 2 khóa: CSE301 và CSE302 (vì SV này ghi danh cả hai). Mỗi khóa có mã, tên, GV, số bài. **23110151** đăng nhập chỉ thấy CSE301 (không thấy CSE302). | |
| TC-B10 | Xác nhận SV | SV chưa ghi danh không thấy khóa | Đăng nhập 23110153 (chưa ghi danh) | 1. Đăng nhập 23110153<br>2. Vào "Khóa học của tôi" | 23110153 / 12345678 | Danh sách khóa học trống. Tổng quan SV không có "Tiếp tục học". | |

---

### FLOW 3: Soạn bài học và công bố (Giảng viên → Sinh viên + Trưởng nhóm HP)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-C01 | Bài học | GV tạo bài học mới | Đăng nhập GV001, có khóa CSE301 | 1. Vào CSE301 → tab "Bài học"<br>2. Nhấn "Thêm bài học"<br>3. Nhập tên: "Bài 1: Giới thiệu CNPM" | "Bài 1: Giới thiệu CNPM" | Bài học mới xuất hiện ở cuối danh sách, trạng thái Nháp. | |
| TC-C02 | Slide | GV tải slide lên | Đã tạo Bài 1, đăng nhập GV001 | 1. Vào chi tiết Bài 1<br>2. Nhấn "Tải slide"<br>3. Chọn file PDF (vd: 15 trang) | File slide.pdf (15 trang) | Slide hiển thị xem trước, số trang: 15. Viewer hiển thị trang 1 với thumbnails. | |
| TC-C03 | Mô tả slide | GV thêm mô tả slide | Đã tải slide, đăng nhập GV001 | 1. Vào phần mô tả slide (API: PUT /api/lessons/{id}/slide-description)<br>2. Nhập tóm tắt chung<br>3. Thêm mô tả cho trang 1, 2, 3 | slideDescription: "Bài này giới thiệu...", pages: [{page:1, title:"Tổng quan", content:"Nội dung trang 1"}] | Mô tả được lưu. GET /api/lessons/{id}/slide-description trả về đúng dữ liệu. | |
| TC-C04 | Tài liệu | GV thêm tài liệu tham khảo | Đăng nhập GV001, có Bài 1 | 1. Vào tab "Tài liệu"<br>2. Tải lên file PDF tham khảo<br>3. Thêm link ngoài | File ref.pdf, URL: https://example.com | 2 tài liệu hiển thị: 1 file, 1 link. | |
| TC-C05 | Video | GV thêm video YouTube | Đăng nhập GV001, có Bài 1 | 1. Vào tab "Tài liệu"<br>2. Nhấn "Thêm video"<br>3. Dán link YouTube<br>4. Hệ thống nhận diện → xác nhận | URL YouTube hợp lệ | Video hiển thị thumbnail, tiêu đề, thời lượng. Trạng thái: READY. | |
| TC-C06 | Video chapter | GV thêm chương video | Đã thêm video, đăng nhập GV001 | 1. Gọi PUT /api/references/{refId}/chapters<br>2. Gửi danh sách chương: [{startSeconds:0, title:"Mở đầu", content:"..."}, {startSeconds:300, title:"Phần 2", content:"..."}] | 2 chương video | GET /api/references/{refId}/chapters trả về 2 chương đúng thứ tự. | |
| TC-C07 | Câu hỏi | GV tạo câu hỏi trước lớp (PRE) | Đăng nhập GV001, có Bài 1 | 1. Vào tab "Câu hỏi"<br>2. Nhấn "Thêm câu hỏi" ở phần Trước lớp<br>3. Tạo 2 câu trắc nghiệm (MCQ) | 2 câu MCQ, 4 đáp án mỗi câu, chọn đáp án đúng | 2 câu hiển thị ở phần PRE. | |
| TC-C08 | Câu hỏi | GV tạo câu hỏi sau lớp (POST) | Đăng nhập GV001, có Bài 1 | 1. Vào tab "Câu hỏi" → phần Sau lớp<br>2. Tạo 1 MCQ, 1 điền từ (FILL), 1 tự luận (ESSAY)<br>3. Đặt tên bài tập, thời lượng 30 phút | 3 câu hỏi POST, thời lượng 30 phút | 3 câu hiển thị ở phần POST. Có tên bài tập và thời lượng. | |
| TC-C09 | Lịch | GV đặt lịch mở/đóng bài tập | Đăng nhập GV001, có câu hỏi PRE và POST | 1. Đặt lịch PRE: mở ngay, đóng sau 7 ngày<br>2. Đặt lịch POST: mở sau 1 ngày, đóng sau 14 ngày, 30 phút | Thời gian cụ thể | Lịch hiển thị đúng. PRE mở ngay, POST mở sau. | |
| TC-C10 | Công bố | GV công bố bài học | Đăng nhập GV001, Bài 1 có slide + câu hỏi | 1. Nhấn "Công bố bài học"<br>2. Xác nhận | | Trạng thái bài chuyển sang "Đã công bố". Thời gian công bố được ghi nhận. | |
| TC-C11 | Xem thử | GV xem thử như sinh viên | Đăng nhập GV001, Bài 1 đã công bố | 1. Nhấn "Xem như sinh viên" | | Hiển thị giao diện SV: slide viewer, thumbnail, nút chuyển trang. Có banner "Chế độ xem thử". | |
| TC-C12 | Xác nhận SV | SV thấy bài học đã công bố | Đăng nhập 23110149 | 1. Vào "Khóa học của tôi"<br>2. Chọn CSE301<br>3. Xem nội dung Bài 1 | | Bài 1 hiển thị trong outline. Slide viewer hoạt động. Activities: Slide, Video, Tài liệu, Trước lớp, Sau lớp hiện đúng. Có panel mô tả slide nếu GV đã nhập. | |
| TC-C13 | Xác nhận TNHP | TNHP thấy bài đã công bố để rà soát | Đăng nhập TN001 | 1. Vào Chuẩn hoá → CSE301<br>2. Xem danh sách bài | | Bài 1 hiển thị trong danh sách. Có thể mở xem slide, câu hỏi, tài liệu. Tiến độ rà soát: 0/1 bài. | |
| TC-C14 | Xác nhận TK | TK thấy khóa đã có bài | Đăng nhập TK001 | 1. Vào Tổng quan khoa<br>2. Vào chi tiết CSE301 | | Bảng khóa học hiển thị CSE301 với số bài = 1. Chi tiết khóa hiển thị Bài 1. | |

---

### FLOW 4: Sinh viên tự học (Sinh viên → Giảng viên + Trưởng khoa)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-D01 | Đăng nhập | SV đăng nhập | Có tài khoản 23110149 | 1. Đăng nhập 23110149 / 12345678 | 23110149 / 12345678 | Chuyển đến Tổng quan SV. Hiển thị khóa học CSE301 (nếu đã ghi danh). | |
| TC-D02 | Tổng quan | SV xem tổng quan | Đăng nhập SV, có khóa CSE301 với bài đã công bố | 1. Xem trang Tổng quan | | Hiển thị "Tiếp tục học" nếu có bài chưa hoàn thành. Hiển thị "Bài tập sắp tới" nếu có deadline. | |
| TC-D03 | Slide | SV xem slide bài học | Bài 1 đã công bố, SV đã ghi danh | 1. Vào CSE301 → Bài 1 → Slide<br>2. Lướt qua các trang | | Slide hiển thị đúng. Thumbnails hiển thị. Tiến độ được ghi nhận (gọi API slideProgress). | |
| TC-D04 | Mô tả slide | SV xem mô tả slide theo trang | Bài 1 có mô tả slide, SV đang xem slide | 1. Xem slide trang 1 → panel mô tả hiển thị nội dung trang 1<br>2. Chuyển sang trang 2 → panel cập nhật theo trang 2<br>3. Chuyển sang trang không có mô tả | | Panel "Mô tả slide" hiện bên phải. Phần "Tóm tắt chung" luôn hiện. Phần "Trang X/Y" thay đổi theo trang đang xem. Trang không có mô tả hiển thị "Chưa có mô tả cho trang này." | |
| TC-D05 | Slide | SV xem hết slide | Bài 1 có 15 trang | 1. Lướt đến trang cuối (trang 15) | | Hiển thị toast "Bạn đã xem hết slide bài học". Tiến độ cập nhật. Activity "Slide" đánh dấu done. | |
| TC-D06 | Video | SV xem video bài học | Bài 1 có video YouTube | 1. Chuyển sang tab Video<br>2. Nhấn "Xem video"<br>3. Xem video | | Video player hiển thị. Tiến độ xem được ghi nhận. Panel mô tả video hiển thị bên phải (nếu có chương). | |
| TC-D07 | Mô tả video | SV xem mô tả video theo chương | Video có 2 chương: 0:00 và 5:00 | 1. Xem video từ đầu → chương "Mở đầu" highlight<br>2. Tua đến 5:01 → chương "Phần 2" highlight | | Panel "Mô tả video" hiện bên phải. Chương đang xem có nền highlight (đỏ nhạt). Nội dung chương active hiển thị. | |
| TC-D08 | Tài liệu | SV mở tài liệu tham khảo | Bài 1 có tài liệu | 1. Chuyển sang tab Tài liệu<br>2. Nhấn "Mở" trên file PDF<br>3. Nhấn link ngoài | | File mở trong tab mới. Link mở trong tab mới. Đánh dấu "Đã mở". | |
| TC-D09 | Bài tập PRE | SV làm bài trước lớp | Bài 1 có 2 câu PRE, lịch đã mở | 1. Chuyển sang tab Bài tập trước lớp<br>2. Trả lời 2 câu MCQ<br>3. Nhấn Nộp bài | Chọn đáp án cho 2 câu | Bài được nộp. Hiển thị điểm. Cho xem lại đáp án đúng. Activity "Trước lớp" đánh dấu done. | |
| TC-D10 | Bài tập POST | SV làm bài sau lớp | Bài 1 có 3 câu POST, lịch đã mở | 1. Chuyển sang tab Bài tập sau lớp<br>2. Nhấn "Bắt đầu làm bài"<br>3. Trả lời MCQ, FILL, ESSAY<br>4. Nhấn Nộp bài | Trả lời đủ 3 câu | Bài được nộp. Countdown dừng. Hiển thị kết quả với điểm MCQ/FILL chấm tự động, ESSAY chấm tự động (rule-based). | |
| TC-D11 | Tiến độ | SV hoàn thành đủ hoạt động | SV đã xem hết slide, làm PRE, xem video, mở tài liệu, làm POST | 1. Kiểm tra outline bên phải | | Tất cả activities của Bài 1 đánh dấu ✓ done. Tiến độ khóa học cập nhật. | |
| TC-D12 | Xác nhận GV | GV thấy tiến độ SV sau khi SV học | Đăng nhập GV001 | 1. Vào "Theo dõi & bảng điểm" → CSE301<br>2. Xem tab Chuẩn bị<br>3. Xem tab Bảng điểm | | **Theo dõi**: metric Chuẩn bị hiển thị SV đã xem slide. **Bảng điểm**: hàng 23110149 có điểm PRE, POST. Cột truy cập gần nhất cập nhật. | |
| TC-D13 | Xác nhận GV | GV thấy SV cần chú ý | Đăng nhập GV001, có SV 23110150 chưa truy cập | 1. Xem mục "Cần chú ý" | | 23110150 (nếu chưa truy cập) hiển thị trong danh sách cảnh báo với lý do "chưa truy cập" hoặc "chưa nộp bài". | |
| TC-D14 | Xác nhận TK | TK thấy % hoàn thành cập nhật | Đăng nhập TK001 | 1. Vào Tổng quan khoa | | Stat "Hoàn thành tự học" > 0%. Bảng: CSE301 cột "Hoàn thành tự học" hiện % phù hợp (> 0 vì 23110149 đã hoàn thành). | |
| TC-D15 | Xác nhận SV | SV xem kết quả học tập | Đăng nhập 23110149 | 1. Vào "Kết quả học tập" → CSE301 | | Điểm tự học > 0. Danh sách bài tập hiện Bài 1 với điểm. Trạng thái tự học Bài 1: "Hoàn thành". | |

---

### FLOW 5: Chuẩn hóa học liệu (Trưởng nhóm HP → Giảng viên + Trưởng khoa)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-E01 | Đăng nhập | TNHP đăng nhập | Có tài khoản TN001, CSE301 đã gán TN001 | 1. Đăng nhập TN001 / 12345678 | TN001 / 12345678 | Chuyển đến Tổng quan TNHP. Hiển thị CSE301 trong danh sách khóa. | |
| TC-E02 | Tổng quan | TNHP xem tổng quan | Đăng nhập TN001, CSE301 có bài đã công bố | 1. Xem Tổng quan | | "Việc đang chờ xử lý": danh sách task nếu có. "Tiến độ chuẩn hoá theo khóa": CSE301 hiện số bài đã rà soát. "Tình hình góp ý": stat cards. | |
| TC-E03 | Chuẩn hóa | TNHP rà soát bài học | Đăng nhập TN001, CSE301 có Bài 1 | 1. Vào Chuẩn hoá → CSE301<br>2. Chọn Bài 1<br>3. Xem slide, câu hỏi | | Bài được đánh dấu "Đã rà soát" sau khi mở. Tiến độ rà soát cập nhật. | |
| TC-E04 | Góp ý | TNHP gửi góp ý về slide | Đăng nhập TN001, đang xem Bài 1 | 1. Nhấn "Góp ý"<br>2. Chọn mục tiêu: Slide<br>3. Nhập nội dung góp ý<br>4. Gửi | "Slide trang 3 cần bổ sung ví dụ minh hoạ" | Góp ý xuất hiện trong danh sách. Trạng thái: Đang mở. | |
| TC-E05 | Xác nhận | GV nhận thông báo góp ý | Đăng nhập GV001 | 1. Kiểm tra chuông thông báo<br>2. Vào CSE301 → Góp ý | | Thông báo mới về góp ý. Danh sách góp ý hiển thị 1 mục "Đang mở". | |
| TC-E06 | Góp ý | GV phản hồi góp ý | Đăng nhập GV001, có góp ý từ TNHP | 1. Mở góp ý<br>2. Nhấn "Giữ nguyên" hoặc "Đã sửa"<br>3. Nhập ghi chú<br>4. Gửi | "Đã bổ sung ví dụ ở trang 3" | Trạng thái góp ý cập nhật. TNHP nhận thông báo phản hồi. | |
| TC-E07 | Xác nhận | TNHP xem phản hồi GV | Đăng nhập TN001 | 1. Kiểm tra thông báo<br>2. Vào góp ý đã phản hồi | | "Giảng viên đã phản hồi" hiện trong tổng quan. Mở góp ý thấy thread trao đổi. TNHP có thể xác nhận hoặc mở lại. | |
| TC-E08 | Xác nhận TK | TK thấy tiến độ chuẩn hoá cập nhật | Đăng nhập TK001 | 1. Vào Tổng quan khoa<br>2. Xem cột "Tiến độ chuẩn hoá" cho CSE301 | | Bảng khóa học: CSE301 cột chuẩn hoá hiện > 0% (phù hợp số bài đã rà soát). Stat tổng quan cập nhật. | |

---

### FLOW 6: Cập nhật bài đã công bố (Giảng viên → Sinh viên + Trưởng nhóm HP)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-F01 | Cập nhật | GV thêm câu hỏi vào bài đã công bố | Bài 1 đã công bố, đăng nhập GV001 | 1. Vào Bài 1 → Câu hỏi<br>2. Thêm 1 câu MCQ mới vào PRE | 1 câu MCQ mới | Câu mới hiển thị với nhãn "Chờ cập nhật". Chưa ảnh hưởng SV. | |
| TC-F02 | Cập nhật | GV tải slide mới thay thế | Bài 1 đã công bố, đăng nhập GV001 | 1. Tải slide mới (20 trang) | File slide_v2.pdf (20 trang) | Slide pending hiển thị "Đã tải lên". Slide cũ vẫn được SV xem. | |
| TC-F03 | Cập nhật | GV xem pending changes | Đã thêm câu hỏi + slide mới | 1. Nhấn "Xem thay đổi chờ" | | Danh sách: 1 câu hỏi mới, 1 slide mới. Hiển thị số SV bị ảnh hưởng. | |
| TC-F04 | Cập nhật | GV áp dụng thay đổi | Đã có pending changes | 1. Nhấn "Cập nhật"<br>2. Xác nhận | | Slide mới thay thế cũ (20 trang). Câu hỏi mới active. Bài làm bị ảnh hưởng được chấm lại. | |
| TC-F05 | Xác nhận SV | SV thấy slide mới | Đăng nhập 23110149 | 1. Vào CSE301 → Bài 1 | | Slide hiển thị 20 trang (mới). PRE có thêm câu hỏi mới. | |
| TC-F06 | Xác nhận TNHP | TNHP thấy bài cập nhật | Đăng nhập TN001 | 1. Vào Chuẩn hoá → CSE301 → Bài 1<br>2. Xem slide | | Slide hiển thị 20 trang (phiên bản mới). TNHP có thể gửi góp ý về nội dung mới. Trạng thái chuẩn hoá có thể reset nếu nội dung thay đổi lớn. | |

---

### FLOW 7: Phiên hỏi trên lớp (Giảng viên → Sinh viên + Trưởng khoa)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-G01 | Live | GV tạo phiên hỏi trên lớp | Đăng nhập GV001, CSE301 có Bài 1 | 1. Vào "Lớp học trực tiếp"<br>2. Nhấn "Tạo phiên mới"<br>3. Chọn bài: Bài 1, nhập tiêu đề<br>4. Thêm 3 câu MCQ, đặt thời gian mỗi câu | 3 câu MCQ, 20 giây/câu | Phiên được tạo, trạng thái WAITING. Hiển thị mã 6 số. | |
| TC-G02 | Live | SV tham gia phiên | Đăng nhập 23110149 | 1. Vào "Lớp học trực tiếp"<br>2. Nhập mã phiên | Mã 6 số | SV vào phòng chờ. Hiển thị "Đang chờ bắt đầu". | |
| TC-G03 | Live | GV bắt đầu phiên | GV001 có phiên WAITING, SV đã tham gia | 1. Nhấn "Bắt đầu phiên" | | Countdown hiển thị. Sau countdown, câu 1 hiện cho cả GV và SV. Timer 20 giây bắt đầu. | |
| TC-G04 | Live | SV trả lời câu hỏi | Phiên đang chạy, câu 1 hiển thị | 1. SV chọn đáp án<br>2. Nhấn gửi | Chọn 1 đáp án | Đáp án được ghi nhận. SV chờ kết quả. | |
| TC-G05 | Live | GV xem kết quả và chuyển câu | GV001 đang điều khiển phiên | 1. Hết giờ hoặc GV nhấn "Hiện kết quả"<br>2. Xem thống kê lựa chọn<br>3. Nhấn "Câu tiếp" | | Biểu đồ phân bố đáp án hiển thị. Đáp án đúng highlight. Chuyển sang câu 2. | |
| TC-G06 | Live | Phiên kết thúc | Đã trả lời hết 3 câu | 1. GV nhấn "Kết thúc phiên" | | Bảng xếp hạng hiển thị cho cả GV và SV. SV xem lại kết quả cá nhân. | |
| TC-G07 | Live | SV xem lại phiên | Đăng nhập 23110149 | 1. Vào "Lớp học trực tiếp"<br>2. Chọn phiên đã kết thúc | | Hiển thị kết quả: hạng, số câu đúng, review từng câu. | |
| TC-G08 | Xác nhận GV | GV xem theo dõi sau phiên live | Đăng nhập GV001 | 1. Vào "Theo dõi & bảng điểm" → CSE301<br>2. Xem tab Trên lớp | | Metric "Trên lớp" cập nhật: hiện % SV tham gia phiên. Tỉ lệ đúng trên lớp > 0. Phiên vừa kết thúc hiển thị trong lịch sử. | |
| TC-G09 | Xác nhận TK | TK thấy hoạt động trên lớp cập nhật | Đăng nhập TK001 | 1. Vào Tổng quan khoa | | Stat "Trên lớp" hoặc cột tương ứng trong bảng CSE301 cập nhật phản ánh phiên live vừa diễn ra. | |

---

### FLOW 8: Phúc khảo (Sinh viên → Giảng viên + Bảng điểm)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-H01 | Phúc khảo | SV gửi yêu cầu phúc khảo | SV đã nộp bài POST, có câu bị chấm sai | 1. Vào kết quả bài làm<br>2. Chọn câu muốn phúc khảo<br>3. Nhập lý do<br>4. Gửi | "Đáp án của em là đúng vì..." | Yêu cầu phúc khảo được tạo, trạng thái PENDING. Hiển thị trong mục "Phúc khảo" của SV. | |
| TC-H02 | Xác nhận | GV nhận yêu cầu phúc khảo | Đăng nhập GV001 | 1. Vào "Yêu cầu phúc khảo"<br>2. Xem danh sách | | Có 1 yêu cầu PENDING từ 23110149. Badge đếm trên sidebar. | |
| TC-H03 | Phúc khảo | GV phản hồi phúc khảo | Đăng nhập GV001, có yêu cầu PENDING | 1. Mở yêu cầu<br>2. Xem câu hỏi, đáp án SV, đáp án đúng<br>3. Chấm lại điểm (tăng/giữ)<br>4. Nhập phản hồi<br>5. Gửi | Điểm mới, phản hồi | Trạng thái chuyển RESPONDED. Điểm SV cập nhật nếu thay đổi. | |
| TC-H04 | Xác nhận SV | SV xem kết quả phúc khảo | Đăng nhập 23110149 | 1. Vào "Phúc khảo"<br>2. Mở yêu cầu đã phản hồi | | Hiển thị phản hồi GV, điểm mới (nếu thay đổi). Trạng thái: Đã xử lý. | |
| TC-H05 | Xác nhận GV | GV bảng điểm phản ánh điểm phúc khảo | Đăng nhập GV001 | 1. Vào "Theo dõi & bảng điểm" → CSE301<br>2. Xem bảng điểm hàng 23110149 | | Nếu phúc khảo tăng điểm → cột điểm POST của 23110149 cập nhật đúng giá trị mới. | |
| TC-H06 | Xác nhận SV | SV kết quả học tập phản ánh điểm mới | Đăng nhập 23110149 | 1. Vào "Kết quả học tập" → CSE301 | | Điểm bài tập cập nhật theo kết quả phúc khảo (nếu thay đổi). | |

---

### FLOW 9: Theo dõi và bảng điểm (Giảng viên + Trưởng khoa + Trưởng nhóm HP)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-I01 | Theo dõi | GV xem tiến độ chuẩn bị | Đăng nhập GV001, SV đã làm bài | 1. Vào "Theo dõi & bảng điểm"<br>2. Chọn CSE301<br>3. Xem tab Chuẩn bị | | Hiển thị % SV đã chuẩn bị bài. Metric: Chuẩn bị, Trên lớp, Sau lớp. | |
| TC-I02 | Bảng điểm | GV xem bảng điểm | Đăng nhập GV001 | 1. Vào tab "Bảng điểm" | | Bảng: hàng = SV, cột = bài. Điểm tự học, TB bài tập, tỉ lệ đúng trên lớp. | |
| TC-I03 | Chi tiết SV | GV xem chi tiết 1 SV | Đăng nhập GV001 | 1. Nhấn vào SV 23110149 trong bảng điểm | | Hiển thị chi tiết: tên, email, kết quả từng bài, truy cập gần nhất. | |
| TC-I04 | Cảnh báo | GV xem SV cần chú ý | Có SV chưa làm bài sắp hết hạn | 1. Xem mục "Cần chú ý" | | Danh sách SV có vấn đề: chưa truy cập, chưa nộp bài sắp hết hạn. | |
| TC-I05 | Xác nhận TK | TK xem thống kê tương ứng | Đăng nhập TK001 | 1. Vào Tổng quan khoa<br>2. Xem stat cards và bảng khóa học | | Stats phù hợp với dữ liệu GV tracking: số SV, % hoàn thành tự học, % hoàn thành bài tập. Bảng: CSE301 hiện đúng số liệu tổng hợp. | |
| TC-I06 | Xác nhận TNHP | TNHP xem tiến độ liên quan | Đăng nhập TN001 | 1. Vào Tổng quan TNHP | | Stat "Tiến độ chuẩn hoá theo khóa": CSE301 hiện số bài đã rà soát. Nếu có thay đổi từ GV, trạng thái chuẩn hoá có thể cần cập nhật. | |

---

### FLOW 10: Kết quả học tập (Sinh viên + Giảng viên)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-J01 | Kết quả | SV xem kết quả học tập | Đăng nhập 23110149, đã làm bài | 1. Vào "Kết quả học tập"<br>2. Chọn khóa CSE301 | | Hiển thị: điểm tự học, TB bài tập, danh sách bài tập với điểm, trạng thái tự học từng bài. | |
| TC-J02 | Kết quả | SV xem kết quả nhiều khóa | SV ghi danh 2 khóa | 1. Chuyển giữa CSE301 và CSE302 | | Mỗi khóa hiển thị kết quả riêng. Dropdown chọn khóa hoạt động đúng. | |
| TC-J03 | Xác nhận GV | Điểm SV nhất quán với GV tracking | Đăng nhập GV001 | 1. Vào "Theo dõi & bảng điểm" → CSE301<br>2. Xem điểm 23110149 | | Điểm tự học, TB bài tập trong bảng điểm GV khớp với giá trị SV thấy ở TC-J01. Không có chênh lệch. | |

---

### FLOW 11: Thông báo (Tất cả vai trò)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-K01 | Thông báo | Nhận thông báo khi có sự kiện | Đăng nhập bất kỳ vai trò | 1. Thực hiện hành động tạo thông báo cho role khác (vd: TNHP gửi góp ý → GV nhận thông báo)<br>2. Đăng nhập role nhận<br>3. Nhấn chuông | | Chấm đỏ trên chuông. Popup thông báo hiện danh sách. Thông báo mới có chữ đậm. | |
| TC-K02 | Thông báo | Đánh dấu đã đọc | Có thông báo chưa đọc | 1. Nhấn chuông<br>2. Nhấn "Đánh dấu đã đọc" | | Tất cả thông báo chuyển sang đã đọc. Chấm đỏ biến mất. Badge unread = 0. | |
| TC-K03 | Thông báo | Nhấn thông báo để điều hướng | Có thông báo có link | 1. Nhấn vào 1 thông báo | | Popup đóng. Điều hướng đến trang liên quan (vd: góp ý, phúc khảo). Thông báo đánh dấu đã đọc. | |
| TC-K04 | Thông báo | Đóng popup thông báo | Popup thông báo đang mở | 1. Nhấn vào vùng ngoài popup<br>2. Hoặc nhấn nút X | | Popup đóng. | |

---

### FLOW 12: Đổi mật khẩu và hồ sơ (Tất cả vai trò)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-L01 | Mật khẩu | Đăng nhập first-login bắt buộc đổi MK | Tài khoản 23110199 chưa đổi MK | 1. Đăng nhập 23110199 / 12345678 | 23110199 / 12345678 | Chuyển đến trang Đặt mật khẩu mới (không vào được trang khác). | |
| TC-L02 | Mật khẩu | Đổi mật khẩu bắt buộc | Đang ở trang đặt MK mới | 1. Nhập MK mới: Abc12345<br>2. Nhập lại: Abc12345<br>3. Nhấn Lưu | Abc12345 | Chuyển đến trang chính của vai trò. MK cũ 12345678 không dùng được nữa. | |
| TC-L03 | Mật khẩu | Đổi mật khẩu tự nguyện | Đăng nhập bất kỳ vai trò | 1. Nhấn avatar → Đổi mật khẩu<br>2. Nhập MK cũ, MK mới, nhập lại<br>3. Nhấn Lưu | MK cũ: 12345678, MK mới: NewPass99 | Thành công. Đăng nhập lại bằng MK mới hoạt động. | |
| TC-L04 | Hồ sơ | Xem hồ sơ cá nhân | Đăng nhập bất kỳ | 1. Nhấn avatar → Hồ sơ cá nhân | | Hiển thị: mã, tên, email, vai trò, đơn vị. | |

---

### FLOW 13: Kết nối agent AI (Giảng viên / TNHP)

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-M01 | Agent | GV xem trang kết nối AI | Đăng nhập GV001, MCP đang chạy | 1. Nhấn avatar → "Kết nối agent AI" | | Hiển thị link MCP, nút sao chép. Danh sách kết nối (trống nếu chưa có). | |

---

## PHẦN B – EXCEPTION / EDGE CASES

---

### EX-FLOW 1: Đăng nhập & Bảo mật

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X01 | Đăng nhập | Sai mật khẩu | Có tài khoản hợp lệ | 1. Đăng nhập GV001 / saimk | GV001 / saimk | Hiển thị lỗi "Sai tên đăng nhập hoặc mật khẩu". Không đăng nhập. | |
| TC-X02 | Đăng nhập | Tài khoản không tồn tại | | 1. Đăng nhập NOEXIST / 12345678 | NOEXIST / 12345678 | Hiển thị lỗi. Không đăng nhập. | |
| TC-X03 | Đăng nhập | Tài khoản bị vô hiệu hóa | Admin đã vô hiệu tài khoản TEST01 | 1. Đăng nhập TEST01 / 12345678 | TEST01 / 12345678 | Hiển thị lỗi "Tài khoản đã bị vô hiệu hóa" hoặc tương đương. Không đăng nhập. | |
| TC-X04 | Phân quyền | SV truy cập trang GV | Đăng nhập 23110149 | 1. Truy cập trực tiếp /giang-vien/tong-quan | | Redirect về trang SV (/sinh-vien/tong-quan). Không hiển thị trang GV. | |
| TC-X05 | Phân quyền | GV truy cập trang Admin | Đăng nhập GV001 | 1. Truy cập /admin/tai-khoan | | Redirect về trang GV. | |
| TC-X06 | Session | Token hết hạn | Đăng nhập, đợi token hết hạn | 1. Thao tác bất kỳ sau khi token hết hạn | | Redirect về trang đăng nhập hoặc tự refresh token. | |

---

### EX-FLOW 2: Khóa học & Ghi danh

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X07 | Khóa học | Tạo khóa thiếu thông tin bắt buộc | Đăng nhập TK001 | 1. Nhấn Tạo khóa học<br>2. Để trống tên hoặc mã<br>3. Nhấn Tạo | Trống | Hiển thị validation error. Không tạo. | |
| TC-X08 | Ghi danh | Ghi danh mã SV không tồn tại | Đăng nhập TK001, có khóa CSE301 | 1. Ghi danh mã "INVALID99" | INVALID99 | Hiển thị lỗi: mã không tìm thấy. Không ghi danh. | |
| TC-X09 | Ghi danh | Ghi danh trùng SV | SV 23110149 đã ghi danh CSE301 | 1. Ghi danh lại 23110149 | 23110149 | Thông báo SV đã được ghi danh hoặc bỏ qua trùng. | |
| TC-X10 | Ghi danh | Import CSV có dòng lỗi | Đăng nhập Admin | 1. Import CSV có 5 dòng: 3 hợp lệ, 2 lỗi (trùng mã, thiếu tên) | File CSV hỗn hợp | Hiển thị 3 hợp lệ, 2 lỗi với chi tiết. Cho import 3 dòng hợp lệ. | |

---

### EX-FLOW 3: Bài học & Slide

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X11 | Slide | Tải file không phải PDF/PPTX | Đăng nhập GV001 | 1. Tải file .txt làm slide | File text.txt | Hiển thị lỗi "Chỉ hỗ trợ PDF hoặc PPTX". | |
| TC-X12 | Slide | Tải file quá 50MB | Đăng nhập GV001 | 1. Tải file PDF > 50MB | File lớn | Hiển thị lỗi kích thước. | |
| TC-X13 | Công bố | Công bố bài chưa có slide | Bài mới tạo, chưa tải slide | 1. Nhấn "Công bố bài học" | | Hiển thị lỗi "Cần có slide trước khi công bố bài." | |
| TC-X14 | Slide PPTX | SV xem slide PPTX | Bài có slide .pptx (không phải PDF) | 1. Vào xem slide | | Hiển thị thông báo "Tệp PPTX không xem trực tiếp được. Hãy tải xuống để xem." Có nút tải. | |

---

### EX-FLOW 4: Câu hỏi & Bài tập

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X15 | Bài tập | SV làm bài khi chưa mở | Lịch PRE chưa mở | 1. Vào tab Bài tập trước lớp | | Hiển thị "Bài tập chưa mở" hoặc khóa. Không cho làm. | |
| TC-X16 | Bài tập | SV làm bài khi đã đóng | Lịch POST đã đóng | 1. Vào tab Bài tập sau lớp | | Hiển thị "Đã quá hạn". Không cho bắt đầu. | |
| TC-X17 | Bài tập | SV hết giờ POST | Đang làm POST, timer hết | 1. Đợi timer đếm ngược về 0 | | Bài tự động nộp. Hiển thị kết quả. | |
| TC-X18 | Bài tập | SV làm lại POST (nhiều lần) | POST cho phép làm lại | 1. Nhấn "Làm lại"<br>2. Làm bài lần 2 | | Lần mới tạo attempt mới. Điểm chính thức = lần cuối (hoặc cao nhất tùy cài đặt). | |

---

### EX-FLOW 5: Video

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X19 | Video | Dán URL không hợp lệ | Đăng nhập GV001 | 1. Thêm video<br>2. Dán URL không phải YouTube/Vimeo | https://example.com/not-a-video | Hiển thị lỗi "Không nhận diện được video". | |
| TC-X20 | Video | Video upload đang xử lý | GV vừa upload video | 1. SV vào xem video đang PROCESSING | | Video không hiển thị cho SV (hoặc hiển thị "Đang xử lý"). | |

---

### EX-FLOW 6: Live Session

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X21 | Live | SV nhập mã phiên sai | Đăng nhập SV | 1. Nhập mã 6 số không tồn tại | 999999 | Hiển thị lỗi "Phiên không tồn tại". | |
| TC-X22 | Live | SV trả lời hết giờ | Phiên đang chạy, timer hết | 1. Không trả lời trong 20 giây | | Câu tự động hết giờ. SV không được điểm câu đó. Chuyển sang kết quả/câu tiếp. | |
| TC-X23 | Live | GV tạo phiên không có câu hỏi | Đăng nhập GV001 | 1. Tạo phiên mới không thêm câu | | Không cho tạo hoặc không cho bắt đầu phiên trống. | |

---

### EX-FLOW 7: Mô tả Slide/Video

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X24 | Mô tả | SV xem slide không có mô tả | Bài chưa thêm mô tả | 1. Vào xem slide | | Slide hiển thị bình thường KHÔNG có panel mô tả bên phải. Layout chỉ có slide. | |
| TC-X25 | Mô tả | SV xem video không có chương | Video không có chapter | 1. Xem video | | Video hiển thị bình thường. Không có panel mô tả video bên cạnh. | |
| TC-X26 | Mô tả | Mô tả slide chỉ có tóm tắt chung | Có slideDescription nhưng không có slidePages | 1. Xem slide | | Panel mô tả hiện "Tóm tắt chung" nhưng không có phần trang. | |
| TC-X27 | Mô tả | Slide toàn màn hình | Đang xem slide có mô tả | 1. Nhấn toàn màn hình | | Slide chiếm toàn màn hình. Panel mô tả ẩn. Nhấn Esc → trở lại layout có panel. | |

---

### EX-FLOW 8: Đổi mật khẩu

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X28 | Mật khẩu | Đổi MK nhập sai MK cũ | Đăng nhập bất kỳ | 1. Đổi mật khẩu<br>2. Nhập MK cũ sai | MK cũ: saimk | Hiển thị lỗi "Mật khẩu hiện tại không đúng". | |
| TC-X29 | Mật khẩu | Đổi MK mới quá ngắn | Đăng nhập bất kỳ | 1. Nhập MK mới < 8 ký tự | MK mới: 123 | Nút Lưu bị disable. Hint "Ít nhất 8 ký tự". | |
| TC-X30 | Mật khẩu | Nhập lại MK không khớp | Đăng nhập bất kỳ | 1. MK mới: Abc12345<br>2. Nhập lại: Abc12346 | Không khớp | Hiển thị "Mật khẩu nhập lại chưa khớp". Nút Lưu disable. | |

---

### EX-FLOW 9: UI / Responsive

| ID | Module | Tiêu đề | Tiền điều kiện | Các bước | Dữ liệu test | Kết quả mong đợi | Trạng thái |
|---|---|---|---|---|---|---|---|
| TC-X31 | UI | Trưởng khoa tổng quan empty state | Đăng nhập TK001, chưa có khóa | 1. Xem Tổng quan | | Stats: 00/0/0%. Bảng khóa học trống. "Việc cần xử lý": "Không có việc cần xử lý." | |
| TC-X32 | UI | TNHP tổng quan empty state | Đăng nhập TN001, chưa gán khóa | 1. Xem Tổng quan | | "Việc đang chờ xử lý": "Không có việc nào đang chờ." Stats: tất cả 0. | |
| TC-X33 | UI | SV tổng quan empty state | Đăng nhập SV, chưa ghi danh khóa | 1. Xem Tổng quan | | Không có khóa, hiển thị empty state phù hợp. | |
| TC-X34 | UI | Slide description responsive | Màn hình < 900px | 1. Thu nhỏ cửa sổ trình duyệt<br>2. Xem slide có mô tả | | Panel mô tả chuyển xuống dưới slide (không nằm bên phải). | |

---

## Ghi chú

1. **Mật khẩu chung**: Tất cả tài khoản mẫu đều dùng mật khẩu `12345678` (trừ khi đã đổi trong test).
2. **Luồng cross-role**: Các test case được thiết kế theo luồng để đảm bảo kết quả của hành động ở vai trò A được xác nhận ở vai trò B (vd: TK tạo khóa → GV thấy khóa, TNHP góp ý → GV nhận thông báo).
3. **Thứ tự thực hiện**: Nên chạy PHẦN A tuần tự từ FLOW 1 → FLOW 13 vì các flow sau phụ thuộc dữ liệu tạo bởi flow trước.
4. **Reset dữ liệu**: Hệ thống khởi động với 54 tài khoản, 0 khóa học (đã xóa dữ liệu mẫu). Để test lại từ đầu: xóa thư mục `BE/data` và restart.
5. **Mô tả slide/video**: Hiện tại cần dùng API trực tiếp (Postman/curl) để nhập mô tả. Giao diện lecturer nhập mô tả sẽ cần phát triển thêm.
