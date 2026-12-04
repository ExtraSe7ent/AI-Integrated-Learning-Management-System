import { useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { NotebookPen } from "lucide-react";
import { lecturerApi } from "../api/endpoints";
import { CourseCardView, CourseFilters } from "../shared/CourseCard";
import { LessonWorkspace } from "../shared/LessonWorkspace";
import { Empty, Loading, useLoad } from "../shared/UI";

/** Khóa giảng dạy: chỉ các khóa học bạn phụ trách (mục 3.2, Hình 29). */
export function KhoaGiangDay() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => lecturerApi.courses({}), []);
  const [q, setQ] = useState("");
  const [status, setStatus] = useState("ONGOING");
  const [semester, setSemester] = useState("Học kỳ I · 2026–2027");
  const searched = useMemo(
    () => (data ?? []).filter((c) => (!q || `${c.code} ${c.name}`.toLowerCase().includes(q.toLowerCase())) && (!semester || c.semester === semester)),
    [data, q, semester],
  );
  if (!data) return <Loading error={error} />;
  const count = (s: string) => searched.filter((c) => s === "ALL" || c.status === s).length;
  const shown = searched.filter((c) => status === "ALL" || c.status === status);
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Khóa giảng dạy</h1>
          <p>Chỉ hiển thị các khóa học bạn phụ trách</p>
        </div>
      </div>
      <CourseFilters
        q={q}
        onQ={setQ}
        status={status}
        onStatus={setStatus}
        statuses={[
          { key: "ONGOING", label: "Đang diễn ra", count: count("ONGOING") },
          { key: "FINISHED", label: "Đã kết thúc", count: count("FINISHED") },
          { key: "ALL", label: "Tất cả", count: count("ALL") },
        ]}
        semester={semester}
        onSemester={setSemester}
        semesters={[...new Set(data.map((c) => c.semester))]}
      />
      {shown.length === 0 && <Empty title="Không có khóa học phù hợp" />}
      <div className="course-grid">
        {shown.map((c, i) => (
          <CourseCardView
            key={c.id}
            course={c}
            index={i}
            chips={
              c.openFeedback ? (
                <button className="badge red" style={{ border: 0, alignSelf: "flex-start" }} onClick={() => navigate(`/giang-vien/khoa-hoc/${c.id}/gop-y`)}>
                  <NotebookPen size={12} /> {c.openFeedback} góp ý cần xử lý
                </button>
              ) : null
            }
          >
            <button className="btn primary block" onClick={() => navigate(`/giang-vien/khoa-hoc/${c.id}`)}>
              Xem khóa học
            </button>
          </CourseCardView>
        ))}
      </div>
    </>
  );
}

/** Nội dung khóa học của giảng viên (mục 3.3 – 3.6). */
export function NoiDungKhoaHocGV() {
  const { courseId = "" } = useParams();
  return <LessonWorkspace courseId={courseId} side="lecturer" />;
}
