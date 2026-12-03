# VJU Learning · nhánh `new_fe_be`

BE và FE được dựng lại theo **VJU_Learning_Storyboard (bản 27/11/2026)**: 6 vai trò (Tài khoản chung, Sinh viên, Giảng viên, Trưởng nhóm HP, Trưởng khoa, Admin), không còn khái niệm "lớp" (sinh viên được Trưởng khoa thêm thẳng vào khóa học).

## Cấu trúc

```
BE/   Spring Boot 3.5 (Java 17+), cùng cách chia tầng với nhánh main
  entity/ ─ dao/ (IXxxDao) ─ dao/impl/ (HibernateGenericDao) ─ service/ ─ service/impl/
  rest/ (interface: @RequestMapping, @PreAuthorize, @Operation) ─ rest/impl/ (@RestController) ─ wrapper/ (DTO)
  common/ (dao, exception, web, jpa) · security/ (JWT, Role, AccessPolicy) · config/ (DataSeeder, Security) · ai/
FE/   React 18 + Vite + TypeScript, chia thư mục theo vai trò như main
  Sinhvien/ Giangvien/ Truongnhomhp/ Truongkhoa/ Admin/ shared/ api/ styles/
MCP/  Dịch vụ MCP (Node) cho ứng dụng AI của giảng viên, nối với BE qua /internal/agent/**
docs/test-cases/   Kịch bản test (Excel + Markdown)
```

## Chạy trên máy

```bash
# Backend: http://127.0.0.1:8080 (Swagger: /swagger-ui.html). Profile dev dùng H2 dạng file và tự nạp dữ liệu mẫu.
cd BE && ./mvnw spring-boot:run

# Frontend: http://127.0.0.1:5173 (proxy /api sang BE)
cd FE && npm install && npm run dev
```

Muốn về lại dữ liệu mẫu ban đầu: dừng BE, xóa `BE/data` và `BE/private_media`, chạy lại. Dữ liệu mẫu chỉ được nạp vào cơ sở dữ liệu trống, nên nếu đã chạy BE từ bản trước thì cần xóa một lần để có video mẫu ở Bài 1 CSE301.

```bash
# Kết nối agent AI (MCP) trên máy: BE + MCP + FE dữ liệu riêng trong RAM, rồi kiểm tra đầu-cuối
cd BE && ./mvnw -DskipTests package && cd ../MCP && npm ci --ignore-scripts && npm run demo:local
node smoke-demo.mjs   # terminal khác, trong thư mục MCP
```

Chi tiết MCP (công cụ, quyền, bảo mật, kết nối Claude/ChatGPT/Gemini): `MCP/README.md`. Giảng viên lấy link MCP ở menu tài khoản → **Kết nối agent AI**.

## Tài khoản mẫu (mật khẩu `12345678`)

| Vai trò | Mã | Ghi chú |
|---|---|---|
| Sinh viên | 23110149 | Nguyễn Quang Anh, thuộc CSE301, CSE204, CSE302 |
| Giảng viên | GV001 | TS. Nguyễn Minh Anh, dạy CSE301 (6 bài, 36 SV) |
| Trưởng nhóm HP | TN001 | Lê Thanh Hà, phụ trách chuẩn hoá CSE301, CSE302 |
| Trưởng khoa | TK001 | Trần Thu Hương |
| Admin | ADMIN | Quản trị viên |
| Đăng nhập lần đầu | 23110199 | Bắt buộc đặt mật khẩu mới |
| Bị vô hiệu hóa | 23110158 | Đăng nhập báo "Tài khoản đang bị khóa" |

Phiên Hỏi trên lớp đang chờ: mã **518 362** (giảng viên GV001 bấm "Bắt đầu phiên", sinh viên CSE301 nhập mã).

## Kiểm thử

```bash
cd BE && ./mvnw test      # 42 test JUnit/MockMvc trên H2 in-memory có dữ liệu mẫu
cd FE && npx tsc --noEmit && npm run build
cd MCP && npm test        # 28 test của dịch vụ MCP
```

Kịch bản test thủ công: `docs/test-cases/VJU_Learning_Test_Cases.xlsx` (189 ca, 7 sheet, theo mẫu cột ID, Module, Tiêu đề, Precondition, Steps, Test Data, Expected Result, Status).

## Biến môi trường

Xem `BE/.env.example`. So với main: bỏ `LMS_AES_*`; giữ `LMS_MCP_PUBLIC_URL`, `LMS_MCP_INTERNAL_KEY`, `LMS_MCP_GRANT_IDLE_DAYS` cho MCP; thêm `AI_API_KEY`, `AI_BASE_URL`, `AI_MODEL` (OpenAI-compatible) cho "Tạo bằng AI" và chấm tự luận.

**Video trong tài liệu tham khảo (mục 2.10, 3.11):** giảng viên vào tab "Tài liệu tham khảo" → "Thêm tài liệu" → "Thêm video", dán liên kết YouTube/Vimeo hoặc tải video MP4, MOV, WebM (tối đa `VIDEO_MAX_MB`, mặc định 500 MB). Video tải lên được kiểm tra định dạng và đọc thời lượng ngay trong BE (không cần ffmpeg), rồi mới hiện cho sinh viên; video lưu trong `LMS_STORAGE_ROOT` và được phát qua địa chỉ có chữ ký hết hạn sau 6 giờ. BE không chuyển mã video: tệp MOV quay bằng HEVC hoặc ProRes có thể không phát được trên một số trình duyệt, nên khuyên giảng viên dùng MP4 (H.264). Bài 1 CSE301 trong dữ liệu mẫu có một video YouTube, một video tải lên và một video "Lỗi xử lý".

**Chấm tự luận:** AI chấm theo đáp án mẫu và đó là **điểm chính thức** ngay khi nộp. Sinh viên thắc mắc thì gửi phúc khảo; giảng viên xem điểm và nhận xét của AI rồi chấm lại thủ công, điểm chấm tay không bị AI chấm đè về sau. Để trống `AI_API_KEY` thì hệ thống chấm bằng bộ so khớp ý chính với đáp án mẫu (đơn giản hơn mô hình AI); nên cấu hình khóa khi dùng thật.

## Lưu ý

- Màn "Trợ lý AI" không nằm trong phạm vi storyboard nên chưa làm.
- Cột "Giữa kỳ" trong bảng điểm (Hình 43) chưa có vì storyboard không có chức năng nhập điểm giữa kỳ.
