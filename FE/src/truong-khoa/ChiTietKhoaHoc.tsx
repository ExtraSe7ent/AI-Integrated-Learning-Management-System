import { useMemo, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Check, ChevronRight, CircleAlert, FileSpreadsheet, Plus, Search, Upload, Users } from "lucide-react";
import { deanApi } from "../api/endpoints";
import type { CourseDetail, EnrollCheck, EnrolledStudent } from "../api/types";
import { pick, readSheet } from "../shared/excel";
import { Confirm, Drawer, Empty, Loading, Pager, Tabs, useAction, useLoad, useToast } from "../shared/UI";
import { date, initials } from "../shared/format";

const PAGE = 10;

/** Chi tiết khóa học: thêm và gỡ sinh viên (mục 5.4 – 5.5, Hình 58 – 62). */
export function ChiTietKhoaHoc() {
  const { courseId = "" } = useParams();
  const { data, error, reload } = useLoad<CourseDetail>(() => deanApi.detail(courseId), [courseId]);
  const [adding, setAdding] = useState<"list" | "excel">();
  const [selected, setSelected] = useState<string[]>([]);
  const [removing, setRemoving] = useState<EnrolledStudent[]>();
  const [page, setPage] = useState(0);
  const [q, setQ] = useState("");
  const { run, busy } = useAction();
  const toast = useToast();
  if (!data) return <Loading error={error} />;
  const { course } = data;
  const students = q
    ? data.students.filter((s) => `${s.id} ${s.name}`.toLowerCase().includes(q.trim().toLowerCase()))
    : data.students;
  const shown = students.slice(page * PAGE, page * PAGE + PAGE);
  const allOnPage = shown.length > 0 && shown.every((s) => selected.includes(s.id));

  return (
    <>
      <div className="crumbs">
        <Link to="/truong-khoa/hoc-phan">Học phần</Link> <ChevronRight size={14} />
        <span className="here">
          {course.code} · {course.name}
        </span>
      </div>
      <div className="page-head">
        <h1>{course.name}</h1>
      </div>
      <div className="card info-strip">
        <div>
          <div className="k">Mã học phần</div>
          <div className="v">
            {course.code}
            {course.credits ? ` · ${course.credits} tín chỉ` : ""}
          </div>
        </div>
        <div>
          <div className="k">Học kỳ</div>
          <div className="v">{course.semester}</div>
        </div>
        <div>
          <div className="k">Giảng viên</div>
          <div className="v">{course.lecturerName}</div>
        </div>
        <div>
          <div className="k">Trưởng nhóm HP</div>
          <div className="v">{course.leaderName}</div>
        </div>
      </div>
      <div className="section-title between">
        <div className="row">
          <h2>Sinh viên</h2>
          <span className="count-pill">{data.students.length}</span>
        </div>
        {selected.length > 0 ? (
          <div className="row" style={{ gap: 12 }}>
            <span className="red strong small-13">Đã chọn {selected.length}</span>
            <button className="btn" onClick={() => setSelected([])}>
              Bỏ chọn
            </button>
            <button className="btn primary" onClick={() => setRemoving(data.students.filter((s) => selected.includes(s.id)))}>
              Gỡ khỏi khóa học
            </button>
          </div>
        ) : (
          data.students.length > 0 && (
            <div className="row" style={{ gap: 12 }}>
              <div className="search" style={{ width: 240 }}>
                <Search size={16} />
                <input
                  className="input"
                  placeholder="Tìm theo mã hoặc tên…"
                  value={q}
                  onChange={(e) => {
                    setQ(e.target.value);
                    setPage(0);
                  }}
                />
              </div>
              <button className="btn primary" onClick={() => setAdding("list")}>
                <Plus size={18} /> Thêm sinh viên
              </button>
            </div>
          )
        )}
      </div>
      <div className="card flat">
        {data.students.length === 0 ? (
          <div className="empty-block">
            <span className="icon-tile red lg">
              <Users size={20} />
            </span>
            <div className="title">Chưa có sinh viên trong khóa học</div>
            <div className="sub">Thêm sinh viên để họ truy cập học liệu của khóa học.</div>
            <div className="row" style={{ gap: 12, marginTop: 8 }}>
              <button className="btn primary" onClick={() => setAdding("list")}>
                <Plus size={18} /> Thêm sinh viên
              </button>
              <button className="btn" onClick={() => setAdding("excel")}>
                Nhập từ file Excel
              </button>
            </div>
          </div>
        ) : (
          <>
            <table className="table compact">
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
                        className="check"
                        aria-label={`Chọn ${s.name}`}
                        checked={selected.includes(s.id)}
                        onChange={() => setSelected((list) => (list.includes(s.id) ? list.filter((x) => x !== s.id) : [...list, s.id]))}
                      />
                    </td>
                    <td>{s.id}</td>
                    <td>{s.name}</td>
                    <td>{s.email}</td>
                    <td>{date(s.addedAt)}</td>
                    <td style={{ textAlign: "right" }}>
                      <button className="link" onClick={() => setRemoving([s])}>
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
          {removing.length > 1
            ? `${removing.slice(0, -1).map((s) => s.name).join(", ")} và ${removing[removing.length - 1].name}`
            : removing[0].name}{" "}
          sẽ không còn truy cập khóa học {course.code}.
        </Confirm>
      )}
    </>
  );
}

/** Panel "Thêm sinh viên": Chọn từ danh sách hoặc Nhập từ file Excel (Hình 59 – 60). */
function AddStudents({
  courseId,
  initial,
  onClose,
  onAdded,
}: {
  courseId: string;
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
          <div className="filters" style={{ marginBottom: 14 }}>
            <div className="search" style={{ maxWidth: "none" }}>
              <Search size={16} />
              <input className="input" placeholder="Tìm theo mã hoặc tên…" value={q} onChange={(e) => setQ(e.target.value)} />
            </div>
            <select className="select" style={{ width: 130 }} value={cohort} onChange={(e) => setCohort(e.target.value)} aria-label="Khóa">
              <option value="">Tất cả khóa</option>
              {cohorts.map((c) => (
                <option key={c}>{c}</option>
              ))}
            </select>
          </div>
          <div className="row between mb">
            <label className="check-row">
              <input
                type="checkbox"
                className="check"
                checked={list.length > 0 && list.every((c) => picked.includes(c.id))}
                onChange={(e) => setPicked(e.target.checked ? [...new Set([...picked, ...list.map((c) => c.id)])] : [])}
              />
              Chọn tất cả
            </label>
            <span className="red strong small-13">Đã chọn {picked.length}</span>
          </div>
          {!candidates.data ? (
            <Loading error={candidates.error} />
          ) : (
            <div className="pick-list">
              {list.length === 0 && <Empty title="Không còn sinh viên phù hợp" />}
              {list.map((c) => (
                <label key={c.id} className="pick-row">
                  <input
                    type="checkbox"
                    className="check"
                    checked={picked.includes(c.id)}
                    onChange={() => setPicked((p) => (p.includes(c.id) ? p.filter((x) => x !== c.id) : [...p, c.id]))}
                  />
                  <span className="avatar sm">{initials(c.name)}</span>
                  <span>
                    <span className="name">{c.name}</span>
                    <span className="sub">
                      {c.id}
                      {c.cohort ? ` · ${c.cohort}` : ""}
                    </span>
                  </span>
                </label>
              ))}
            </div>
          )}
        </>
      ) : (
        <div className="drawer-stack">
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
          {fileName ? (
            <div className="import-file">
              <span className="icon-tile red">
                <FileSpreadsheet size={18} />
              </span>
              <div className="grow">
                <div className="name">{fileName}</div>
                <div className="sub">{rows.length} mã sinh viên</div>
              </div>
              <button className="link" onClick={() => file.current?.click()}>
                Đổi file
              </button>
            </div>
          ) : (
            <div className="import-drop">
              <span className="icon-tile red lg">
                <Upload size={20} />
              </span>
              <div className="title">Chọn tệp danh sách sinh viên (.xlsx)</div>
              <div className="sub">Tệp có cột "Mã sinh viên" (hoặc MSSV).</div>
              <button className="btn" onClick={() => file.current?.click()}>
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
                    <div className="sub">Không tìm thấy</div>
                  </div>
                </div>
              </div>
              {check.issues.length > 0 && (
                <>
                  <div className="drawer-title">Cần kiểm tra lại</div>
                  <div className="import-issues">
                    {check.issues.map((i) => (
                      <div key={i.row + i.code} className="issue">
                        <CircleAlert size={16} />
                        <div>
                          <div className="name">{i.code}</div>
                          <div className="sub">
                            {i.message} · dòng {i.row}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                  <p className="small-13 muted">{check.issues.length} dòng này sẽ được bỏ qua khi thêm.</p>
                </>
              )}
            </>
          )}
        </div>
      )}
    </Drawer>
  );
}

