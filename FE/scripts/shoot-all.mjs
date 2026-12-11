// Chụp full-page mọi màn hình của mọi vai trò (đã đăng nhập) vào thư mục E2E_OUT.
import * as L from "./e2e-lib.mjs";
import { mkdirSync } from "node:fs";
const out = process.env.E2E_OUT ?? "shots-all"; mkdirSync(out, { recursive: true });
const c3 = (await L.apiAs("23110149", "GET", "/api/student/courses")).data.find((x) => x.code === "CSE301").id;
const plan = {
  "23110149": ["/sinh-vien/tong-quan", "/sinh-vien/khoa-hoc", "/sinh-vien/khoa-hoc/" + c3, "/sinh-vien/lop-truc-tiep", "/sinh-vien/ket-qua", "/sinh-vien/tro-ly-ai", "/sinh-vien/luyen-tap", "/sinh-vien/ho-so"],
  GV001: ["/giang-vien/tong-quan", "/giang-vien/khoa-hoc", "/giang-vien/khoa-hoc/__c", "/giang-vien/khoa-hoc/__c/gop-y", "/giang-vien/lop-truc-tiep", "/giang-vien/lop-truc-tiep/tao", "/giang-vien/theo-doi", "/giang-vien/phuc-khao", "/giang-vien/tro-ly-ai", "/giang-vien/cham-nhap", "/giang-vien/phan-tich", "/giang-vien/ket-noi-ai", "/giang-vien/ho-so"],
  TN001: ["/truong-nhom-hp/tong-quan", "/truong-nhom-hp/chuan-hoa", "/truong-nhom-hp/ket-noi-ai", "/truong-nhom-hp/ho-so"],
  TK001: ["/truong-khoa/tong-quan", "/truong-khoa/hoc-phan", "/truong-khoa/hoc-phan/tao", "/truong-khoa/ho-so"],
  ADMIN: ["/admin/tai-khoan", "/admin/nhac-han", "/admin/nhac-han/nhat-ky", "/admin/ho-so"],
};
const gv = (await L.apiAs("GV001", "GET", "/api/lecturer/courses")).data.find((x) => x.code === "CSE301").id;
let n = 0;
for (const [user, paths] of Object.entries(plan)) {
  await L.loginUI(user);
  for (const p0 of paths) {
    const p = p0.replace("__c", gv);
    await L.nav(p, 2800);
    const name = String(++n).padStart(2, "0") + p0.replace(/[^\w]+/g, "_");
    await L.fullShot(`${out}/${name}.png`);
  }
}
console.log("done", n);
L.close();
