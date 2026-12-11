import { useNavigate } from "react-router-dom";
import { Users } from "lucide-react";
import { teachingAssistApi } from "../api/endpoints";
import type { CourseInsights } from "../api/types";
import { Empty, Loading, useLoad } from "../shared/UI";
import { useCoursePicker } from "./useCoursePicker";

/** Phân tích học tập (Figma 06 · 13): nội dung cần củng cố theo tỉ lệ trả lời chưa đúng. */
export function PhanTich() {
  const navigate = useNavigate();
  const { picker, courseId, loading, error, empty } = useCoursePicker();
  const data = useLoad(() => (courseId ? teachingAssistApi.insights(courseId) : Promise.resolve(undefined as CourseInsights | undefined)), [courseId]);
  if (loading) return <Loading error={error} />;
  const insights = data.data;
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Phân tích học tập</h1>
          <p>Các nhận định dựa trên câu trả lời và bài tập trong phạm vi khóa học.</p>
        </div>
      </div>
      {empty ? <Empty title="Bạn chưa phụ trách khóa học nào" /> : picker}
      {courseId && !insights ? (
        <Loading error={data.error} />
      ) : insights ? (
        <>
          <div className="card section-card mt">
            <h2>Nội dung cần củng cố</h2>
            {insights.rows.length === 0 ? (
              <Empty title={insights.attempts ? "Chưa có câu hỏi nào nhiều sinh viên trả lời sai" : "Chưa có bài làm để phân tích"} />
            ) : (
              <table className="table">
                <thead>
                  <tr>
                    <th>Chủ đề</th>
                    <th>Dữ liệu quan sát</th>
                    <th>Đề xuất</th>
                  </tr>
                </thead>
                <tbody>
                  {insights.rows.map((r) => (
                    <tr key={r.topic}>
                      <td className="cell-strong">{r.topic}</td>
                      <td>{r.observed}</td>
                      <td>{r.suggestion}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
          <button className="btn primary mt" onClick={() => navigate(`/giang-vien/theo-doi?khoa=${courseId}`)}>
            <Users size={18} /> Mở danh sách cần hỗ trợ ({insights.studentsNeedingSupport})
          </button>
        </>
      ) : null}
    </>
  );
}
