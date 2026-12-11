# Bản Android của VJU Learning

App Android là chính FE React (thư mục `FE/`) được bọc bằng Capacitor 6, nên giao diện và chức năng giống bản web:
5 vai trò, 34 màn hình, slide PDF, video (tải lên và YouTube), làm bài, Hỏi trên lớp (mã và QR), phúc khảo, trợ lý AI,
xuất/nhập Excel. Thiết kế: `docs/superpowers/specs/2026-12-12-android-app-design.md`.

File cài sẵn: `FE/android/app/build/outputs/apk/debug/app-debug.apk` (debug, ký bằng khóa debug, ~9 MB, Android 5.1 trở lên).

## Demo nhanh (emulator hoặc máy thật)

1. **Chạy backend có dữ liệu demo** (cần JDK 17+, Maven wrapper có sẵn). Dữ liệu: 4 khóa học, CSE301 có 36 sinh viên và 6 bài,
   phiên Hỏi trên lớp mã `518362`, phúc khảo, góp ý.
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\run-demo-be.ps1 -Reset
   ```
   Lần đầu mất khoảng 1–2 phút. Cổng mặc định 8081, mở cho cả mạng LAN. Chạy lại không có `-Reset` thì giữ dữ liệu.
2. **Cài app**: kéo `FE/android/app/build/outputs/apk/debug/app-debug.apk` vào emulator, hoặc `adb install -r AndroidApp\VJU-Learning-demo.apk`.
3. **Trỏ app tới backend** (màn đăng nhập, dòng "Máy chủ: … · Đổi" ở cuối):
   - Emulator: `http://10.0.2.2:8081` (đã là mặc định của APK).
   - Máy thật cùng Wi-Fi: `http://<IP máy tính>:8081` (xem bằng `ipconfig`). Cho phép cổng 8081 qua tường lửa Windows nếu bị chặn.
   - Backend đã deploy (vd. Render): `https://…`; phải có `https://localhost`, `http://localhost` trong `LMS_CORS_ORIGINS`.
4. **Đăng nhập** (mật khẩu `12345678`): sinh viên `23110149`, giảng viên `GV001`, trưởng nhóm HP `TN001`, trưởng khoa `TK001`,
   admin `ADMIN`. Tài khoản `23110199` bắt buộc đặt mật khẩu mới ở lần đầu, `23110158` bị khóa.

Kịch bản gợi ý: GV001 mở "Lớp học trực tiếp" → phiên 518 362 → Bắt đầu; trên một máy khác đăng nhập 23110149 → "Lớp học trực tiếp"
→ nhập mã `518362`. Sinh viên mở CSE301 → Bài 1 xem slide/video, làm "Bài tập trước lớp". GV001 → "Theo dõi & bảng điểm" → Xuất Excel
(hiện hộp chia sẻ của Android). TK001 tạo khóa học, thêm sinh viên bằng Excel. ADMIN quản lý tài khoản.

## Build lại APK

Cần Node 20+, JDK 17+, Android SDK (platform 34, build-tools 34.0.0; đặt `ANDROID_HOME`). Máy này đã cài ở
`%LOCALAPPDATA%\Android\Sdk`.

```powershell
cd FE
npm ci
npm run android:build      # build web (mode android) → cap sync → gradle assembleDebug
```

APK nằm ở `FE/android/app/build/outputs/apk/debug/app-debug.apk`. Địa chỉ BE mặc định lúc build lấy từ `FE/.env.android`
(`VITE_API_BASE`); người dùng đổi được trong app. Mở dự án bằng Android Studio: `npx cap open android`.

Kiểm tra tràn ngang trên mọi màn hình ngay trong WebView (app đang mở trên emulator):
```powershell
adb forward tcp:9333 localabstract:webview_devtools_remote_<pid>   # pid xem bằng: adb shell cat /proc/net/unix | findstr webview_devtools
node scripts\mobile-overflow-check.mjs http://10.0.2.2:8081
```

Chạy bộ test đầu-cuối trong chính app (cần BE demo mới reset bằng `-Reset`, emulator đang mở app, đã `adb forward` như trên):
```powershell
cd FE
node scripts\e2e-student.mjs; node scripts\e2e-lecturer.mjs; node scripts\e2e-others.mjs
```
Gồm 73 bước cho 5 vai trò (đăng nhập qua màn hình thật, xem slide/video, làm bài, Hỏi trên lớp giữa giảng viên và sinh viên,
phúc khảo, xuất Excel, tạo khóa học, quản lý tài khoản, phân quyền, nút Back). Ảnh chụp từng bước lưu ở `E2E_OUT` (mặc định `e2e-shots/`).
Các phiên Hỏi trên lớp/bài đã nộp là trạng thái dữ liệu, nên chạy lại cần reset BE.

## Khác bản web

- Menu trái thành ngăn trượt (nút ☰); hộp thoại thành tấm trượt từ dưới; chuông/menu tài khoản là tấm nổi sát mép.
  Mọi thứ khác (màu, chữ, thẻ, bảng) giữ nguyên. CSS riêng: `FE/src/styles/mobile.css`.
- Tải/mở tệp và xuất Excel đi qua hộp chia sẻ của Android (xem, lưu vào Drive/Tệp, gửi đi): `FE/src/shared/native.ts`.
- Nút Back: đóng hộp thoại/menu trước, rồi lùi màn, ở màn gốc thì thoát app.
- Token đăng nhập lưu bền (localStorage) nên mở lại app vẫn còn phiên; hết hạn/401 thì tự về màn đăng nhập.
- Trang chạy ở `http://localhost` (không phải https) để phát được video tải lên từ BE http; YouTube và PDF đã thử trên WebView Chrome 113.
- pdf.js dùng bản `legacy` và có polyfill `Promise.withResolvers` để chạy trên WebView cũ.

## Giới hạn đã biết

- APK là bản debug; phát hành Play Store cần ký release, đổi `appId` nếu cần. Chưa có thông báo đẩy.
- Mã QR của phiên trực tiếp trong app trỏ tới `VITE_PUBLIC_WEB_URL` (mặc định `https://vju-learning.vercel.app`), vì trong app
  không có địa chỉ web công khai; sinh viên vẫn nhập mã 6 số được.
- Máy chủ Render gói free "ngủ": lần đăng nhập đầu có thể mất 30–60 giây (app hiện "Đang kết nối máy chủ…").

## Đồng bộ với bản web

**Gốc code là thư mục `a/AI-Integrated-Learning-Management-System-main`** (bản mới nhất của nhóm). Web và app đều phải bám vào đó:
`BE/`, `MCP/`, `test-data/` giữ y hệt `a/`; `FE/src` giống `a/` trừ phần riêng của Android liệt kê dưới đây.
Kiểm tra độ lệch bất kỳ lúc nào (chỉ nên thấy các file Android):

```powershell
$a = "a\AI-Integrated-Learning-Management-System-main"
git diff --no-index --stat --ignore-space-at-eol $a\FE\src FE\src
git diff --no-index --stat --ignore-space-at-eol $a\BE\src BE\src
```

Bản Android dùng chung 100% mã `FE/src` và backend `BE/` với bản web, nên mọi chức năng và dữ liệu giống nhau.
Phần riêng của Android chỉ gồm:

- Mã chỉ chạy trong app: `src/shared/native.ts`, `selectDropdown.ts`, `responsiveTables.ts`, `src/api/base.ts`, `src/polyfills.ts`, thư mục `android/`.
- CSS chỉ áp trên màn nhỏ: `src/styles/mobile.css` (nằm trong `@media`, trừ danh sách xổ xuống của ô chọn, chỉ xuất hiện trong app).
- Một số dòng gọi vào `native.ts` ở các file dùng chung (lưu/mở tệp, sao chép, nút Back). Trên trình duyệt chúng giữ nguyên hành vi web.

Khi nhóm cập nhật code web: chép `FE/src`, `BE/` mới vào, giữ lại các file riêng ở trên, áp lại các dòng gọi `native.ts`,
rồi chạy `npm run android:build` và bộ kiểm thử trong mục trên. Đừng sửa giao diện chỉ cho mobile bằng cách đổi logic dùng chung.
