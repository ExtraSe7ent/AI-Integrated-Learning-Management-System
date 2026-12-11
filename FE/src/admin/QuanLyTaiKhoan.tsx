import { useRef, useState } from "react";
import { CircleAlert, Check, Download, FileSpreadsheet, MoreHorizontal, Search, Upload } from "lucide-react";
import { adminApi, type ImportRow } from "../api/endpoints";
import type { Account, Role, RowIssue } from "../api/types";
import { download, pick, readSheet } from "../shared/excel";
import { Confirm, Drawer, Empty, Loading, Modal, Pager, useAction, useLoad, useToast } from "../shared/UI";
import { date, dateTime, initials } from "../shared/format";

const ROLES: { code: Role; label: string }[] = [
  { code: "sinh-vien", label: "Sinh viên" },
  { code: "giang-vien", label: "Giảng viên" },
  { code: "truong-nhom-hp", label: "Trưởng nhóm HP" },
  { code: "truong-khoa", label: "Trưởng khoa" },
  { code: "admin", label: "Admin" },
];
const PAGE_SIZE = 8;

/** Quản lý tài khoản (mục 6.1 – 6.6, Hình 63 – 70). */
export function QuanLyTaiKhoan() {
  const [q, setQ] = useState("");
  const [role, setRole] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [detail, setDetail] = useState<string>();
  const [importing, setImporting] = useState(false);
  const [fresh, setFresh] = useState<Set<string>>(new Set());
  const toast = useToast();
  const active = status === "" ? undefined : status === "active";
  const { data, error, reload } = useLoad(
    () => adminApi.search({ q: q || undefined, role: role || undefined, active, page, size: PAGE_SIZE }),
    [q, role, status, page],
  );
  const filtered = !!(q || role || status);
  const reset = () => {
    setQ("");
    setRole("");
    setStatus("");
    setPage(0);
  };

  return (
    <>
      <div className="page-head">
        <h1>Quản lý tài khoản</h1>
        <button className="btn primary" onClick={() => setImporting(true)}>
          <Upload size={15} /> Import tài khoản
        </button>
      </div>
      <div className="filters">
        <div className="search">
          <Search size={15} />
          <input
            className={`input ${q ? "filter-active" : ""}`}
            placeholder="Tìm theo mã, họ tên hoặc email…"
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
          />
        </div>
        <select className={`select ${role ? "filter-active" : ""}`} style={{ width: 200 }} value={role} onChange={(e) => { setRole(e.target.value); setPage(0); }} aria-label="Vai trò">
          <option value="">Tất cả vai trò</option>
          {ROLES.map((r) => (
            <option key={r.code} value={r.code}>
              {r.label}
            </option>
          ))}
        </select>
        <select className={`select ${status ? "filter-active" : ""}`} style={{ width: 200 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} aria-label="Trạng thái">
          <option value="">Tất cả trạng thái</option>
          <option value="active">Đang hoạt động</option>
          <option value="inactive">Vô hiệu hóa</option>
        </select>
        {filtered && (
          <span className="filters-end">
            <button className="link" onClick={reset}>
              Xóa bộ lọc
            </button>
            <span className="muted">{data?.totalElements ?? 0} kết quả</span>
          </span>
        )}
        {!filtered && <span className="muted" style={{ marginLeft: "auto" }}>{data?.totalElements ?? 0} tài khoản</span>}
      </div>
      {!data ? (
        <Loading error={error} />
      ) : (
        <div className="card flat">
          {data.content.length === 0 ? (
            <Empty title="Không có tài khoản phù hợp" />
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Họ và tên</th>
                  <th>Mã tài khoản</th>
                  <th>Vai trò</th>
                  <th>Đơn vị</th>
                  <th>Trạng thái</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {data.content.map((a) => (
                  <tr key={a.id} className={`click ${fresh.has(a.id) ? "new" : ""}`} onClick={() => setDetail(a.id)}>
                    <td>
                      <div className="person">
                        <span className="avatar">{initials(a.name)}</span>
                        <div>
                          <div className="name">{a.name}</div>
                          <div className="sub">{a.email}</div>
                        </div>
                      </div>
                    </td>
                    <td>{a.id}</td>
                    <td>{a.roleLabel}</td>
                    <td>{a.unit}</td>
                    <td>
                      <span className={`badge dot ${a.active ? "green" : ""}`}>{a.active ? "Đang hoạt động" : "Vô hiệu hóa"}</span>
                    </td>
                    <td>
                      <button className="row-action" aria-label="Thao tác">
                        <MoreHorizontal size={18} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <Pager
            page={data.page}
            totalPages={data.totalPages}
            onChange={setPage}
            summary={`Hiển thị ${data.content.length} trong ${data.totalElements} tài khoản`}
          />
        </div>
      )}
      {detail && (
        <AccountDetail
          id={detail}
          onClose={() => setDetail(undefined)}
          onChanged={reload}
          onDeleted={() => {
            setDetail(undefined);
            reload();
          }}
        />
      )}
      {importing && (
        <ImportAccounts
          onClose={() => setImporting(false)}
          onImported={(message, codes) => {
            setImporting(false);
            setFresh(new Set(codes));
            toast(message);
            reload();
          }}
        />
      )}
    </>
  );
}

/** Panel "Chi tiết tài khoản": vai trò, mật khẩu, trạng thái, xóa (Hình 67 – 70). */
function AccountDetail({ id, onClose, onChanged, onDeleted }: { id: string; onClose: () => void; onChanged: () => void; onDeleted: () => void }) {
  const { data, setData, error } = useLoad(() => adminApi.get(id), [id]);
  const [role, setRole] = useState<Role>();
  const [dialog, setDialog] = useState<"reset" | "deactivate" | "delete">();
  const [confirmCode, setConfirmCode] = useState("");
  const [temporary, setTemporary] = useState<string>();
  const { run, busy } = useAction();
  const update = (account?: Account) => {
    if (account) {
      setData(account);
      onChanged();
    }
  };
  if (!data) return <Drawer title="Chi tiết tài khoản" onClose={onClose}><Loading error={error} /></Drawer>;
  const chosen = role ?? data.role;

  return (
    <Drawer
      title="Chi tiết tài khoản"
      onClose={onClose}
      footer={
        <>
          <button className="btn" onClick={onClose}>
            Đóng
          </button>
          <button
            className="btn primary"
            disabled={busy || chosen === data.role}
            onClick={async () => update(await run(() => adminApi.role(id, chosen), "Đã cập nhật vai trò"))}
          >
            Lưu vai trò
          </button>
        </>
      }
    >
      <div className="drawer-stack">
        <div className="drawer-identity">
          <span className="avatar">{initials(data.name)}</span>
          <div>
            <div className="name">{data.name}</div>
            <div className="sub">{data.email}</div>
          </div>
        </div>
        <div className="drawer-title">Thông tin</div>
        <div className="drawer-row">
          <span className="k">Mã tài khoản</span>
          <span className="v">{data.id}</span>
        </div>
        <div className="drawer-row">
          <span className="k">Đơn vị</span>
          <span className="v">{data.unit ?? "–"}</span>
        </div>
        <div className="drawer-row">
          <span className="k">Ngày tạo</span>
          <span className="v">{date(data.createdAt)}</span>
        </div>
        <div className="drawer-row">
          <span className="k">Đăng nhập gần nhất</span>
          <span className="v">{data.lastLoginAt ? dateTime(data.lastLoginAt) : "Chưa đăng nhập"}</span>
        </div>
        <div className="drawer-title">Vai trò</div>
        <select className="select" value={chosen} onChange={(e) => setRole(e.target.value as Role)} aria-label="Vai trò">
          {ROLES.map((r) => (
            <option key={r.code} value={r.code}>
              {r.label}
            </option>
          ))}
        </select>
        <div className="drawer-title">Mật khẩu</div>
        {temporary && (
          <div className="notice amber">
            Chưa cấu hình máy chủ email. Mật khẩu tạm: <strong>{temporary}</strong>
          </div>
        )}
        <div className="drawer-row action">
          <span className="k">Gửi mật khẩu tạm qua email</span>
          <button className="btn" onClick={() => setDialog("reset")}>
            Đặt lại mật khẩu
          </button>
        </div>
        <div className="drawer-title">Trạng thái</div>
        <div className="drawer-row action">
          <span className={`badge dot ${data.active ? "green" : ""}`}>{data.active ? "Đang hoạt động" : "Vô hiệu hóa"}</span>
          {data.active ? (
            <button className="btn" onClick={() => setDialog("deactivate")}>
              Vô hiệu hóa
            </button>
          ) : (
            <button className="btn" disabled={busy} onClick={async () => update(await run(() => adminApi.activate(id), "Đã kích hoạt lại tài khoản"))}>
              Kích hoạt lại
            </button>
          )}
        </div>
        <div className="drawer-title">Xóa tài khoản</div>
        <div className="drawer-row action">
          <span className="k">Không thể hoàn tác</span>
          <button className="btn danger-outline" onClick={() => setDialog("delete")}>
            Xóa tài khoản
          </button>
        </div>
      </div>

      {dialog === "reset" && (
        <Confirm
          title={`Đặt lại mật khẩu cho ${data.name}?`}
          confirm="Đặt lại mật khẩu"
          busy={busy}
          onClose={() => setDialog(undefined)}
          onConfirm={async () => {
            const result = await run(() => adminApi.reset(id));
            if (result) {
              setDialog(undefined);
              setTemporary(result.emailed ? undefined : result.temporaryPassword);
              onChanged();
            }
          }}
        >
          Hệ thống gửi mật khẩu tạm qua email {data.email}. Tài khoản phải đổi mật khẩu ở lần đăng nhập tiếp theo.
        </Confirm>
      )}
      {dialog === "deactivate" && (
        <Confirm
          title={`Vô hiệu hóa tài khoản ${data.id}?`}
          confirm="Vô hiệu hóa"
          busy={busy}
          onClose={() => setDialog(undefined)}
          onConfirm={async () => {
            update(await run(() => adminApi.deactivate(id), "Đã vô hiệu hóa tài khoản"));
            setDialog(undefined);
          }}
        >
          Tài khoản bị chặn đăng nhập. Dữ liệu học tập được giữ nguyên và có thể kích hoạt lại sau.
        </Confirm>
      )}
      {dialog === "delete" && (
        <Modal title={`Xóa tài khoản ${data.id}?`} onClose={() => setDialog(undefined)}>
          <p className="muted">Hành động này không thể hoàn tác. Nhập {data.id} để xác nhận.</p>
          <input
            className="input mt"
            placeholder={`Nhập ${data.id}`}
            value={confirmCode}
            onChange={(e) => setConfirmCode(e.target.value)}
            aria-label="Nhập mã tài khoản để xác nhận"
          />
          <div className="actions">
            <button className="btn" onClick={() => setDialog(undefined)}>
              Hủy
            </button>
            <button
              className="btn danger"
              disabled={busy || confirmCode !== data.id}
              onClick={async () => {
                if (await run(() => adminApi.remove(id, confirmCode).then(() => true), "Đã xóa tài khoản")) onDeleted();
              }}
            >
              Xóa tài khoản
            </button>
          </div>
        </Modal>
      )}
    </Drawer>
  );
}

/** Panel "Import tài khoản": chọn file, kiểm tra dữ liệu, nhập các dòng hợp lệ (Hình 65 – 66). */
function ImportAccounts({ onClose, onImported }: { onClose: () => void; onImported: (message: string, codes: string[]) => void }) {
  const [role, setRole] = useState<Role>("sinh-vien");
  const [fileName, setFileName] = useState<string>();
  const [rows, setRows] = useState<ImportRow[]>([]);
  const [check, setCheck] = useState<{ total: number; valid: number; issues: RowIssue[] }>();
  const [drag, setDrag] = useState(false);
  const input = useRef<HTMLInputElement>(null);
  const { run, busy } = useAction();

  const load = async (file: File) => {
    if (!file.name.toLowerCase().endsWith(".xlsx")) {
      await run(() => Promise.reject(new Error("Chỉ nhận tệp .xlsx.")));
      return;
    }
    const sheet = await run(() => readSheet(file));
    if (!sheet) return;
    setFileName(file.name);
    setCheck(undefined);
    setRows(
      sheet.map((r) => ({
        row: r.row,
        code: pick(r.values, "Mã", "Mã tài khoản", "Mã sinh viên", "MSSV", "Mã giảng viên"),
        name: pick(r.values, "Họ tên", "Họ và tên", "Tên"),
        email: pick(r.values, "Email"),
        unit: pick(r.values, "Đơn vị", "Khoa") || undefined,
        major: pick(r.values, "Ngành", "Ngành học") || undefined,
      })),
    );
  };

  return (
    <Drawer
      title="Import tài khoản"
      onClose={onClose}
      footer={
        <>
          <button className="btn" onClick={onClose}>
            Hủy
          </button>
          {!check ? (
            <button
              className="btn primary"
              disabled={busy || rows.length === 0}
              onClick={async () => {
                const result = await run(() => adminApi.checkImport(role, rows));
                if (result) setCheck(result);
              }}
            >
              Kiểm tra dữ liệu
            </button>
          ) : (
            <button
              className="btn primary"
              disabled={busy || check.valid === 0}
              onClick={async () => {
                const result = await run(() => adminApi.importAccounts(role, rows));
                if (result) onImported(result.message, rows.filter((r) => !check.issues.some((i) => i.row === r.row)).map((r) => r.code));
              }}
            >
              Nhập {check.valid} tài khoản
            </button>
          )}
        </>
      }
    >
      <div className="drawer-stack">
        <div className="drawer-title">Loại tài khoản</div>
        <select className="select" value={role} onChange={(e) => { setRole(e.target.value as Role); setCheck(undefined); }} aria-label="Loại tài khoản">
          {ROLES.map((r) => (
            <option key={r.code} value={r.code}>
              {r.label}
            </option>
          ))}
        </select>
        <div className="drawer-row">
          <span className="k small-13">Cột bắt buộc: Mã, Họ tên, Email</span>
          <button
            className="link icon-link"
            onClick={() =>
              download("mau-import-tai-khoan.xlsx", "Tài khoản", ["Mã", "Họ tên", "Email", "Đơn vị", "Ngành"], [
                ["23110200", "Nguyễn Văn A", "23110200@example.edu", "Khoa Công nghệ tiên tiến", "Kỹ thuật phần mềm"],
              ])
            }
          >
            <Download size={16} /> Tải file mẫu
          </button>
        </div>
        <div className="drawer-title">File Excel (.xlsx)</div>
        <input
          ref={input}
          type="file"
          accept=".xlsx"
          hidden
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) load(f);
            e.target.value = "";
          }}
        />
        {fileName ? (
          <div className="import-file">
            <span className="icon-tile red">
              <FileSpreadsheet size={18} />
            </span>
            <div className="grow">
              <div className="name">{fileName}</div>
              <div className="sub">{rows.length} dòng</div>
            </div>
            <button className="link" onClick={() => input.current?.click()}>
              Đổi file
            </button>
          </div>
        ) : (
          <div
            className={`import-drop ${drag ? "drag" : ""}`}
            onDragOver={(e) => {
              e.preventDefault();
              setDrag(true);
            }}
            onDragLeave={() => setDrag(false)}
            onDrop={(e) => {
              e.preventDefault();
              setDrag(false);
              const f = e.dataTransfer.files[0];
              if (f) load(f);
            }}
          >
            <span className="icon-tile red lg">
              <Upload size={20} />
            </span>
            <div className="title">Kéo thả file .xlsx vào đây</div>
            <div className="sub">hoặc</div>
            <button className="btn" onClick={() => input.current?.click()}>
              Chọn file
            </button>
          </div>
        )}
        {check && (
          <>
            <div className="grid-2 import-stats">
              <div className="import-stat">
                <span className="icon-tile green lg">
                  <Check size={20} />
                </span>
                <div>
                  <div className="value">{check.valid}</div>
                  <div className="sub">Hợp lệ</div>
                </div>
              </div>
              <div className="import-stat">
                <span className="icon-tile red lg">
                  <CircleAlert size={20} />
                </span>
                <div>
                  <div className="value">{check.issues.length}</div>
                  <div className="sub">Có lỗi</div>
                </div>
              </div>
            </div>
            {check.issues.length > 0 && (
              <>
                <div className="drawer-title">Cần sửa trong file</div>
                <div className="import-issues">
                  {check.issues.map((i) => (
                    <div key={i.row} className="issue">
                      <CircleAlert size={16} />
                      <div>
                        <div className="name">
                          Dòng {i.row} · {i.code}
                        </div>
                        <div className="sub">{i.message}</div>
                      </div>
                    </div>
                  ))}
                </div>
                <p className="small-13 muted">{check.issues.length} dòng lỗi sẽ được bỏ qua khi nhập.</p>
              </>
            )}
          </>
        )}
      </div>
    </Drawer>
  );
}
