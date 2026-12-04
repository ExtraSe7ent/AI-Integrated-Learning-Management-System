import { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { Eye, EyeOff, LifeBuoy, Lock } from "lucide-react";
import { authApi } from "../api/endpoints";
import { ApiError } from "../api/client";
import { ROLE_HOME, useAccount } from "./AccountProvider";
import { Field, Modal } from "./UI";
import { initials } from "./format";

/** Đăng nhập (mục 1.1, Hình 1 – 3) và hộp "Khôi phục tài khoản" (Hình 6). */
export function DangNhap() {
  const { account, login } = useAccount();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [show, setShow] = useState(false);
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);
  const [recover, setRecover] = useState(false);

  if (account) return <Navigate to={account.mustChange ? "/dat-mat-khau" : ROLE_HOME[account.role]} replace />;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      const me = await login(username.trim(), password);
      navigate(me.mustChange ? "/dat-mat-khau" : ROLE_HOME[me.role], { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Không đăng nhập được.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <section className="intro">
        <img className="lotus" src="/brand/lotus.svg" alt="" />
        <img className="cherry" src="/brand/cherry-blossom.svg" alt="" />
        <img className="brand-logo" src="/brand/vju-long.jpg" alt="Vietnam Japan University" />
        <div className="hero">
          <div className="script">Hệ thống LMS VJU</div>
          <p className="lead">
            Nơi sinh viên học tập, giảng viên chia sẻ kiến thức và theo dõi khóa học.
          </p>
        </div>
        <div className="support">
          <LifeBuoy size={20} className="red" style={{ flexShrink: 0 }} />
          <div>
            <div className="strong" style={{ fontSize: 14 }}>Cần hỗ trợ đăng nhập?</div>
            <div className="small" style={{ color: "#5c554e" }}>Liên hệ quản trị viên VJU Learning để được cấp hoặc đặt lại mật khẩu.</div>
          </div>
        </div>
      </section>
      <section className="form">
        <form onSubmit={submit} noValidate>
          <h1>Đăng nhập</h1>
          <p className="muted mb">Dùng tài khoản do nhà trường cấp.</p>
          <div className="stack">
            <Field label="Mã tài khoản">
              <input
                className={`input ${error ? "invalid" : ""}`}
                placeholder="Nhập mã tài khoản"
                value={username}
                autoComplete="username"
                onChange={(e) => setUsername(e.target.value)}
              />
            </Field>
            <Field label="Mật khẩu">
              <div style={{ position: "relative" }}>
                <input
                  className={`input ${error ? "invalid" : ""}`}
                  type={show ? "text" : "password"}
                  placeholder="Nhập mật khẩu"
                  value={password}
                  autoComplete="current-password"
                  onChange={(e) => setPassword(e.target.value)}
                />
                <button
                  type="button"
                  className="btn ghost sm"
                  style={{ position: "absolute", right: 4, top: 4 }}
                  onClick={() => setShow((s) => !s)}
                  aria-label={show ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
                >
                  {show ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </Field>
            <div style={{ textAlign: "right" }}>
              <button type="button" className="link small" onClick={() => setRecover(true)}>
                Quên mật khẩu?
              </button>
            </div>
            {error && (
              <div className="notice red" role="alert">
                <Lock size={16} /> {error}
              </div>
            )}
            <button className="btn primary block" disabled={busy || !username || !password}>
              Đăng nhập
            </button>
          </div>
        </form>
      </section>
      {recover && (
        <Modal title="Khôi phục tài khoản" onClose={() => setRecover(false)}>
          <p className="muted">
            Hệ thống không tự gửi email đặt lại mật khẩu. Hãy liên hệ quản trị viên VJU Learning để được đặt lại mật khẩu. Sau khi
            được đặt lại, đăng nhập bằng mật khẩu tạm và tạo mật khẩu mới.
          </p>
          <div className="actions">
            <button className="btn primary" onClick={() => setRecover(false)}>
              Đã hiểu
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
}

/** Đặt mật khẩu mới khi đăng nhập lần đầu hoặc sau khi Admin đặt lại (mục 1.2, Hình 4 – 5). */
export function DatMatKhau() {
  const { account, setAccount, logout, ready } = useAccount();
  const navigate = useNavigate();
  const [next, setNext] = useState("");
  const [again, setAgain] = useState("");
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);
  if (!ready) return null;
  if (!account) return <Navigate to="/dang-nhap" replace />;
  if (!account.mustChange) return <Navigate to={ROLE_HOME[account.role]} replace />;
  const mismatch = again.length > 0 && next !== again;
  const short = next.length > 0 && next.length < 8;

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    if (next !== again) {
      setError("Mật khẩu nhập lại chưa khớp.");
      return;
    }
    setBusy(true);
    try {
      const me = await authApi.changePassword(next, again);
      setAccount(me);
      navigate(ROLE_HOME[me.role], { replace: true });
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <section className="intro">
        <img src="/brand/vju-long.jpg" alt="Vietnam Japan University" />
        <div className="script">Hệ thống LMS VJU</div>
        <div />
      </section>
      <section className="form">
        <form onSubmit={save} noValidate>
          <h1>Đặt mật khẩu mới</h1>
          <p className="muted mb">Đây là lần đăng nhập đầu tiên. Hãy tạo mật khẩu riêng.</p>
          <div className="stack">
            <Field label="Mật khẩu mới" error={short ? "Ít nhất 8 ký tự." : undefined} hint="Ít nhất 8 ký tự.">
              <input className={`input ${short ? "invalid" : ""}`} type="password" value={next} onChange={(e) => setNext(e.target.value)} />
            </Field>
            <Field label="Nhập lại mật khẩu" error={mismatch ? "Mật khẩu nhập lại chưa khớp." : undefined}>
              <input
                className={`input ${mismatch ? "invalid" : ""}`}
                type="password"
                value={again}
                onChange={(e) => setAgain(e.target.value)}
              />
            </Field>
            {error && !mismatch && <div className="notice red">{error}</div>}
            <button className="btn primary block" disabled={busy || next.length < 8 || !again || mismatch}>
              Lưu mật khẩu
            </button>
            <button
              type="button"
              className="btn ghost block"
              onClick={() => {
                logout();
                navigate("/dang-nhap");
              }}
            >
              Quay lại đăng nhập
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}

/** Hồ sơ cá nhân (mục 1.3, Hình 7): chỉ xem, các dòng đều có biểu tượng khóa. */
export function HoSo() {
  const { account } = useAccount();
  if (!account) return null;
  const lines: [string, string | undefined][] =
    account.role === "sinh-vien"
      ? [
          ["Họ và tên", account.name],
          ["Email", account.email],
          ["Mã sinh viên", account.id],
          ["Ngành học", account.major],
        ]
      : account.role === "giang-vien"
        ? [
            ["Tên giảng viên", account.name],
            ["Đơn vị", account.unit],
            ["Email", account.email],
            ["Trạng thái", account.active ? "Đang hoạt động" : "Vô hiệu hóa"],
          ]
        : [
            ["Họ và tên", account.name],
            ["Email", account.email],
            ["Đơn vị", account.unit],
            ["Trạng thái", account.active ? "Đang hoạt động" : "Vô hiệu hóa"],
          ];
  return (
    <>
      <div className="page-head">
        <h1>Hồ sơ cá nhân</h1>
      </div>
      <div className="card profile-card">
        <div className="row mb">
          <span className="avatar lg">{initials(account.name)}</span>
          <div>
            <h2>{account.name}</h2>
            <div className="row mt-s">
              <span className="muted">{account.roleLabel}</span>
              <span className="badge dot green">Đang hoạt động</span>
            </div>
          </div>
        </div>
        {lines.map(([k, v]) => (
          <div className="profile-line" key={k}>
            <span className="k">{k}</span>
            <span className="v">{v ?? "–"}</span>
            <Lock size={15} className="muted" aria-label="Chỉ xem" />
          </div>
        ))}
      </div>
    </>
  );
}
