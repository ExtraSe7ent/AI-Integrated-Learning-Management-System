import { useEffect, useState, type ReactNode } from "react";
import { NavLink, Navigate, Outlet, useNavigate } from "react-router-dom";
import {
  BarChart3,
  Bell,
  BellRing,
  Lightbulb,
  ListChecks,
  Sparkles,
  SquarePen,
  BookOpen,
  CheckCheck,
  ChevronDown,
  ClipboardCheck,
  KeyRound,
  LayoutGrid,
  LogOut,
  Menu as MenuIcon,
  MessageSquareWarning,
  Radio,
  UserRound,
  Users,
  Library,
  Building2,
  Bot,
  X,
} from "lucide-react";
import { authApi, lecturerApi } from "../api/endpoints";
import type { NotificationList, Role } from "../api/types";
import { ROLE_HOME, useAccount } from "./AccountProvider";
import { Field, Modal, useAction } from "./UI";
import { initials } from "./format";
import { registerBackHandler, useBackClose } from "./native";

type NavItem = { to: string; label: string; icon: ReactNode; count?: number };

const NAV: Record<Role, NavItem[]> = {
  "sinh-vien": [
    { to: "/sinh-vien/tong-quan", label: "Tổng quan", icon: <LayoutGrid size={22} /> },
    { to: "/sinh-vien/khoa-hoc", label: "Khóa học của tôi", icon: <BookOpen size={22} /> },
    { to: "/sinh-vien/lop-truc-tiep", label: "Lớp học trực tiếp", icon: <Radio size={22} /> },
    { to: "/sinh-vien/ket-qua", label: "Kết quả học tập", icon: <BarChart3 size={22} /> },
    { to: "/sinh-vien/tro-ly-ai", label: "Trợ lý AI", icon: <Sparkles size={22} /> },
    { to: "/sinh-vien/luyen-tap", label: "Luyện tập", icon: <ListChecks size={22} /> },
  ],
  "giang-vien": [
    { to: "/giang-vien/tong-quan", label: "Tổng quan", icon: <LayoutGrid size={22} /> },
    { to: "/giang-vien/khoa-hoc", label: "Khóa giảng dạy", icon: <BookOpen size={22} /> },
    { to: "/giang-vien/lop-truc-tiep", label: "Lớp học trực tiếp", icon: <Radio size={22} /> },
    { to: "/giang-vien/theo-doi", label: "Theo dõi & bảng điểm", icon: <Users size={22} /> },
    { to: "/giang-vien/tro-ly-ai", label: "Trợ lý AI", icon: <Sparkles size={22} /> },
    { to: "/giang-vien/phuc-khao", label: "Yêu cầu phúc khảo", icon: <MessageSquareWarning size={22} /> },
    { to: "/giang-vien/cham-nhap", label: "Chấm nháp", icon: <SquarePen size={22} /> },
    { to: "/giang-vien/phan-tich", label: "Phân tích học tập", icon: <Lightbulb size={22} /> },
  ],
  "truong-nhom-hp": [
    { to: "/truong-nhom-hp/tong-quan", label: "Tổng quan", icon: <LayoutGrid size={22} /> },
    { to: "/truong-nhom-hp/chuan-hoa", label: "Chuẩn hoá", icon: <ClipboardCheck size={22} /> },
  ],
  "truong-khoa": [
    { to: "/truong-khoa/tong-quan", label: "Tổng quan khoa", icon: <Building2 size={22} /> },
    { to: "/truong-khoa/hoc-phan", label: "Học phần", icon: <Library size={22} /> },
  ],
  admin: [
    { to: "/admin/tai-khoan", label: "Quản lý tài khoản", icon: <Users size={22} /> },
    { to: "/admin/nhac-han", label: "Nhắc hạn học tập", icon: <BellRing size={22} /> },
  ],
};

const PREFIX: Record<Role, string> = {
  "sinh-vien": "/sinh-vien",
  "giang-vien": "/giang-vien",
  "truong-nhom-hp": "/truong-nhom-hp",
  "truong-khoa": "/truong-khoa",
  admin: "/admin",
};

/** Guards a role's area: not logged in → đăng nhập, first login → đặt mật khẩu mới, wrong role → own home. */
export function RoleLayout({ role }: { role: Role }) {
  const { account, ready } = useAccount();
  if (!ready) return <div className="spinner">Đang tải…</div>;
  if (!account) return <Navigate to="/dang-nhap" replace />;
  if (account.mustChange) return <Navigate to="/dat-mat-khau" replace />;
  if (account.role !== role) return <Navigate to={ROLE_HOME[account.role]} replace />;
  return <Shell role={role} />;
}

function Shell({ role }: { role: Role }) {
  const { account, logout } = useAccount();
  const navigate = useNavigate();
  const [menu, setMenu] = useState(false);
  const [drawer, setDrawer] = useState(false);
  const [panel, setPanel] = useState(false);
  const [changing, setChanging] = useState(false);
  const [notes, setNotes] = useState<NotificationList>({ unread: 0, items: [] });
  const [appeals, setAppeals] = useState<number>();

  const loadNotes = () => authApi.notifications().then(setNotes).catch(() => undefined);
  useEffect(() => {
    loadNotes();
    const timer = setInterval(loadNotes, 30000);
    return () => clearInterval(timer);
  }, []);
  useEffect(() => {
    if (role === "giang-vien") lecturerApi.pendingAppeals().then(setAppeals).catch(() => undefined);
  }, [role, notes.unread]);

  useEffect(() => {
    if (!drawer) return;
    return registerBackHandler(() => setDrawer(false));
  }, [drawer]);
  useEffect(() => {
    if (!menu) return;
    return registerBackHandler(() => setMenu(false));
  }, [menu]);

  const items = NAV[role].map((item) => (item.to.endsWith("phuc-khao") ? { ...item, count: appeals } : item));

  return (
    <div className="shell">
      {drawer && <div className="drawer-backdrop" onClick={() => setDrawer(false)} aria-hidden="true" />}
      <aside className={`sidebar ${drawer ? "open" : ""}`}>
        <a className="brand" href={ROLE_HOME[role]}>
          <img src="/brand/vju-logo-tron.png" alt="" width={44} height={44} />
          VJU Learning
        </a>
        <nav aria-label="Điều hướng">
          {items.map((item) => (
            <NavLink key={item.to} to={item.to} onClick={() => setDrawer(false)} className={({ isActive }) => (isActive ? "active" : "")}>
              {item.icon}
              {item.label}
              {item.count ? <span className="count">{item.count}</span> : null}
            </NavLink>
          ))}
        </nav>
      </aside>
      <header className="topbar">
        <button className="hamburger" onClick={() => setDrawer(true)} aria-label="Mở menu" aria-expanded={drawer}>
          <MenuIcon size={24} />
        </button>
        <a className="brand mobile-brand" href={ROLE_HOME[role]}>
          <img src="/brand/vju-logo-tron.png" alt="" width={32} height={32} />
          VJU Learning
        </a>
        <div className="spacer" />
        <div className="bell-wrap">
          <button className={`bell ${panel ? "on" : ""}`} onClick={() => setPanel((p) => !p)} aria-label="Thông báo" aria-expanded={panel}>
            <Bell size={24} />
            {notes.unread > 0 && <span className="dot" />}
          </button>
          {panel && (
            <NotificationPanel
              notes={notes}
              onClose={() => setPanel(false)}
              onChanged={loadNotes}
              onOpen={(link) => {
                setPanel(false);
                if (link) navigate(link);
              }}
            />
          )}
        </div>
        <button className="account-chip" onClick={() => setMenu((m) => !m)}>
          <span className="avatar">{initials(account?.name)}</span>
          <span className="who">
            <span className="strong">{account?.name}</span>
            <small>{role === "sinh-vien" ? `${account?.id} · ${account?.roleLabel}` : account?.roleLabel}</small>
          </span>
          <ChevronDown size={18} />
        </button>
        {menu && (
          <div className="menu" onMouseLeave={() => setMenu(false)}>
            <button
              onClick={() => {
                setMenu(false);
                navigate(`${PREFIX[role]}/ho-so`);
              }}
            >
              <UserRound size={16} /> Hồ sơ cá nhân
            </button>
            {(role === "giang-vien" || role === "truong-nhom-hp") && (
              <button
                onClick={() => {
                  setMenu(false);
                  navigate(`${PREFIX[role]}/ket-noi-ai`);
                }}
              >
                <Bot size={16} /> Kết nối agent AI
              </button>
            )}
            <button
              onClick={() => {
                setMenu(false);
                setChanging(true);
              }}
            >
              <KeyRound size={16} /> Đổi mật khẩu
            </button>
            <button
              onClick={() => {
                logout();
                navigate("/dang-nhap");
              }}
            >
              <LogOut size={16} /> Đăng xuất
            </button>
          </div>
        )}
      </header>
      <main className="content">
        <Outlet />
      </main>
      <footer className="foot">VJU Learning · Cùng học, cùng tiến bộ.</footer>
      {changing && <ChangePassword onClose={() => setChanging(false)} />}
    </div>
  );
}

/** Popup "Thông báo" mở từ chuông (Hình 8, 10, 14, 16). Floating dropdown thay vì drawer. */
function NotificationPanel({
  notes,
  onClose,
  onChanged,
  onOpen,
}: {
  notes: NotificationList;
  onClose: () => void;
  onChanged: () => void;
  onOpen: (link?: string) => void;
}) {
  const { run } = useAction();
  useBackClose(onClose);
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      const popup = document.querySelector(".notif-popup");
      const bell = document.querySelector(".bell");
      if (popup && !popup.contains(e.target as Node) && bell && !bell.contains(e.target as Node)) onClose();
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, [onClose]);
  return (
    <div className="notif-popup" role="dialog" aria-modal="false">
      <div className="notif-header">
        <h3>Thông báo</h3>
        <button className="btn ghost sm" onClick={onClose} aria-label="Đóng"><X size={16} /></button>
      </div>
      {notes.unread > 0 && (
        <button className="notif-mark-read" onClick={() => run(async () => { await authApi.readAll(); onChanged(); })}>
          <CheckCheck size={14} /> Đánh dấu đã đọc
        </button>
      )}
      <div className="notif-list">
        {notes.items.length === 0 && <p className="muted" style={{ padding: "24px 16px", textAlign: "center" }}>Chưa có thông báo nào.</p>}
        {notes.items.map((n) => (
          <button
            key={n.id}
            className="notif-item"
            onClick={async () => {
              if (!n.read) await authApi.read(n.id).catch(() => undefined);
              onChanged();
              onOpen(n.link);
            }}
          >
            <span className="notif-icon"><Bell size={16} /></span>
            <div className="grow">
              <div className={n.read ? "" : "strong"}>{n.message}</div>
              <div className="small muted">{n.category}</div>
            </div>
            {!n.read && <span className="feedback-dot" aria-label="Chưa đọc" />}
          </button>
        ))}
      </div>
    </div>
  );
}

function ChangePassword({ onClose }: { onClose: () => void }) {
  const { setAccount } = useAccount();
  const { run, busy } = useAction();
  const [oldPassword, setOld] = useState("");
  const [next, setNext] = useState("");
  const [again, setAgain] = useState("");
  const mismatch = again.length > 0 && next !== again;
  return (
    <Modal title="Đổi mật khẩu" onClose={onClose}>
      <div className="stack mt">
        <Field label="Mật khẩu hiện tại">
          <input className="input" type="password" value={oldPassword} onChange={(e) => setOld(e.target.value)} />
        </Field>
        <Field label="Mật khẩu mới" hint="Ít nhất 8 ký tự.">
          <input className="input" type="password" value={next} onChange={(e) => setNext(e.target.value)} />
        </Field>
        <Field label="Nhập lại mật khẩu" error={mismatch ? "Mật khẩu nhập lại chưa khớp." : undefined}>
          <input className={`input ${mismatch ? "invalid" : ""}`} type="password" value={again} onChange={(e) => setAgain(e.target.value)} />
        </Field>
      </div>
      <div className="actions">
        <button className="btn" onClick={onClose}>
          Hủy
        </button>
        <button
          className="btn primary"
          disabled={busy || !oldPassword || next.length < 8 || mismatch || !again}
          onClick={async () => {
            const account = await run(() => authApi.changePassword(next, again, oldPassword), "Đã đổi mật khẩu");
            if (account) {
              setAccount(account);
              onClose();
            }
          }}
        >
          Lưu mật khẩu
        </button>
      </div>
    </Modal>
  );
}
