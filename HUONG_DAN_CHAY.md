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
docs/test-cases/   Kịch bản test (Excel + Markdown)
```

## Chạy trên máy

```bash
# Backend: http://127.0.0.1:8080 (Swagger: /swagger-ui.html). Profile dev dùng H2 dạng file và tự nạp dữ liệu mẫu.
cd BE && ./mvnw spring-boot:run

# Frontend: http://127.0.0.1:5173 (proxy /api sang BE)
cd FE && npm install && npm run dev
```

Muốn về lại dữ liệu mẫu ban đầu: dừng BE, xóa `BE/data` và `BE/private_media`, chạy lại.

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
cd BE && ./mvnw test      # 30 test JUnit/MockMvc trên H2 in-memory có dữ liệu mẫu
cd FE && npx tsc --noEmit && npm run build
```

Kịch bản test thủ công: `docs/test-cases/VJU_Learning_Test_Cases.xlsx` (147 ca, theo mẫu cột ID, Module, Tiêu đề, Precondition, Steps, Test Data, Expected Result, Status).

## Biến môi trường

Xem `BE/.env.example`. So với main: bỏ `LMS_AES_*` và `LMS_MCP_*`; thêm `AI_API_KEY`, `AI_BASE_URL`, `AI_MODEL` (OpenAI-compatible) cho "Tạo bằng AI" và chấm nháp tự luận. Để trống `AI_API_KEY` thì hệ thống dùng bộ sinh theo luật dựa trên nội dung slide.

## Lưu ý

- Thư mục `MCP/` giữ nguyên từ main nhưng **chưa nối với BE mới** (các endpoint `/internal/agent/**` không còn).
- Màn "Trợ lý AI" không nằm trong phạm vi storyboard nên chưa làm.
- Cột "Giữa kỳ" trong bảng điểm (Hình 43) chưa có vì storyboard không có chức năng nhập điểm giữa kỳ.
