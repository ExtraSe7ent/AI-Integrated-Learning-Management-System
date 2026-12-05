import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { BookOpen, ChevronRight, CircleCheckBig, Plus, TriangleAlert, UserPlus, Users } from "lucide-react";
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
      <div className="grid-3">
        <div className="card stat row" style={{ gap: 14 }}>
          <span className="icon-box" style={{ background: "var(--red-soft)", color: "var(--red)" }}><BookOpen size={18} /></span>
          <div>
            <span className="value">{String(data.courses).padStart(2, "0")}</span>
            <span className="label">Khóa học</span>
          </div>
        </div>
        <div className="card stat row" style={{ gap: 14 }}>
          <span className="icon-box" style={{ background: "var(--sand)" }}><Users size={18} /></span>
          <div>
            <span className="value">{data.students}</span>
            <span className="label">Sinh viên</span>
          </div>
        </div>
        <div className="card stat row" style={{ gap: 14 }}>
          <span className="icon-box" style={{ background: "var(--sage)", color: "var(--green)" }}><CircleCheckBig size={18} /></span>
          <div>
            <span className="value">{data.completion}%</span>
            <span className="label">Hoàn thành tự học</span>
          </div>
        </div>
      </div>

      {/* Việc cần xử lý */}
      <h2 className="mt mb">Việc cần xử lý</h2>
      <div className="card flat">
        {data.tasks.length === 0 && <div className="list-item muted">Không có việc cần xử lý.</div>}
        {data.tasks.map((t) => (
          <div key={t.courseId + t.kind} className="list-item click" onClick={() => navigate(`/truong-khoa/hoc-phan/${t.courseId}`)}>
            <span className="icon-box" style={{ color: t.kind === "EMPTY" ? "var(--amber)" : "var(--red)" }}>
              {t.kind === "EMPTY" ? <UserPlus size={16} /> : <TriangleAlert size={16} />}
            </span>
            <div className="grow">
              <div className="strong">{t.title}</div>
              <div className="small muted">{t.detail}</div>
            </div>
            <span className="feedback-dot" />
            <ChevronRight size={16} className="muted" />
          </div>
        ))}
      </div>

      {/* Tình hình các khóa học */}
      <h2 className="mt mb">Tình hình các khóa học</h2>
      <div className="card flat">
        <table className="table">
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
                    <span className={c.completion < (data.completion || 70) ? "red strong" : ""}>{c.completion}%</span>
                  )}
                </td>
                <td><ChevronRight size={16} className="muted" /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
