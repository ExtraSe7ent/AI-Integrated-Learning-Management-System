# Đưa VJU LMS lên mạng (Render + Vercel + Neon, gói miễn phí)

Tài liệu này dành cho việc publish để demo và test. Các tên mục trên giao diện Render, Vercel, Neon hay đổi, nên nếu khác bước dưới đây thì làm theo tài liệu hiện hành của từng nền tảng.

## Kiến trúc

```
Trình duyệt ──> Vercel (FE tĩnh) ──/api/*──> Render: vju-lms-backend ──> Neon (PostgreSQL)
Claude / ChatGPT / Gemini ──> Render: vju-lms-mcp ──(khóa dịch vụ)──> vju-lms-backend
```

| Phần | Nơi chạy | Vì sao |
|---|---|---|
| FE (React + Vite) | Vercel | Là file tĩnh, đúng sở trường của Vercel |
| BE (Spring Boot, Java 17+) | Render (Docker) | Vercel không chạy Java |
| MCP (Node) | Render (Docker) | Cần tiến trình chạy liên tục |
| Cơ sở dữ liệu | Neon (PostgreSQL) | BE đã hỗ trợ PostgreSQL |

Render cấp sẵn địa chỉ HTTPS cố định dạng `https://tên-dịch-vụ.onrender.com`. Nhờ đó link MCP của giảng viên **không đổi giữa các lần chạy**, không cần mua tên miền để demo.

## Điều gì được lưu ở đâu (kết nối có mất không?)

Kết nối của giảng viên (ứng dụng AI đã đăng ký, quyền đã cấp, refresh token) được **BE lưu trong PostgreSQL**. MCP không giữ gì về kết nối, access token là chuỗi ký số nên cũng không cần lưu.

| Sự kiện | Kết nối |
|---|---|
| MCP khởi động lại, ngủ (gói miễn phí) hoặc deploy lại | Còn nguyên |
| BE khởi động lại hoặc nâng cấp | Còn nguyên (nằm trong DB) |
| Giảng viên đang dùng | Tự gia hạn: mỗi lần làm mới token tính lại 90 ngày |
| 90 ngày không dùng | Hết hạn, phải kết nối lại (đổi bằng `LMS_MCP_GRANT_IDLE_DAYS`) |
| Tài khoản bị khóa hoặc đổi vai trò | Mất quyền ngay ở lần gọi kế tiếp |
| Giảng viên thu hồi trên trang "Kết nối agent AI" | Mất hiệu lực ngay |
| Đổi `MCP_TOKEN_SECRET` | Access token đang cầm (tối đa 30 phút) bị từ chối, ứng dụng AI tự làm mới bằng refresh token (theo thiết kế, chưa thử riêng) |
| Đổi tên dịch vụ MCP trên Render (địa chỉ đổi) | **Mất**: ứng dụng AI vẫn trỏ địa chỉ cũ. Dùng tên miền riêng để tránh |
| Xóa hoặc tạo lại database | Mất toàn bộ (kể cả tài khoản) |

Chỉ lịch sử chống tạo trùng của các lệnh tạo bài (`requestKey`) nằm trong RAM của MCP. Sau khi MCP khởi động lại hoặc ngủ, nếu một lệnh tạo bị timeout thì hãy kiểm tra nội dung đã lưu trước khi gửi lại.

## Bước 0. Tạo các bí mật

Chạy trong Terminal, mỗi lệnh ra một giá trị, lưu riêng từng giá trị ở nơi an toàn (không dán vào chat, không commit):

```bash
openssl rand -base64 48   # LMS_JWT_SECRET
```

```bash
openssl rand -base64 48   # LMS_MCP_INTERNAL_KEY (BE) và MCP_INTERNAL_KEY (MCP): dùng CÙNG một giá trị
```

```bash
openssl rand -base64 48   # MCP_TOKEN_SECRET
```

Hạn chế đổi `LMS_JWT_SECRET` sau khi đã chạy: mọi người dùng bị đăng xuất, và đăng ký ứng dụng AI (được mã hóa bằng khóa suy ra từ bí mật này) không đọc được nữa nên ứng dụng AI phải kết nối lại từ đầu.

## Bước 1. Neon

1. Tạo project mới, chọn vùng Singapore (AWS `ap-southeast-1`) cho gần Render.
2. Bấm **Connect** trên trang project, **tắt "Connection pooling"** để lấy chuỗi kết nối trực tiếp, dạng `postgresql://<user>:<mật khẩu>@ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`. Tách ra:
   - `DB_HOST`: phần sau `@` tới trước `/` (`ep-xxx.ap-southeast-1.aws.neon.tech`, **không** có `-pooler`).
   - `DB_USER`, `DB_PASSWORD`: hai phần trước `@`.
   - `DB_NAME`: phần sau `/` (mặc định `neondb`).

   Dùng kết nối trực tiếp vì BE đã tự quản lý kết nối (HikariCP); host `-pooler` đi qua PgBouncer chế độ transaction, có thể gây lỗi prepared statement với JDBC.
3. Bảng sẽ được BE tự tạo ở lần chạy đầu (`ddl-auto: update`), không cần tạo tay.

## Bước 2. Render (BE và MCP)

1. Đẩy repo lên GitHub (thư mục gốc có `render.yaml`).
2. Trên Render: **New → Blueprint**, chọn repo. Render đọc `render.yaml` và tạo 2 dịch vụ gói miễn phí.
3. Điền các giá trị được hỏi:

**vju-lms-backend**

| Biến | Giá trị |
|---|---|
| `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Từ Neon (Bước 1) |
| `LMS_JWT_SECRET` | Từ Bước 0 |
| `LMS_MCP_INTERNAL_KEY` | Khóa dịch vụ (Bước 0) |
| `LMS_MCP_PUBLIC_URL` | `https://vju-lms-mcp.onrender.com` (chỉ origin, không có `/mcp`) |
| `LMS_CORS_ORIGINS` | Địa chỉ Vercel của FE (Bước 3). Có thể để tạm, quay lại điền sau |

Đã đặt sẵn: `DB_PORT=5432`, `DB_PARAMS=?sslmode=require` (Neon bắt buộc SSL), `LMS_SEED_ENABLED=true` (nạp dữ liệu mẫu khi database còn trống, để đăng nhập demo).

**vju-lms-mcp**

| Biến | Giá trị |
|---|---|
| `MCP_PUBLIC_URL` | `https://vju-lms-mcp.onrender.com` |
| `LMS_BACKEND_URL` | `https://vju-lms-backend.onrender.com` |
| `MCP_INTERNAL_KEY` | Cùng giá trị với `LMS_MCP_INTERNAL_KEY` |
| `MCP_TOKEN_SECRET` | Từ Bước 0 |

Nếu Render báo tên dịch vụ đã có người dùng, nó thêm hậu tố vào địa chỉ. Khi đó sửa lại `MCP_PUBLIC_URL`, `LMS_MCP_PUBLIC_URL`, `LMS_BACKEND_URL` và `destination` trong `FE/vercel.json` cho khớp địa chỉ thật.

4. Đợi build xong (BE build Java mất vài phút lần đầu).

## Bước 3. Vercel (FE)

1. Mở `FE/vercel.json`, đổi `destination` của quy tắc `/api/:path*` thành địa chỉ BE thật (mặc định `https://vju-lms-backend.onrender.com`), commit và đẩy lên GitHub.
2. Trên Vercel: **Add New → Project**, chọn repo, đặt **Root Directory = `FE`**. Preset Vite, lệnh build và thư mục đầu ra đã có trong `vercel.json`.
3. Sau khi có địa chỉ Vercel, điền vào `LMS_CORS_ORIGINS` của BE trên Render (nếu chưa).

FE gọi `/api/...` cùng địa chỉ với trang, Vercel chuyển tiếp sang BE, nên trình duyệt không bị chặn CORS.

## Cập nhật sau khi đã deploy

| Phần | Khi push code mới lên `main` |
|---|---|
| FE (Vercel) | Tự deploy |
| BE, MCP (Render) | Vào từng dịch vụ, bấm **Manual Deploy → Deploy latest commit**. Nên deploy BE trước FE nếu có API mới |
| Database (Neon) | Không cần làm gì: BE tự thêm bảng, cột mới khi khởi động (`ddl-auto: update`). Cơ chế này chỉ **thêm**, không xóa hay đổi tên cột cũ |

## Bước 4. Kiểm tra

1. `https://vju-lms-mcp.onrender.com/health` trả `{"status":"ok",...}`.
2. Mở địa chỉ Vercel, đăng nhập tài khoản mẫu `GV001` / `12345678` (mật khẩu mặc định, đổi bằng `LMS_DEFAULT_PASSWORD` trước khi đưa lên nếu muốn).
3. Vào **Tài khoản → Kết nối agent AI**: trang phải hiện link `https://vju-lms-mcp.onrender.com/mcp`.
4. Thêm link đó vào Claude, ChatGPT hoặc Gemini theo hướng dẫn trong trang **Kết nối agent AI**, tick các quyền cần, đăng nhập `GV001`.
5. Khởi động lại dịch vụ MCP trên Render (Manual Deploy) rồi hỏi lại AI. Kết nối vẫn phải hoạt động.

## Giới hạn của gói miễn phí và rủi ro

- **Dịch vụ ngủ khi không có người dùng** (Render miễn phí). Lần gọi đầu sau khi ngủ có thể chậm vài chục giây (BE Java còn lâu hơn MCP), ứng dụng AI có thể báo timeout. Trước buổi demo hãy mở trang FE và gọi thử MCP cho cả hai dậy, hoặc dùng gói chạy liên tục.
- **Đĩa của Render miễn phí không bền.** BE lưu tệp tải lên (PDF, video) và PDF mẫu trong thư mục tạm; khi dịch vụ khởi động lại, các tệp đó mất còn bản ghi trong DB vẫn còn, nên tài liệu mẫu có thể báo lỗi tải. Muốn bền cần ổ đĩa trả phí hoặc đổi sang kho lưu trữ đối tượng (cần sửa code).
- **Video tải lên tới 500 MB** (`VIDEO_MAX_MB`): reverse proxy đặt trước BE (nginx `client_max_body_size`, giới hạn request của nền tảng) phải cho phép request cỡ đó, và ổ lưu trữ phải đủ chỗ. Video YouTube/Vimeo không chiếm dung lượng; BE chỉ gọi oEmbed của YouTube/Vimeo khi giảng viên dán liên kết (tắt bằng `VIDEO_LOOKUP_ENABLED=false`).
- **Neon miễn phí tự tạm dừng database sau vài phút không có truy vấn** và tự bật lại ở truy vấn kế tiếp (chậm thêm vài giây). Không cần bật tay, nhưng cộng với thời gian Render thức dậy thì lần mở đầu tiên có thể khá chậm. Dung lượng gói miễn phí có giới hạn; video và PDF không nằm trong DB nên không tốn chỗ này.
- **Dữ liệu mẫu và mật khẩu mẫu công khai.** Ai biết `GV001` / `12345678` đều đăng nhập được trang demo của bạn. Chỉ dùng dữ liệu giả, không đưa dữ liệu thật của sinh viên lên đây.
- **Tính năng AI** cần `OPENROUTER_API_KEY` và `VILAO_API_KEY` (không có thì dùng trợ lý theo luật). Thêm trong Render nếu cần.
- **Gemini** có điều kiện tài khoản riêng do Google đặt, không do server quyết định.
- **Chưa kiểm tra** trong lần chuẩn bị này: build thật hai image Docker (Docker trên máy chưa chạy), chạy trên Render, Vercel, Neon, và thử với tài khoản Claude, ChatGPT, Gemini thật. Phần đã kiểm tra: toàn bộ test BE và MCP, và chạy thử BE cùng MCP thật trên máy (đăng nhập OAuth, tắt rồi bật lại MCP, làm mới token, thu hồi từ trang web).

## Chạy cục bộ để thử

Chạy BE (`cd BE && ./mvnw spring-boot:run`), rồi chạy MCP theo `MCP/.env.example` (`cd MCP && npm ci && npm start`). Muốn thử việc lưu bền, chạy BE với PostgreSQL (`BE/docker-compose.yml` có sẵn một container Postgres) theo `BE/.env.example`.
