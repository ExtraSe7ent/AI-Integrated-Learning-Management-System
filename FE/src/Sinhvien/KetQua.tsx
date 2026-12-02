import { useState } from "react";
import { studentApi } from "../api/endpoints";
import type { ResultsView } from "../api/types";
import { Empty, Loading, useLoad } from "../shared/UI";
import { num } from "../shared/format";

/** Kết quả học tập theo khóa học (mục 2.9, Hình 27). */
export function KetQua() {
  const [courseId, setCourseId] = useState<string>();
  const { data, error } = useLoad(() => studentApi.results(courseId), [courseId]);
  if (!data) return <Loading error={error} />;
  if (data.courses.length === 0) return <Empty title="Bạn chưa được thêm vào khóa học nào" />;
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Kết quả học tập</h1>
          <p>
            {data.courseCode} · {data.courseName}
          </p>
        </div>
        <select className="select" style={{ width: 300 }} value={data.courseId} onChange={(e) => setCourseId(e.target.value)} aria-label="Khóa học">
          {data.courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name} · {c.code}
            </option>
          ))}
        </select>
      </div>
      <ResultsBody data={data} />
    </>
  );
}

export function ResultsBody({ data }: { data: ResultsView }) {
  return (
    <>
      <div className="grid-3">
        <div className="card stat">
          <span className="label">Phiên câu hỏi trên lớp</span>
          <span className="value">{data.liveSessions} phiên</span>
        </div>
        <div className="card stat">
          <span className="label">Điểm trung bình bài tập</span>
          <span className="value">{data.averageScore === undefined ? "–" : `${num(data.averageScore, 1)} / 10`}</span>
        </div>
        <div className="card stat">
          <span className="label">Điểm tự học</span>
          <span className="value">{num(data.selfStudyScore, 1)}</span>
        </div>
      </div>
      <div className="grid-2 mt" style={{ alignItems: "start" }}>
        <div className="card flat">
          <div className="quiz-head">
            <span className="strong">Bài tập và điểm</span>
          </div>
          <table className="table">
            <thead>
              <tr>
                <th>Bài tập</th>
                <th>Trạng thái</th>
                <th>Điểm (thang 10)</th>
              </tr>
            </thead>
            <tbody>
              {data.assignments.length === 0 && (
                <tr>
                  <td colSpan={3} className="muted">
                    Chưa có bài tập
                  </td>
                </tr>
              )}
              {data.assignments.map((a) => (
                <tr key={a.lessonId}>
                  <td>{a.title}</td>
                  <td>
                    <span className={`badge ${a.status === "Đã chấm" ? "green" : a.status === "Tạm tính" ? "amber" : ""}`}>{a.status}</span>
                  </td>
                  <td className="strong">{a.score === undefined ? "" : num(a.score, 1)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="card flat">
          <div className="quiz-head">
            <span className="strong">Bài tự học</span>
          </div>
          <table className="table">
            <tbody>
              {data.selfStudy.map((s) => (
                <tr key={s.lessonId}>
                  <td>{s.title}</td>
                  <td style={{ textAlign: "right" }}>
                    <span className={`badge dot ${s.status === "Hoàn thành" ? "green" : s.status === "Đang học" ? "amber" : ""}`}>{s.status}</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}
