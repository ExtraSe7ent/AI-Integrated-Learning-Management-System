import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { studentApi } from "../api/endpoints";
import { CourseCardView, CourseFilters } from "../shared/CourseCard";
import { Empty, Loading, useLoad } from "../shared/UI";

const CURRENT = "Học kỳ I · 2026–2027";

/** Khóa học của tôi (mục 2.2, Hình 10). */
export function KhoaHoc() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => studentApi.courses({}), []);
  const [q, setQ] = useState("");
  const [status, setStatus] = useState("ONGOING");
  const [semester, setSemester] = useState(CURRENT);
  const searched = useMemo(
    () =>
      (data ?? []).filter(
        (c) =>
          (!q || `${c.code} ${c.name}`.toLowerCase().includes(q.toLowerCase())) && (!semester || c.semester === semester),
      ),
    [data, q, semester],
  );
  if (!data) return <Loading error={error} />;
  const count = (s: string) => searched.filter((c) => s === "ALL" || c.status === s).length;
  const shown = searched.filter((c) => status === "ALL" || c.status === status);
  const semesters = [...new Set(data.map((c) => c.semester))];

  return (
    <>
      <div className="page-head">
        <h1>Khóa học của tôi</h1>
      </div>
      <CourseFilters
        q={q}
        onQ={setQ}
        status={status}
        onStatus={setStatus}
        statuses={[
          { key: "ONGOING", label: "Đang học", count: count("ONGOING") },
          { key: "FINISHED", label: "Đã hoàn thành", count: count("FINISHED") },
          { key: "ALL", label: "Tất cả", count: count("ALL") },
        ]}
        semester={semester}
        onSemester={setSemester}
        semesters={semesters}
      />
      {shown.length === 0 && <Empty title="Không có khóa học phù hợp" />}
      <div className="course-grid">
        {shown.map((c, i) => (
          <CourseCardView key={c.id} course={c} index={i}>
            <button
              className="btn primary block"
              onClick={() => navigate(`/sinh-vien/khoa-hoc/${c.id}${c.continueLessonId ? `?bai=${c.continueLessonId}` : ""}`)}
            >
              {c.continueLabel ?? "Vào khóa học"} <ArrowRight size={18} />
            </button>
          </CourseCardView>
        ))}
      </div>
    </>
  );
}
