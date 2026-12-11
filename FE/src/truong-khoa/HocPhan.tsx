import { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { Check, ChevronDown, ChevronRight, Plus, Search, X } from "lucide-react";
import { deanApi } from "../api/endpoints";
import type { PersonOption } from "../api/types";
import { Empty, Loading, useAction, useLoad, useToast } from "../shared/UI";
import { initials } from "../shared/format";

const CURRENT = "Học kỳ I · 2026–2027";

/** Danh sách học phần của khoa (mục 5.2, Hình 55, 57). */
export function HocPhan() {
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useToast();
  const [semester, setSemester] = useState(CURRENT);
  const [q, setQ] = useState("");
  const semesters = useLoad(() => deanApi.semesters(), []);
  const { data, error } = useLoad(() => deanApi.courses(semester), [semester]);
  useEffect(() => {
    const message = (location.state as { message?: string } | null)?.message;
    if (message) {
      toast(message);
      navigate(location.pathname, { replace: true, state: null });
    }
  }, [location, navigate, toast]);
  const rows = useMemo(() => (data ?? []).filter((c) => !q || `${c.code} ${c.name}`.toLowerCase().includes(q.toLowerCase())), [data, q]);
  return (
    <>
      <div className="page-head">
        <h1>Học phần</h1>
        <button className="btn primary" onClick={() => navigate("/truong-khoa/hoc-phan/tao")}>
          <Plus size={15} /> Tạo khóa học
        </button>
      </div>
      <div className="filters">
        <select className="select" style={{ width: 230 }} value={semester} onChange={(e) => setSemester(e.target.value)} aria-label="Học kỳ">
          {(semesters.data ?? [CURRENT]).map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
        <input
          className="input"
          style={{ width: 315 }}
          placeholder="Tìm theo mã hoặc tên học phần…"
          value={q}
          onChange={(e) => setQ(e.target.value)}
          aria-label="Tìm học phần"
        />
      </div>
      {!data ? (
        <Loading error={error} />
      ) : (
        <div className="card flat">
          {rows.length === 0 ? (
            <Empty title="Không có học phần phù hợp" />
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Học phần</th>
                  <th>Giảng viên</th>
                  <th>Trưởng nhóm HP</th>
                  <th>Học kỳ</th>
                  <th>Sinh viên</th>
                  <th style={{ width: 32 }} />
                </tr>
              </thead>
              <tbody>
                {rows.map((c) => (
                  <tr key={c.id} className={`click ${c.recentlyCreated ? "new" : ""}`} onClick={() => navigate(`/truong-khoa/hoc-phan/${c.id}`)}>
                    <td>
                      <div className="row">
                        <span className="cell-strong">
                          {c.code} · {c.name}
                        </span>
                        {c.recentlyCreated && <span className="tag red">Mới tạo</span>}
                      </div>
                    </td>
                    <td>{c.lecturerName}</td>
                    <td>{c.leaderName}</td>
                    <td>{c.semester}</td>
                    <td>{c.studentCount}</td>
                    <td>
                      <ChevronRight size={18} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </>
  );
}

/** Form "Tạo khóa học mới" (mục 5.3, Hình 56). */
export function TaoKhoaHoc() {
  const navigate = useNavigate();
  const semesters = useLoad(() => deanApi.semesters(), []);
  const leaders = useLoad(() => deanApi.leaders(), []);
  const [lecturerQuery, setLecturerQuery] = useState("");
  const lecturers = useLoad(() => deanApi.lecturers(lecturerQuery), [lecturerQuery]);
  const [code, setCode] = useState("");
  const [credits, setCredits] = useState(3);
  const [semester, setSemester] = useState(CURRENT);
  const [name, setName] = useState("");
  const [leaderId, setLeaderId] = useState("");
  const [lecturer, setLecturer] = useState<PersonOption>();
  const [picking, setPicking] = useState(false);
  const { run, busy } = useAction();
  const valid = code.trim() && name.trim() && leaderId && lecturer;

  return (
    <>
      <div className="crumbs">
        <Link to="/truong-khoa/hoc-phan">Học phần</Link> <ChevronRight size={14} /> <span className="here">Tạo khóa học mới</span>
      </div>
      <div className="page-head">
        <h1>Tạo khóa học mới</h1>
      </div>
      <div className="form-stack">
        <div className="form-card">
          <h2>Thông tin khóa học</h2>
          <div className="grid-3 tight">
            <ReqField label="Mã học phần">
              <input className="input lg" placeholder="Ví dụ: CSE305" value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} />
            </ReqField>
            <ReqField label="Số tín chỉ">
              <select className="select lg" value={credits} onChange={(e) => setCredits(Number(e.target.value))}>
                {[1, 2, 3, 4, 5].map((c) => (
                  <option key={c}>{c}</option>
                ))}
              </select>
            </ReqField>
            <ReqField label="Học kỳ">
              <select className="select lg" value={semester} onChange={(e) => setSemester(e.target.value)}>
                {(semesters.data ?? [CURRENT]).map((s) => (
                  <option key={s}>{s}</option>
                ))}
              </select>
            </ReqField>
          </div>
          <ReqField label="Tên khóa học">
            <input className="input lg" placeholder="Nhập tên khóa học" value={name} onChange={(e) => setName(e.target.value)} />
          </ReqField>
        </div>
        <div className="form-card">
          <h2>Phân công</h2>
          <ReqField label="Trưởng nhóm học phần">
            <select className="select lg" value={leaderId} onChange={(e) => setLeaderId(e.target.value)}>
              <option value="">Chọn trưởng nhóm HP</option>
              {leaders.data?.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.name}
                </option>
              ))}
            </select>
          </ReqField>
          <ReqField label="Giảng viên" group>
            <div className="picker">
              <button type="button" className="picker-field" onClick={() => setPicking((p) => !p)} aria-expanded={picking}>
                {lecturer ? (
                  <span className="pick-chip">
                    {lecturer.name}
                    <span
                      role="button"
                      aria-label="Bỏ chọn giảng viên"
                      onClick={(e) => {
                        e.stopPropagation();
                        setLecturer(undefined);
                      }}
                    >
                      <X size={14} />
                    </span>
                  </span>
                ) : (
                  <span className="placeholder">Chọn giảng viên</span>
                )}
                <ChevronDown size={16} />
              </button>
              {picking && (
                <div className="picker-menu" onMouseLeave={() => setPicking(false)}>
                  <div className="picker-search">
                    <Search size={16} />
                    <input autoFocus placeholder="Tìm giảng viên…" value={lecturerQuery} onChange={(e) => setLecturerQuery(e.target.value)} />
                  </div>
                  {(lecturers.data ?? []).length === 0 && <div className="picker-empty">Không tìm thấy giảng viên</div>}
                  {lecturers.data?.map((l) => (
                    <button
                      type="button"
                      key={l.id}
                      className="picker-option"
                      onClick={() => {
                        setLecturer(l);
                        setPicking(false);
                        setLecturerQuery("");
                      }}
                    >
                      <span className={`box ${lecturer?.id === l.id ? "on" : ""}`}>{lecturer?.id === l.id && <Check size={12} />}</span>
                      <span className="avatar sm">{initials(l.name)}</span>
                      <span>
                        <span className="name">{l.name}</span>
                        <span className="sub">{l.teachingCount > 0 ? `Đang dạy ${l.teachingCount} khóa` : "Chưa có khóa nào"}</span>
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </ReqField>
        </div>
        <div className="form-actions">
          <button className="btn" onClick={() => navigate("/truong-khoa/hoc-phan")}>
            Hủy
          </button>
          <button
            className="btn primary"
            disabled={busy || !valid}
            onClick={async () => {
              const created = await run(() =>
                deanApi.create({ code: code.trim(), credits, semester, name: name.trim(), leaderId, lecturerId: lecturer!.id }),
              );
              if (created) navigate("/truong-khoa/hoc-phan", { state: { message: created.message } });
            }}
          >
            Tạo khóa học
          </button>
        </div>
      </div>
    </>
  );
}

/** Nhãn trường bắt buộc (Figma: nhãn 14px Medium + dấu * đỏ). */
function ReqField({ label, group, children }: { label: string; group?: boolean; children: React.ReactNode }) {
  const caption = (
    <span className="label">
      {label} <span className="red">*</span>
    </span>
  );
  // A picker holds several buttons, so it gets a group instead of a <label>.
  return group ? (
    <div className="req-field" role="group" aria-label={label}>
      {caption}
      {children}
    </div>
  ) : (
    <label className="req-field">
      {caption}
      {children}
    </label>
  );
}
