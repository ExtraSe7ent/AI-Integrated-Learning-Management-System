import * as L from "./e2e-lib.mjs";
await L.loginUI("GV001"); await L.nav("/giang-vien/theo-doi", 2500);
await L.click("^Bảng điểm", "button, [role=tab]"); await L.sleep(2500);
await L.fullShot(process.env.E2E_OUT + "/grade.png");
await L.click("Hiện điểm từng bài", "button"); await L.sleep(1500);
await L.fullShot(process.env.E2E_OUT + "/grade2.png");
L.close();
