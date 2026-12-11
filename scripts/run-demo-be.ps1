<#
 Chạy backend với dữ liệu demo đầy đủ (4 khóa học, CSE301 có 36 sinh viên và 6 bài, phiên Hỏi trên lớp mã 518362,
 phúc khảo, góp ý...) trên H2 dạng tệp, để app Android demo được mọi vai trò.
 Dữ liệu demo nằm trong BE/src/test (DemoCourseFixture) nên chạy 2 lượt: lượt 1 tạo 54 tài khoản, lượt 2 nạp khóa học.
 Dùng:  powershell -ExecutionPolicy Bypass -File scripts\run-demo-be.ps1 [-Port 8081] [-Reset]
 Dừng:  Ctrl+C. Mặc định mở cổng cho cả mạng LAN để điện thoại thật nối được (http://<IP máy tính>:8081).
#>
param([int]$Port = 8081, [switch]$Reset)
$ErrorActionPreference = "Stop"
$be = Join-Path (Split-Path $PSScriptRoot -Parent) "BE"
Set-Location $be
$mvn = Join-Path $be "mvnw.cmd"

& $mvn -q test-compile   # luôn biên dịch lại để theo kịp code mới
if (-not (Test-Path "target/cp.txt")) { & $mvn -q dependency:build-classpath "-Dmdep.includeScope=test" "-Dmdep.outputFile=target/cp.txt" }
$deps = Get-Content "target/cp.txt" -Raw
$db = "target/demo-db"
if ($Reset) { Remove-Item "$db*" -Force -ErrorAction SilentlyContinue; Remove-Item "target/demo-storage" -Recurse -Force -ErrorAction SilentlyContinue }

$env:LMS_CORS_ORIGINS = "http://127.0.0.1:5173,http://localhost:5173,http://localhost,https://localhost,capacitor://localhost"
$common = @("--spring.profiles.active=dev", "--server.port=$Port", "--spring.datasource.url=jdbc:h2:file:./$db;MODE=PostgreSQL;AUTO_SERVER=TRUE",
            "--lms.storage.root=./target/demo-storage", "--lms.video.lookup-enabled=false")

if (-not (Test-Path "$db.mv.db")) {
  Write-Host "Lượt 1/2: tạo tài khoản..."
  $log = "target/demo-pass1.log"
  $p = Start-Process java -ArgumentList (@("-cp", "`"target/classes;$deps`"", "vn.edu.vju.lms.LmsApplication") + $common) -PassThru -WindowStyle Hidden -RedirectStandardOutput $log -RedirectStandardError "$log.err"
  for ($i = 0; $i -lt 120; $i++) { Start-Sleep 2; if ((Test-Path $log) -and (Select-String -Path $log -Pattern "Demo data loaded" -Quiet)) { break } }
  Stop-Process -Id $p.Id -Force
  Start-Sleep 3
}
Write-Host "Lượt 2/2: nạp khóa học và chạy trên cổng $Port. Tài khoản mẫu mật khẩu 12345678: 23110149, GV001, TN001, TK001, ADMIN."
& java -cp "target/classes;target/test-classes;$deps" vn.edu.vju.lms.LmsApplication @common
