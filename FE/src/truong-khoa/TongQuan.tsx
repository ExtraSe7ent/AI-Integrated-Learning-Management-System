import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { BookOpen, ChevronRight, CircleCheckBig, Plus, TrendingDown, Users } from "lucide-react";
import { deanApi } from "../api/endpoints";
import { Loading, useLoad } from "../shared/UI";

/** Tổng quan khoa (mục 5.1, Hình 54) – thiết kế Figma 84:1963. */
export function TongQuanKhoa() {
  const navigate = useNavigate();
  const [semester, setSemester] = useState<string>();
  const { data, error } = useLoad(() => deanApi.overview(semester), [semester]);
  if (!data) return <Loading error={error} />;
  return (
    <>
      <div className="page-head">
        <h1>Tổng quan khoa</h1>
        <div className="row" style={{ gap: 12 }}>
          <select className="select" style={{ width: 220 }} value={data.semester} onChange={(e) => setSemester(e.target.value)} aria-label="Học kỳ">
            {data.semesters.map((s) => (
              <option key={s}>{s}</option>
            ))}
          </select>
          <button className="btn primary" onClick={() => navigate("/truong-khoa/hoc-phan/tao")}>
            <Plus size={15} /> Tạo khóa học
          </button>
        </div>
      </div>

      {/* Stat cards with icons */}
      <div className="grid-3 kpis">
        <div className="card kpi">
          <span className="icon-tile red xl" style={{ background: "#f1e2dd" }}><BookOpen size={22} /></span>
          <div>
            <div className="value">{String(data.courses).padStart(2, "0")}</div>
            <div className="label">Khóa học</div>
          </div>
        </div>
        <div className="card kpi">
          <span className="icon-tile gray xl"><Users size={22} /></span>
          <div>
            <div className="value">{data.students}</div>
            <div className="label">Sinh viên</div>
          </div>
        </div>
        <div className="card kpi">
          <span className="icon-tile sand xl"><CircleCheckBig size={22} /></span>
          <div>
            <div className="value">{data.completion}%</div>
            <div className="label">Hoàn thành tự học</div>
          </div>
        </div>
      </div>

      {/* Việc cần xử lý */}
      <h2 className="section-h">Việc cần xử lý</h2>
      <div className="card task-list">
        {data.tasks.length === 0 && <div className="task-row muted">Không có việc cần xử lý.</div>}
        {data.tasks.map((t) => (
          <div key={t.courseId + t.kind} className="task-row click" onClick={() => navigate(`/truong-khoa/hoc-phan/${t.courseId}`)}>
            <span className="icon-tile sand lg">{t.kind === "EMPTY" ? <Users size={20} /> : <TrendingDown size={20} />}</span>
            <div className="grow">
              <div className="name">{t.title}</div>
              <div className="sub">{t.detail}</div>
            </div>
            <span className="feedback-dot" />
            <ChevronRight size={20} />
          </div>
        ))}
      </div>

      {/* Tình hình các khóa học */}
      <h2 className="section-h">Tình hình các khóa học</h2>
      <div className="card flat pb8">
        <table className="table rows-60">
          <thead>
            <tr>
              <th>Khóa học</th>
              <th>Giảng viên</th>
              <th>Sinh viên</th>
              <th style={{ width: 160 }}>Hoàn thành tự học</th>
              <th style={{ width: 32 }} />
            </tr>
          </thead>
          <tbody>
            {data.rows.map((c) => (
              <tr key={c.id} className="click" onClick={() => navigate(`/truong-khoa/hoc-phan/${c.id}`)}>
                <td>{c.code} · {c.name}</td>
                <td>{c.lecturerName}</td>
                <td>{c.studentCount}</td>
                <td>
                  {c.completion === undefined ? (
                    <span className="muted">—</span>
                  ) : (
                    <span className={c.completion < (data.completion || 70) ? "red cell-strong" : ""}>{c.completion}%</span>
                  )}
                </td>
                <td><ChevronRight size={18} className="muted" /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
