import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { NhacHan, NhatKyNhacHan } from "./admin/NhacHan";
import { QuanLyTaiKhoan } from "./admin/QuanLyTaiKhoan";
import { ChamNhap } from "./giang-vien/ChamNhap";
import { GopYHocLieu } from "./giang-vien/GopY";
import { DanhSachPhien, DieuKhienPhien, KetQuaPhien, TaoPhien } from "./giang-vien/HoiTrenLop";
import { KhoaGiangDay, NoiDungKhoaHocGV } from "./giang-vien/KhoaGiangDay";
import { PhanTich } from "./giang-vien/PhanTich";
import { ChiTietPhucKhao, PhucKhao } from "./giang-vien/PhucKhao";
import { TheoDoi } from "./giang-vien/TheoDoi";
import { TroLyAIGiangVien } from "./giang-vien/TroLyAI";
import { TongQuanGiangVien } from "./giang-vien/TongQuan";
import { KetQua } from "./sinh-vien/KetQua";
import { KhoaHoc } from "./sinh-vien/KhoaHoc";
import { NhapMa, PhienTrucTiep } from "./sinh-vien/LopTrucTiep";
import { LuyenTap } from "./sinh-vien/LuyenTap";
import { NoiDungKhoaHoc, XemNhuSinhVien } from "./sinh-vien/NoiDungKhoaHoc";
import { TongQuan } from "./sinh-vien/TongQuan";
import { TroLyAI } from "./sinh-vien/TroLyAI";
import { ChiTietKhoaHoc } from "./truong-khoa/ChiTietKhoaHoc";
import { HocPhan, TaoKhoaHoc } from "./truong-khoa/HocPhan";
import { TongQuanKhoa } from "./truong-khoa/TongQuan";
import { ChuanHoa, ChuanHoaHocLieu } from "./truong-nhom-hp/ChuanHoa";
import { TongQuanTruongNhom } from "./truong-nhom-hp/TongQuan";
import { DangNhap, DatMatKhau, HoSo } from "./shared/Account";
import { KetNoiAgent } from "./shared/KetNoiAgent";
import { AccountProvider, ROLE_HOME, useAccount } from "./shared/AccountProvider";
import { RoleLayout } from "./shared/Layout";
import { ToastProvider } from "./shared/UI";
import { useAndroidBack } from "./shared/native";

function Home() {
  const { account, ready } = useAccount();
  if (!ready) return null;
  return <Navigate to={account ? ROLE_HOME[account.role] : "/dang-nhap"} replace />;
}

function BackHandler() {
  useAndroidBack();
  return null;
}

export default function App() {
  return (
    <ToastProvider>
      <BrowserRouter>
        <AccountProvider>
          <BackHandler />
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/dang-nhap" element={<DangNhap />} />
            <Route path="/dat-mat-khau" element={<DatMatKhau />} />

            <Route path="/sinh-vien" element={<RoleLayout role="sinh-vien" />}>
              <Route index element={<Navigate to="tong-quan" replace />} />
              <Route path="tong-quan" element={<TongQuan />} />
              <Route path="khoa-hoc" element={<KhoaHoc />} />
              <Route path="khoa-hoc/:courseId" element={<NoiDungKhoaHoc />} />
              <Route path="lop-truc-tiep" element={<NhapMa />} />
              <Route path="lop-truc-tiep/:sessionId" element={<PhienTrucTiep />} />
              <Route path="ket-qua" element={<KetQua />} />
              <Route path="tro-ly-ai" element={<TroLyAI />} />
              <Route path="luyen-tap" element={<LuyenTap />} />
              <Route path="ho-so" element={<HoSo />} />
            </Route>

            <Route path="/giang-vien" element={<RoleLayout role="giang-vien" />}>
              <Route index element={<Navigate to="tong-quan" replace />} />
              <Route path="tong-quan" element={<TongQuanGiangVien />} />
              <Route path="khoa-hoc" element={<KhoaGiangDay />} />
              <Route path="khoa-hoc/:courseId" element={<NoiDungKhoaHocGV />} />
              <Route path="khoa-hoc/:courseId/gop-y" element={<GopYHocLieu />} />
              <Route path="xem-nhu-sinh-vien/:lessonId" element={<XemNhuSinhVien />} />
              <Route path="lop-truc-tiep" element={<DanhSachPhien />} />
              <Route path="lop-truc-tiep/tao" element={<TaoPhien />} />
              <Route path="lop-truc-tiep/:id" element={<DieuKhienPhien />} />
              <Route path="lop-truc-tiep/:id/ket-qua" element={<KetQuaPhien />} />
              <Route path="theo-doi" element={<TheoDoi />} />
              <Route path="phuc-khao" element={<PhucKhao />} />
              <Route path="phuc-khao/:id" element={<ChiTietPhucKhao />} />
              <Route path="tro-ly-ai" element={<TroLyAIGiangVien />} />
              <Route path="cham-nhap" element={<ChamNhap />} />
              <Route path="phan-tich" element={<PhanTich />} />
              <Route path="ket-noi-ai" element={<KetNoiAgent />} />
              <Route path="ho-so" element={<HoSo />} />
            </Route>

            <Route path="/truong-nhom-hp" element={<RoleLayout role="truong-nhom-hp" />}>
              <Route index element={<Navigate to="tong-quan" replace />} />
              <Route path="tong-quan" element={<TongQuanTruongNhom />} />
              <Route path="chuan-hoa" element={<ChuanHoa />} />
              <Route path="chuan-hoa/:courseId" element={<ChuanHoaHocLieu />} />
              <Route path="ket-noi-ai" element={<KetNoiAgent />} />
              <Route path="ho-so" element={<HoSo />} />
            </Route>

            <Route path="/truong-khoa" element={<RoleLayout role="truong-khoa" />}>
              <Route index element={<Navigate to="tong-quan" replace />} />
              <Route path="tong-quan" element={<TongQuanKhoa />} />
              <Route path="hoc-phan" element={<HocPhan />} />
              <Route path="hoc-phan/tao" element={<TaoKhoaHoc />} />
              <Route path="hoc-phan/:courseId" element={<ChiTietKhoaHoc />} />
              <Route path="ho-so" element={<HoSo />} />
            </Route>

            <Route path="/admin" element={<RoleLayout role="admin" />}>
              <Route index element={<Navigate to="tai-khoan" replace />} />
              <Route path="tai-khoan" element={<QuanLyTaiKhoan />} />
              <Route path="nhac-han" element={<NhacHan />} />
              <Route path="nhac-han/nhat-ky" element={<NhatKyNhacHan />} />
              <Route path="ho-so" element={<HoSo />} />
            </Route>

            <Route path="*" element={<Home />} />
          </Routes>
        </AccountProvider>
      </BrowserRouter>
    </ToastProvider>
  );
}
