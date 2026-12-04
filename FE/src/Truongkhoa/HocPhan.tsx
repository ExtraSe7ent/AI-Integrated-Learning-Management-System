import { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ChevronRight, Plus, Search } from "lucide-react";
import { deanApi } from "../api/endpoints";
import type { PersonOption } from "../api/types";
import { Empty, Field, Loading, useAction, useLoad, useToast } from "../shared/UI";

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
        <div className="search">
          <Search size={15} />
          <input className="input" placeholder="Tìm theo mã hoặc tên học phần…" value={q} onChange={(e) => setQ(e.target.value)} />
        </div>
        <select className="select" style={{ width: 220 }} value={semester} onChange={(e) => setSemester(e.target.value)} aria-label="Học kỳ">
          {(semesters.data ?? [CURRENT]).map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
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
                  <th>Khóa học</th>
                  <th>Giảng viên</th>
                  <th>Trưởng nhóm HP</th>
                  <th>Học kỳ</th>
                  <th>Sinh viên</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((c) => (
                  <tr key={c.id} className="click" onClick={() => navigate(`/truong-khoa/hoc-phan/${c.id}`)}>
                    <td>
                      <div className="row">
                        <span className="strong">{c.code}</span> · {c.name}
                        {c.recentlyCreated && <span className="badge green">Mới tạo</span>}
                      </div>
                    </td>
                    <td>{c.lecturerName}</td>
                    <td>{c.leaderName}</td>
                    <td>{c.semester}</td>
                    <td>{c.studentCount}</td>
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
        <Link to="/truong-khoa/hoc-phan">Học phần</Link> <ChevronRight size={13} /> Tạo khóa học
      </div>
      <div className="page-head">
        <h1>Tạo khóa học mới</h1>
      </div>
      <div className="card" style={{ maxWidth: 760 }}>
        <h3 className="mb">Thông tin khóa học</h3>
        <div className="grid-2">
          <Field label="Mã học phần">
            <input className="input" placeholder="Ví dụ: CSE305" value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} />
          </Field>
          <Field label="Số tín chỉ">
            <select className="select" value={credits} onChange={(e) => setCredits(Number(e.target.value))}>
              {[1, 2, 3, 4, 5].map((c) => (
                <option key={c}>{c}</option>
              ))}
            </select>
          </Field>
          <Field label="Học kỳ">
            <select className="select" value={semester} onChange={(e) => setSemester(e.target.value)}>
              {(semesters.data ?? [CURRENT]).map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </Field>
          <Field label="Tên khóa học">
            <input className="input" placeholder="Ví dụ: Học máy ứng dụng" value={name} onChange={(e) => setName(e.target.value)} />
          </Field>
        </div>
        <h3 className="mt mb">Phân công</h3>
        <div className="grid-2">
          <Field label="Trưởng nhóm học phần">
            <select className="select" value={leaderId} onChange={(e) => setLeaderId(e.target.value)}>
              <option value="">Chọn trưởng nhóm học phần</option>
              {leaders.data?.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.name} ({l.id})
                </option>
              ))}
            </select>
          </Field>
          <Field label="Giảng viên">
            <div style={{ position: "relative" }}>
              <input
                className="input"
                placeholder="Tìm giảng viên…"
                value={picking ? lecturerQuery : lecturer ? `${lecturer.name} (${lecturer.id})` : lecturerQuery}
                onFocus={() => setPicking(true)}
                onChange={(e) => {
                  setLecturerQuery(e.target.value);
                  setPicking(true);
                }}
              />
              {picking && (
                <div className="menu" style={{ left: 0, right: 0, top: 44, maxHeight: 260, overflow: "auto" }} onMouseLeave={() => setPicking(false)}>
                  {(lecturers.data ?? []).length === 0 && <div className="muted small" style={{ padding: 10 }}>Không tìm thấy giảng viên</div>}
                  {lecturers.data?.map((l) => (
                    <button
                      key={l.id}
                      onClick={() => {
                        setLecturer(l);
                        setPicking(false);
                        setLecturerQuery("");
                      }}
                    >
                      <span className="grow">
                        <span className="strong">{l.name}</span> <span className="muted small">{l.id}</span>
                      </span>
                      <span className="small muted">{l.teachingCount > 0 ? `Đang dạy ${l.teachingCount} khóa` : "Chưa có khóa nào"}</span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </Field>
        </div>
        <div className="row mt" style={{ justifyContent: "flex-end" }}>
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
