import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { ChevronRight, Plus, TriangleAlert, UserPlus } from "lucide-react";
import { deanApi } from "../api/endpoints";
import { Loading, Progress, useLoad } from "../shared/UI";

/** Tổng quan khoa (mục 5.1, Hình 54). */
export function TongQuanKhoa() {
  const navigate = useNavigate();
  const [semester, setSemester] = useState<string>();
  const { data, error } = useLoad(() => deanApi.overview(semester), [semester]);
  if (!data) return <Loading error={error} />;
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Tổng quan khoa</h1>
          <select className="select mt-s" style={{ width: 220 }} value={data.semester} onChange={(e) => setSemester(e.target.value)} aria-label="Học kỳ">
            {data.semesters.map((s) => (
              <option key={s}>{s}</option>
            ))}
          </select>
        </div>
        <button className="btn primary" onClick={() => navigate("/truong-khoa/hoc-phan/tao")}>
          <Plus size={15} /> Tạo khóa học
        </button>
      </div>
      <div className="grid-3">
        <div className="card stat">
          <span className="value">{String(data.courses).padStart(2, "0")}</span>
          <span className="label">Khóa học</span>
        </div>
        <div className="card stat">
          <span className="value">{data.students}</span>
          <span className="label">Sinh viên</span>
        </div>
        <div className="card stat">
          <span className="value">{data.completion}%</span>
          <span className="label">Hoàn thành tự học</span>
        </div>
      </div>
      <div className="grid-2 mt" style={{ gridTemplateColumns: "1fr 1.6fr", alignItems: "start" }}>
        <div>
          <h2 className="mb">Việc cần xử lý</h2>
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
                <ChevronRight size={16} className="muted" />
              </div>
            ))}
          </div>
        </div>
        <div>
          <h2 className="mb">Tình hình các khóa học</h2>
          <div className="card flat">
            <table className="table">
              <thead>
                <tr>
                  <th>Khóa học</th>
                  <th>Giảng viên</th>
                  <th>Sinh viên</th>
                  <th style={{ width: 180 }}>Hoàn thành tự học</th>
                </tr>
              </thead>
              <tbody>
                {data.rows.map((c) => (
                  <tr key={c.id} className="click" onClick={() => navigate(`/truong-khoa/hoc-phan/${c.id}`)}>
                    <td>
                      <div className="strong">{c.code}</div>
                      <div className="small muted">{c.name}</div>
                    </td>
                    <td>{c.lecturerName}</td>
                    <td>{c.studentCount}</td>
                    <td>
                      {c.completion === undefined ? (
                        <span className="muted small">Chưa có số liệu</span>
                      ) : (
                        <div className="row">
                          <div className="grow">
                            <Progress value={c.completion} />
                          </div>
                          <span className="small">{c.completion}%</span>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </>
  );
}
