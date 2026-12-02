import { useMemo, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ChevronRight, FileSpreadsheet, Search, Upload, UserPlus, X } from "lucide-react";
import { deanApi } from "../api/endpoints";
import type { CourseDetail, EnrollCheck, EnrolledStudent } from "../api/types";
import { pick, readSheet } from "../shared/excel";
import { Confirm, Drawer, Empty, Loading, Pager, Tabs, useAction, useLoad, useToast } from "../shared/UI";
import { date } from "../shared/format";

const PAGE = 10;

/** Chi tiết khóa học: thêm và gỡ sinh viên (mục 5.4 – 5.5, Hình 58 – 62). */
export function ChiTietKhoaHoc() {
  const { courseId = "" } = useParams();
  const { data, error, reload } = useLoad<CourseDetail>(() => deanApi.detail(courseId), [courseId]);
  const [adding, setAdding] = useState<"list" | "excel">();
  const [selected, setSelected] = useState<string[]>([]);
  const [removing, setRemoving] = useState<EnrolledStudent[]>();
  const [page, setPage] = useState(0);
  const { run, busy } = useAction();
  const toast = useToast();
  if (!data) return <Loading error={error} />;
  const { course, students } = data;
  const shown = students.slice(page * PAGE, page * PAGE + PAGE);
  const allOnPage = shown.length > 0 && shown.every((s) => selected.includes(s.id));

  return (
    <>
      <div className="crumbs">
        <Link to="/truong-khoa/hoc-phan">Học phần</Link> <ChevronRight size={13} /> {course.code}
      </div>
      <div className="page-head">
        <div>
          <div className="title-red">
            {course.code} · {course.name}
          </div>
        </div>
        <button className="btn primary" onClick={() => setAdding("list")}>
          <UserPlus size={15} /> Thêm sinh viên
        </button>
      </div>
      <div className="card grid-4">
        <div>
          <div className="small muted">Mã học phần</div>
          <div className="strong">{course.code}</div>
        </div>
        <div>
          <div className="small muted">Học kỳ</div>
          <div className="strong">{course.semester}</div>
        </div>
        <div>
          <div className="small muted">Giảng viên</div>
          <div className="strong">{course.lecturerName}</div>
        </div>
        <div>
          <div className="small muted">Trưởng nhóm HP</div>
          <div className="strong">{course.leaderName}</div>
        </div>
      </div>
      <div className="section-title row between">
        <div className="row">
          <h2>Sinh viên</h2>
          <span className="badge">{students.length}</span>
        </div>
        {selected.length > 0 && (
          <div className="row">
            <span className="strong">Đã chọn {selected.length}</span>
            <button className="btn sm" onClick={() => setSelected([])}>
              Bỏ chọn
            </button>
            <button className="btn sm danger" onClick={() => setRemoving(students.filter((s) => selected.includes(s.id)))}>
              Gỡ khỏi khóa học
            </button>
          </div>
        )}
      </div>
      <div className="card flat">
        {students.length === 0 ? (
          <Empty title="Chưa có sinh viên trong khóa học">
            <div className="row" style={{ justifyContent: "center", marginTop: 12 }}>
              <button className="btn primary" onClick={() => setAdding("list")}>
                <UserPlus size={15} /> Thêm sinh viên
              </button>
              <button className="btn" onClick={() => setAdding("excel")}>
                <FileSpreadsheet size={15} /> Nhập từ file Excel
              </button>
            </div>
          </Empty>
        ) : (
          <>
            <table className="table">
              <thead>
                <tr>
                  <th style={{ width: 40 }}>
                    <input
                      type="checkbox"
                      className="check"
                      aria-label="Chọn cả trang"
                      checked={allOnPage}
                      onChange={() =>
                        setSelected((s) => (allOnPage ? s.filter((id) => !shown.some((x) => x.id === id)) : [...new Set([...s, ...shown.map((x) => x.id)])]))
                      }
                    />
                  </th>
                  <th>Mã sinh viên</th>
                  <th>Họ và tên</th>
                  <th>Email</th>
                  <th>Ngày thêm</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {shown.map((s) => (
                  <tr key={s.id} className={selected.includes(s.id) ? "selected" : ""}>
                    <td>
                      <input
                        type="checkbox"
                        aria-label={`Chọn ${s.name}`}
                        checked={selected.includes(s.id)}
                        onChange={() => setSelected((list) => (list.includes(s.id) ? list.filter((x) => x !== s.id) : [...list, s.id]))}
                      />
                    </td>
                    <td className="strong">{s.id}</td>
                    <td>{s.name}</td>
                    <td className="muted">{s.email}</td>
                    <td>{date(s.addedAt)}</td>
                    <td>
                      <button className="btn sm" onClick={() => setRemoving([s])}>
                        Gỡ
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <Pager
              page={page}
              totalPages={Math.ceil(students.length / PAGE)}
              onChange={setPage}
              summary={`Hiển thị ${shown.length} trong ${students.length} sinh viên`}
            />
          </>
        )}
      </div>
      {adding && (
        <AddStudents
          courseId={courseId}
          courseCode={course.code}
          initial={adding}
          onClose={() => setAdding(undefined)}
          onAdded={() => {
            setAdding(undefined);
            reload();
          }}
        />
      )}
      {removing && (
        <Confirm
          title={`Gỡ ${removing.length} sinh viên khỏi khóa học?`}
          confirm={`Gỡ ${removing.length} sinh viên`}
          danger
          busy={busy}
          onClose={() => setRemoving(undefined)}
          onConfirm={async () => {
            const ok = await run(() => deanApi.remove(courseId, removing.map((s) => s.id)).then((r) => r.message), undefined);
            if (ok) {
              toast(ok);
              setRemoving(undefined);
              setSelected([]);
              reload();
            }
          }}
        >
          {removing.map((s) => s.name).join(", ")} sẽ không còn truy cập khóa học {course.code}.
        </Confirm>
      )}
    </>
  );
}

/** Panel "Thêm sinh viên": Chọn từ danh sách hoặc Nhập từ file Excel (Hình 59 – 60). */
function AddStudents({
  courseId,
  courseCode,
  initial,
  onClose,
  onAdded,
}: {
  courseId: string;
  courseCode: string;
  initial: "list" | "excel";
  onClose: () => void;
  onAdded: () => void;
}) {
  const [tab, setTab] = useState<"list" | "excel">(initial);
  const [q, setQ] = useState("");
  const [cohort, setCohort] = useState("");
  const candidates = useLoad(() => deanApi.candidates(courseId, q), [courseId, q]);
  const [picked, setPicked] = useState<string[]>([]);
  const [fileName, setFileName] = useState<string>();
  const [rows, setRows] = useState<{ row: number; code: string }[]>([]);
  const [check, setCheck] = useState<EnrollCheck>();
  const file = useRef<HTMLInputElement>(null);
  const { run, busy } = useAction();
  const toast = useToast();

  const list = useMemo(() => (candidates.data ?? []).filter((c) => !c.enrolled && (!cohort || c.cohort === cohort)), [candidates.data, cohort]);
  const cohorts = [...new Set((candidates.data ?? []).map((c) => c.cohort).filter(Boolean))] as string[];
  const count = tab === "list" ? picked.length : check?.valid ?? 0;

  const loadFile = async (f: File) => {
    setFileName(f.name);
    const sheet = await run(() => readSheet(f));
    if (!sheet) return;
    const parsed = sheet
      .map((r) => {
        const first = Object.values(r.values)[0] ?? "";
        return { row: r.row, code: pick(r.values, "Mã sinh viên", "MSSV", "Mã SV", "Mã") || first };
      })
      .filter((r) => r.code);
    setRows(parsed);
    const result = await run(() => deanApi.check(courseId, parsed));
    if (result) setCheck(result);
  };

  return (
    <Drawer
      title="Thêm sinh viên"
      wide
      onClose={onClose}
      footer={
        <>
          <button className="btn" onClick={onClose}>
            Hủy
          </button>
          <button
            className="btn primary"
            disabled={busy || count === 0}
            onClick={async () => {
              const payload = tab === "list" ? picked.map((code) => ({ code })) : rows;
              const result = await run(() => deanApi.add(courseId, payload).then((r) => r.message), undefined);
              if (result) {
                toast(result);
                onAdded();
              }
            }}
          >
            Thêm {count} sinh viên
          </button>
        </>
      }
    >
      <Tabs
        value={tab}
        onChange={setTab}
        tabs={[
          { key: "list", label: "Chọn từ danh sách" },
          { key: "excel", label: "Nhập từ file Excel" },
        ]}
      />
      {tab === "list" ? (
        <>
          <div className="filters">
            <div className="search" style={{ maxWidth: "none" }}>
              <Search size={15} />
              <input className="input" placeholder="Tìm mã hoặc tên sinh viên" value={q} onChange={(e) => setQ(e.target.value)} />
            </div>
            <select className="select" style={{ width: 130 }} value={cohort} onChange={(e) => setCohort(e.target.value)} aria-label="Khóa">
              <option value="">Tất cả khóa</option>
              {cohorts.map((c) => (
                <option key={c}>{c}</option>
              ))}
            </select>
          </div>
          <div className="row between mb">
            <label className="check">
              <input
                type="checkbox"
                checked={list.length > 0 && list.every((c) => picked.includes(c.id))}
                onChange={(e) => setPicked(e.target.checked ? [...new Set([...picked, ...list.map((c) => c.id)])] : [])}
              />
              Chọn tất cả
            </label>
            <span className="strong">Đã chọn {picked.length}</span>
          </div>
          {!candidates.data ? (
            <Loading error={candidates.error} />
          ) : (
            <div className="card flat" style={{ maxHeight: 460, overflow: "auto" }}>
              {list.length === 0 && <Empty title="Không còn sinh viên phù hợp" />}
              {list.map((c) => (
                <label key={c.id} className="list-item click">
                  <input
                    type="checkbox"
                    checked={picked.includes(c.id)}
                    onChange={() => setPicked((p) => (p.includes(c.id) ? p.filter((x) => x !== c.id) : [...p, c.id]))}
                  />
                  <div className="grow">
                    <div className="strong">{c.name}</div>
                    <div className="small muted">
                      {c.id} · {c.email}
                    </div>
                  </div>
                  {c.cohort && <span className="badge">{c.cohort}</span>}
                </label>
              ))}
            </div>
          )}
        </>
      ) : (
        <div className="stack">
          <input
            ref={file}
            type="file"
            accept=".xlsx"
            hidden
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) loadFile(f);
              e.target.value = "";
            }}
          />
          <p className="muted">Tệp .xlsx có cột "Mã sinh viên" (hoặc MSSV). Dòng lỗi sẽ được bỏ qua khi thêm.</p>
          {fileName ? (
            <div className="card row">
              <FileSpreadsheet size={20} className="green" />
              <div className="grow">
                <div className="strong">{fileName}</div>
                <div className="small muted">{rows.length} mã sinh viên</div>
              </div>
              <button className="btn sm" onClick={() => file.current?.click()}>
                Đổi file
              </button>
              <button className="btn ghost sm" aria-label="Bỏ file" onClick={() => { setFileName(undefined); setRows([]); setCheck(undefined); }}>
                <X size={14} />
              </button>
            </div>
          ) : (
            <button className="btn" style={{ padding: 28, borderStyle: "dashed" }} onClick={() => file.current?.click()}>
              <Upload size={16} /> Chọn tệp danh sách sinh viên (.xlsx)
            </button>
          )}
          {check && (
            <>
              <div className="grid-3">
                <div className="card stat">
                  <span className="value">{check.total}</span>
                  <span className="label">mã sinh viên</span>
                </div>
                <div className="card stat">
                  <span className="value green">{check.valid}</span>
                  <span className="label">hợp lệ</span>
                </div>
                <div className="card stat">
                  <span className="value">{check.issues.length}</span>
                  <span className="label">không thêm được</span>
                </div>
              </div>
              {check.issues.length > 0 && (
                <div className="card">
                  <h3 className="mb">Cần kiểm tra lại</h3>
                  {check.issues.map((i) => (
                    <div key={i.row + i.code} className="row small" style={{ padding: "4px 0" }}>
                      <span className="strong">{i.code}</span> · <span className="red">{i.message}</span> · <span className="muted">dòng {i.row}</span>
                    </div>
                  ))}
                  <p className="small muted mt-s">Các dòng này sẽ được bỏ qua khi thêm vào khóa học {courseCode}.</p>
                </div>
              )}
            </>
          )}
        </div>
      )}
    </Drawer>
  );
}

