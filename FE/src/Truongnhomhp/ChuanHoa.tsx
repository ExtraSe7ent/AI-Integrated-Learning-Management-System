import { useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { leaderApi } from "../api/endpoints";
import { CourseCardView, CourseFilters } from "../shared/CourseCard";
import { LessonWorkspace } from "../shared/LessonWorkspace";
import { Empty, Loading, useLoad } from "../shared/UI";

/** Khóa học phụ trách chuẩn hoá (mục 4.2, Hình 49). */
export function ChuanHoa() {
  const navigate = useNavigate();
  const { data, error } = useLoad(() => leaderApi.courses({}), []);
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
          <h1>Khóa học phụ trách chuẩn hoá</h1>
          <p>Chỉ hiển thị các học phần bạn phụ trách chuẩn hoá. Học liệu dùng chung cho cả học phần.</p>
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
            course={{ ...c, progress: undefined }}
            index={i}
            chips={
              <div className="row wrap">
                <span className="badge red">{c.openFeedback} góp ý đang mở</span>
                {c.newResponses ? <span className="badge amber">{c.newResponses} phản hồi mới</span> : null}
                <span className="badge">
                  Đã rà soát {c.reviewedLessons}/{c.lessonCount} bài
                </span>
              </div>
            }
          >
            <button className="btn primary block" onClick={() => navigate(`/truong-nhom-hp/chuan-hoa/${c.id}`)}>
              Chuẩn hoá học liệu
            </button>
          </CourseCardView>
        ))}
      </div>
    </>
  );
}

/** Rà soát học liệu và gửi góp ý (mục 4.3 – 4.4). */
export function ChuanHoaHocLieu() {
  const { courseId = "" } = useParams();
  return <LessonWorkspace courseId={courseId} side="leader" />;
}
