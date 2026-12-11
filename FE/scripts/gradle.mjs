// Chạy Gradle wrapper trong FE/android bằng java trực tiếp (tránh lỗi cmd với đường dẫn có dấu ngoặc).
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import path from "node:path";

const dir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../android");
const args = process.argv.slice(2);
const result = spawnSync(
  "java",
  ["-Dorg.gradle.appname=gradlew", "-classpath", path.join(dir, "gradle/wrapper/gradle-wrapper.jar"), "org.gradle.wrapper.GradleWrapperMain", ...(args.length ? args : ["assembleDebug"])],
  { cwd: dir, stdio: "inherit" },
);
process.exit(result.status ?? 1);
