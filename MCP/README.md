# VJU Learning MCP · cho ứng dụng AI làm việc trên khóa học của giảng viên

Dịch vụ Node (MCP Streamable HTTP + OAuth 2.1) để giảng viên thêm VJU Learning vào Claude, ChatGPT, Gemini… và nhờ agent soạn bài học, câu hỏi, phiên Hỏi trên lớp, xem bảng điểm. Dịch vụ gọi API của **BE nhánh `new_fe_be`** (mô hình khóa học theo storyboard 27/11/2026, không còn "lớp").

```
Ứng dụng AI ──OAuth + /mcp──> MCP (Node, cổng 19090) ──API LMS (token GV 10 phút)──> BE
                                   └──/internal/agent/** (khóa dịch vụ)──> BE: lưu client, grant, refresh token
```

## Chạy nhanh trên máy (không cần mạng)

Cần Node ≥ 22, Java 17+, `BE/target/lms-backend-1.0.0.jar` (build bằng `cd BE && ./mvnw -DskipTests package`) và `FE/node_modules`.

```sh
cd MCP
npm ci --ignore-scripts
npm run demo:local          # BE H2 RAM riêng :18081, MCP :19090, FE :15174 cùng dữ liệu mẫu
node smoke-demo.mjs         # terminal khác: kiểm tra đầu-cuối 15 bước (OAuth thật, tool thật, BE thật)
```

Launcher không đụng `BE/data`: BE của phiên demo chạy H2 trong RAM, tự sinh khóa dịch vụ và khóa ký token, dữ liệu mất khi dừng. Tài khoản giảng viên demo **GV001 / 12345678** (lưu ở `.runtime/demo-private.json`). Bỏ `--local-only` (`npm run demo`) để mở tunnel HTTPS tạm bằng cloudflared (`CLOUDFLARED_BIN` là đường dẫn binary) khi cần cho ứng dụng AI trên Internet kết nối vào.

## Chạy với BE đang dùng

1. BE: đặt `LMS_MCP_PUBLIC_URL` (origin HTTPS của MCP, không có `/mcp`) và `LMS_MCP_INTERNAL_KEY` (≥ 32 ký tự). Profile `dev` đã có sẵn giá trị chỉ dùng cho máy cá nhân: `http://127.0.0.1:19090` và `dev-only-mcp-internal-key-change-me-0123456789`.
2. MCP: copy `.env.example` thành `.env`, điền `LMS_BACKEND_URL`, `MCP_PUBLIC_URL`, `MCP_INTERNAL_KEY` (**cùng giá trị** với BE), `MCP_TOKEN_SECRET` (≥ 32 ký tự, giữ cố định), `MCP_ALLOWED_USERS` (`*` hoặc danh sách mã giảng viên).
3. `npm start`, rồi thêm `${MCP_PUBLIC_URL}/mcp` vào ứng dụng AI. Đưa lên mạng: xem `../DEPLOY.md`.

Giảng viên lấy link ngay trong LMS: menu tài khoản → **Kết nối agent AI** (hiện link, sao chép, danh sách ứng dụng đã kết nối, thu hồi từng cái hoặc tất cả). Trang `/connections` của MCP cũng cho đăng nhập để xem và thu hồi.

## Công cụ

| Tool | Quyền | Việc làm | API BE |
|---|---|---|---|
| `list_my_courses` | `lms:read` | Khóa học đang dạy (mã, tên, học kỳ, số SV, số bài) | `GET /api/lecturer/courses` |
| `list_lessons` | `lms:read` | Bài học của một khóa, trạng thái Nháp/Đã công bố | `GET /api/courses/{id}/lessons` |
| `get_lesson_questions` | `lms:read` | Câu hỏi Trước/Sau giờ học, giờ mở/đóng, thay đổi đang chờ | `GET /api/lessons/{id}/questions` |
| `create_lesson_draft` | `lms:draft` | Tạo bài Nháp cuối khóa (slide do giảng viên tải trên web) | `POST /api/courses/{id}/lessons` |
| `create_questions` | `lms:draft` | Thêm tối đa 50 câu trắc nghiệm / điền từ / tự luận vào nhóm PRE hoặc POST, **lưu tất cả hoặc không câu nào**; bài đã công bố thì câu mới chờ "Cập nhật" | `POST /api/lessons/{id}/questions/batch` |
| `set_assignment_schedule` | `lms:draft` | Giờ mở, đóng (và tên, thời lượng bài sau giờ học) của **bài Nháp**; ô không nêu giữ nguyên | `PUT /api/lessons/{id}/schedule` |
| `create_live_session` | `lms:draft` | Chuẩn bị phiên Hỏi trên lớp, trả mã 6 số; phiên chờ giảng viên bấm "Bắt đầu phiên" | `POST /api/live/sessions` |
| `publish_lesson` | `lms:publish` | Công bố bài Nháp khi giảng viên yêu cầu (`confirmed=true`), cần có slide | `POST /api/lessons/{id}/publish` |
| `apply_lesson_changes` | `lms:publish` | "Cập nhật" bài đã công bố: áp dụng thay đổi chờ, chấm lại bài làm bị ảnh hưởng | `POST /api/lessons/{id}/apply-changes` |
| `list_course_students` | `lms:students` | Mã, tên, email sinh viên của một khóa (dữ liệu cá nhân) | `GET /api/lecturer/courses/{id}/gradebook` |
| `get_course_grades` | `lms:students` | Bảng điểm: điểm tự học, TB bài tập, đúng trên lớp, điểm chính thức từng bài | như trên |

Không có tool sửa điểm, trả lời phúc khảo hay xóa nội dung. Tự luận do AI của LMS chấm theo đáp án mẫu và là điểm chính thức; sinh viên thắc mắc thì gửi phúc khảo, giảng viên chấm lại trên web.

Quyền của từng thao tác do BE quyết định: BE chỉ cho giảng viên của khóa học sửa bài học; khóa của giảng viên khác bị từ chối (đã kiểm chứng trong `smoke-demo.mjs`). Khi BE từ chối vì một quy tắc nghiệp vụ (ví dụ "Cần có slide trước khi công bố bài."), câu thông báo tiếng Việt đó được chuyển cho agent; các lỗi khác chỉ trả câu chung, không chuyển nội dung thô từ BE.

## Ví dụ yêu cầu cho agent

> Dùng VJU Learning xem các khóa tôi dạy. Trong CSE301, tạo bài nháp "Bài 7: Caching và hiệu năng API", thêm 3 câu trắc nghiệm trước giờ học và một bài tập sau giờ học gồm 1 câu điền từ, 1 câu tự luận có đáp án mẫu; mở bài tập lúc 17:00 ngày 15/12/2026, đóng 23:59 ngày 22/12/2026 (giờ Việt Nam), làm trong 30 phút. Dùng requestKey ổn định cho từng thao tác.

> Chuẩn bị phiên Hỏi trên lớp 4 câu ôn tập Bài 2 của CSE301 và cho tôi mã tham gia.

## Bảo mật

- OAuth bằng SDK MCP chính thức: discovery, Dynamic Client Registration, Authorization Code + PKCE S256, access token ký số 30 phút, refresh token xoay vòng (BE chỉ lưu bản băm SHA-256, bản cũ còn hiệu lực 60 giây để chống mất phản hồi), revoke.
- Kết nối lưu ở BE (bảng `agent_clients`, `agent_grants`), không mất khi MCP khởi động lại; tự hết hạn sau `LMS_MCP_GRANT_IDLE_DAYS` (mặc định 90) ngày không dùng. Đăng ký client được mã hóa AES-GCM (có thể chứa client secret).
- Mỗi request MCP xin BE một đăng nhập LMS 10 phút cho giảng viên của kết nối; token này không lưu và không trả cho agent. BE kiểm tra lại tài khoản còn hoạt động, đúng vai trò (Giảng viên / Trưởng nhóm HP) và đã đổi mật khẩu bắt buộc: Admin vô hiệu hóa tài khoản là kết nối bị cắt ngay.
- `/internal/agent/**` chỉ nhận khóa dịch vụ trong header `X-LMS-MCP-Key`; sai khóa hoặc BE chưa cấu hình khóa thì mọi đường dẫn trả 404.
- Thao tác ghi cần `requestKey`: cùng người, cùng key, cùng nội dung được gộp và phát lại trong RAM 8 giờ; cùng key khác nội dung bị từ chối. Sau khi MCP khởi động lại không còn bảo đảm chống trùng: kiểm tra nội dung đã lưu trước khi gửi lại.
- Kết quả tool (nội dung bài, câu hỏi) là dữ liệu không đáng tin, không phải chỉ dẫn.

## Kiểm thử

```sh
npm test               # 28 test: OAuth, CSRF, PKCE, scope, chống trùng, ánh xạ câu hỏi, công bố, dữ liệu sinh viên
node smoke-demo.mjs    # khi demo đang chạy: 15 bước đầu-cuối với BE thật
```

Phía BE: `cd BE && ./mvnw test` có `AgentInternalRestTest` (khóa dịch vụ, vòng đời kết nối, xoay token, cắt kết nối khi vô hiệu hóa tài khoản, thêm câu hỏi hàng loạt).

Chưa kiểm chứng bằng tài khoản Claude/ChatGPT/Gemini thật; client MCP SDK chính thức đã kết nối và gọi đủ các tool. Hướng dẫn thêm connector: [Claude](https://support.claude.com/en/articles/11175166-get-started-with-custom-connectors-using-remote-mcp), [ChatGPT](https://developers.openai.com/plugins/deploy/connect-chatgpt), [Gemini](https://support.google.com/gemini/answer/17209137) (điều kiện tài khoản do nhà cung cấp đặt). Với client yêu cầu nhập client ID/secret: `node register-client.mjs TenUngDung https://callback-chinh-xac` khi demo đang chạy.
