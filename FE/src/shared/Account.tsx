import { useEffect, useState, type ReactNode } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { Check, CircleAlert, Eye, EyeOff, LifeBuoy, LoaderCircle, Lock, TriangleAlert } from "lucide-react";
import { authApi } from "../api/endpoints";
import { ApiError } from "../api/client";
import { getApiBase, setApiBase } from "../api/base";
import { Modal } from "./UI";
import { useBackClose } from "./native";
import { ROLE_HOME, useAccount } from "./AccountProvider";
import { initials } from "./format";

/** Cột trái của các màn Auth (Figma "01 · Tài khoản" → Story panel). */
function AuthStory() {
  return (
    <section className="intro">
      <img className="lotus" src="/brand/lotus.svg" alt="" />
      <img className="cherry" src="/brand/cherry-blossom.svg" alt="" />
      <img className="brand-logo" src="/brand/vju-long.jpg" alt="Vietnam Japan University" />
      <div className="hero">
        <div className="script">Hệ thống LMS VJU</div>
        <p className="lead">Nơi sinh viên học tập, giảng viên chia sẻ kiến thức và theo dõi khóa học.</p>
      </div>
      <div className="support">
        <LifeBuoy size={20} className="red" style={{ flexShrink: 0 }} />
        <div>
          <div className="support-title">Cần hỗ trợ đăng nhập?</div>
          <div className="support-text">Liên hệ quản trị viên VJU Learning để được cấp hoặc đặt lại mật khẩu.</div>
        </div>
      </div>
    </section>
  );
}

/** Ô nhập của màn Auth (Figma component "Field": Default / Filled / Focus / Error). */
function AuthField({
  id,
  label,
  value,
  onChange,
  placeholder,
  password,
  autoComplete,
  helper,
  error,
  aside,
}: {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  password?: boolean;
  autoComplete?: string;
  helper?: string;
  error?: string;
  aside?: ReactNode;
}) {
  const [show, setShow] = useState(false);
  return (
    <div className="auth-field">
      <label htmlFor={id}>{label}</label>
      <div className={`auth-input ${error ? "invalid" : ""}`}>
        <input
          id={id}
          type={password && !show ? "password" : "text"}
          placeholder={placeholder}
          value={value}
          autoComplete={autoComplete}
          aria-invalid={error ? true : undefined}
          aria-describedby={`${id}-helper`}
          onChange={(e) => onChange(e.target.value)}
        />
        {password && (
          <button type="button" className="toggle" onClick={() => setShow((s) => !s)} aria-label={show ? "Ẩn mật khẩu" : "Hiện mật khẩu"}>
            {show ? <EyeOff size={20} /> : <Eye size={20} />}
          </button>
        )}
      </div>
      <div className="auth-helper" id={`${id}-helper`}>
        {error ? (
          <span className="error">
            <CircleAlert size={16} />
            {error}
          </span>
        ) : (
          <span>{helper}</span>
        )}
        {aside}
      </div>
    </div>
  );
}

type AuthNotice = { tone: "error" | "warning"; title: string; message: string };

/** Thông báo trong Status slot (Figma component "Alert": Error / Warning). */
function AuthAlert({ notice }: { notice: AuthNotice }) {
  const Icon = notice.tone === "warning" ? TriangleAlert : CircleAlert;
  return (
    <div className={`auth-alert ${notice.tone}`} role="alert">
      <Icon size={20} />
      <div>
        <div className="title">{notice.title}</div>
        <div>{notice.message}</div>
      </div>
    </div>
  );
}

function loginNotice(err: unknown): AuthNotice {
  if (err instanceof ApiError && err.code === "LOCKED") {
    return { tone: "warning", title: "Tài khoản đang bị khóa", message: "Liên hệ phòng Đào tạo để được mở khóa." };
  }
  if (err instanceof ApiError && (err.status === 0 || err.status >= 500)) {
    return { tone: "error", title: "Không kết nối được máy chủ", message: "Hãy thử lại sau ít phút." };
  }
  if (err instanceof ApiError && (err.code === "INVALID" || err.status === 401)) {
    return { tone: "error", title: "Không đăng nhập được", message: "Mã tài khoản hoặc mật khẩu chưa đúng." };
  }
  return { tone: "error", title: "Không đăng nhập được", message: err instanceof Error ? err.message : "Vui lòng thử lại." };
}

/** Hộp thoại "Khôi phục tài khoản" (Figma 07): không có nút đóng, chỉ có "Đã hiểu". */
function RecoverDialog({ onClose }: { onClose: () => void }) {
  useBackClose(onClose);
  useEffect(() => {
    const key = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [onClose]);
  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="auth-dialog" role="dialog" aria-modal="true" aria-labelledby="recover-title">
        <h2 id="recover-title">Khôi phục tài khoản</h2>
        <p>Hãy liên hệ quản trị viên VJU Learning để được đặt lại mật khẩu. Sau khi được đặt lại, bạn đăng nhập và tạo mật khẩu mới.</p>
        <button type="button" className="auth-btn" onClick={onClose} autoFocus>
          Đã hiểu
        </button>
      </div>
    </div>
  );
}

/** Đổi địa chỉ máy chủ (chỉ hiện ở bản Android) để demo với BE chạy trên máy hoặc trên cloud. */
function ServerDialog({ onClose }: { onClose: () => void }) {
  const [value, setValue] = useState(getApiBase());
  return (
    <Modal title="Địa chỉ máy chủ" onClose={onClose}>
      <p className="muted">Ví dụ: https://vju-lms-backend.onrender.com hoặc http://10.0.2.2:8080 (emulator nối BE trên máy tính). Để trống để dùng địa chỉ mặc định.</p>
      <input className="input" value={value} onChange={(e) => setValue(e.target.value)} placeholder="https://…" autoCapitalize="off" autoCorrect="off" />
      <div className="actions">
        <button className="btn" onClick={onClose}>Hủy</button>
        <button
          className="btn primary"
          onClick={() => {
            setApiBase(value);
            window.location.reload();
          }}
        >
          Lưu
        </button>
      </div>
    </Modal>
  );
}

/** Đăng nhập (Figma 01 – 07). */
export function DangNhap() {
  const { account, login } = useAccount();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [missing, setMissing] = useState<{ username?: boolean; password?: boolean }>({});
  const [notice, setNotice] = useState<AuthNotice>();
  const [busy, setBusy] = useState(false);
  const [recover, setRecover] = useState(false);
  const [slow, setSlow] = useState(false);
  const [server, setServer] = useState(false);

  useEffect(() => {
    if (!busy) return setSlow(false);
    const timer = setTimeout(() => setSlow(true), 4000);
    return () => clearTimeout(timer);
  }, [busy]);

  if (account) return <Navigate to={account.mustChange ? "/dat-mat-khau" : ROLE_HOME[account.role]} replace />;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const empty = { username: !username.trim(), password: !password };
    setMissing(empty);
    setNotice(undefined);
    if (empty.username || empty.password) return;
    setBusy(true);
    try {
      const me = await login(username.trim(), password);
      navigate(me.mustChange ? "/dat-mat-khau" : ROLE_HOME[me.role], { replace: true });
    } catch (err) {
      setNotice(loginNotice(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <AuthStory />
      <section className="form">
        <form className="auth-column" onSubmit={submit} noValidate>
          <div className="auth-heading">
            <h1>Đăng nhập</h1>
            <p>Dùng tài khoản do nhà trường cấp.</p>
          </div>
          <div>
            <AuthField
              id="login-username"
              label="Mã tài khoản"
              placeholder="Nhập mã tài khoản"
              autoComplete="username"
              value={username}
              onChange={(v) => {
                setUsername(v);
                if (missing.username) setMissing((m) => ({ ...m, username: false }));
              }}
              error={missing.username ? "Nhập mã tài khoản." : undefined}
            />
            <AuthField
              id="login-password"
              label="Mật khẩu"
              placeholder="Nhập mật khẩu"
              autoComplete="current-password"
              password
              value={password}
              onChange={(v) => {
                setPassword(v);
                if (missing.password) setMissing((m) => ({ ...m, password: false }));
              }}
              error={missing.password ? "Nhập mật khẩu." : undefined}
              aside={
                <button type="button" className="auth-link" onClick={() => setRecover(true)}>
                  Quên mật khẩu?
                </button>
              }
            />
          </div>
          <div className="auth-actions">
            <button className="auth-btn" disabled={busy} aria-busy={busy}>
              {busy ? (
                <>
                  <LoaderCircle size={20} className="spin" />
                  {slow ? "Đang kết nối máy chủ, vui lòng chờ…" : "Đang đăng nhập…"}
                </>
              ) : (
                "Đăng nhập"
              )}
            </button>
            <div className="auth-status">{notice && <AuthAlert notice={notice} />}</div>
          </div>
          {getApiBase() !== "" || /^https?:\/\/localhost$/.test(window.location.origin) ? (
            <button type="button" className="auth-link" style={{ marginTop: 12 }} onClick={() => setServer(true)}>
              Máy chủ: {getApiBase() || "mặc định"} · Đổi
            </button>
          ) : null}
        </form>
      </section>
      {recover && <RecoverDialog onClose={() => setRecover(false)} />}
      {server && <ServerDialog onClose={() => setServer(false)} />}
    </div>
  );
}

/** Đặt mật khẩu mới khi đăng nhập lần đầu hoặc sau khi Admin đặt lại (Figma 08 – 10). */
export function DatMatKhau() {
  const { account, setAccount, logout, ready } = useAccount();
  const navigate = useNavigate();
  const [next, setNext] = useState("");
  const [again, setAgain] = useState("");
  const [tooShort, setTooShort] = useState(false);
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);
  if (!ready) return null;
  if (!account) return <Navigate to="/dang-nhap" replace />;

  if (done) {
    return (
      <div className="login">
        <AuthStory />
        <section className="form">
          <div className="auth-column">
            <div className="auth-success">
              <span className="badge-ok">
                <Check size={28} />
              </span>
              <div className="auth-heading center">
                <h1>Đã đặt mật khẩu mới</h1>
                <p>Bạn có thể vào VJU Learning ngay bây giờ.</p>
              </div>
            </div>
            <div className="auth-actions">
              <button type="button" className="auth-btn" onClick={() => navigate(ROLE_HOME[account.role], { replace: true })} autoFocus>
                Vào VJU Learning
              </button>
            </div>
          </div>
        </section>
      </div>
    );
  }

  if (!account.mustChange) return <Navigate to={ROLE_HOME[account.role]} replace />;
  const mismatch = again.length > 0 && next !== again;

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(undefined);
    const short = next.length < 8;
    setTooShort(short);
    if (short || mismatch || !again) {
      if (!again && !short) setError("Hãy nhập lại mật khẩu mới.");
      return;
    }
    setBusy(true);
    try {
      const me = await authApi.changePassword(next, again);
      setAccount(me);
      setDone(true);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <AuthStory />
      <section className="form">
        <form className="auth-column" onSubmit={save} noValidate>
          <div className="auth-heading">
            <h1>Đặt mật khẩu mới</h1>
            <p>Đây là lần đăng nhập đầu tiên. Hãy tạo mật khẩu riêng.</p>
          </div>
          <div>
            <AuthField
              id="new-password"
              label="Mật khẩu mới"
              placeholder="Nhập mật khẩu mới"
              autoComplete="new-password"
              password
              value={next}
              onChange={(v) => {
                setNext(v);
                if (tooShort && v.length >= 8) setTooShort(false);
              }}
              helper="Ít nhất 8 ký tự."
              error={tooShort ? "Ít nhất 8 ký tự." : undefined}
            />
            <AuthField
              id="new-password-again"
              label="Nhập lại mật khẩu"
              placeholder="Nhập lại mật khẩu mới"
              autoComplete="new-password"
              password
              value={again}
              onChange={setAgain}
              error={mismatch ? "Mật khẩu nhập lại chưa khớp." : undefined}
            />
          </div>
          <div className="auth-actions">
            <button className="auth-btn" disabled={busy} aria-busy={busy}>
              {busy ? (
                <>
                  <LoaderCircle size={20} className="spin" />
                  Đang lưu…
                </>
              ) : (
                "Lưu mật khẩu"
              )}
            </button>
            {error && <AuthAlert notice={{ tone: "error", title: "Không lưu được mật khẩu", message: error }} />}
            <button
              type="button"
              className="auth-link center"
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
        <div className="profile-head">
          <span className="avatar">{initials(account.name)}</span>
          <div>
            <h2>{account.name}</h2>
            <div className="row mt-s" style={{ gap: 8 }}>
              <span className="tag red">{account.roleLabel}</span>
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
