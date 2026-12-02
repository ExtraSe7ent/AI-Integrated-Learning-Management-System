import type { ReactNode } from "react";
import { BookOpen, UserRound, Users } from "lucide-react";
import type { CourseCard as Card } from "../api/types";
import { Progress, StatusBadge } from "./UI";

/** Thẻ khóa học dùng chung cho sinh viên, giảng viên và trưởng nhóm HP (Hình 10, 29, 49). */
export function CourseCardView({ course, children, chips }: { course: Card; children?: ReactNode; chips?: ReactNode }) {
  return (
    <div className="card course-card">
      <div className="row" style={{ alignItems: "flex-start" }}>
        <span className="course-code">{course.code}</span>
        <div className="grow">
          <div className="strong">{course.name}</div>
          <div className="small muted">
            {course.semester}
            {course.credits ? ` · ${course.credits} tín chỉ` : ""}
          </div>
        </div>
        <StatusBadge status={course.status} />
      </div>
      <div className="meta">
        <span>
          <UserRound size={14} /> {course.lecturerName ?? "Chưa phân công"}
        </span>
        <span>
          <Users size={14} /> {course.studentCount} sinh viên
        </span>
        <span>
          <BookOpen size={14} /> {course.lessonCount} bài học
        </span>
      </div>
      {chips}
      {course.progress !== undefined && (
        <div className="row">
          <div className="grow">
            <Progress value={course.progress} />
          </div>
          <span className="small muted">{course.progress}%</span>
        </div>
      )}
      {children}
    </div>
  );
}

/** Ô tìm, bộ lọc trạng thái và học kỳ dùng chung cho các danh sách khóa học. */
export function CourseFilters({
  q,
  onQ,
  status,
  onStatus,
  statuses,
  semester,
  onSemester,
  semesters,
}: {
  q: string;
  onQ: (v: string) => void;
  status: string;
  onStatus: (v: string) => void;
  statuses: { key: string; label: string; count: number }[];
  semester: string;
  onSemester: (v: string) => void;
  semesters: string[];
}) {
  return (
    <div className="filters">
      <div className="search">
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
          <circle cx="11" cy="11" r="7" />
          <path d="m20 20-3.5-3.5" />
        </svg>
        <input className="input" placeholder="Tìm tên hoặc mã học phần…" value={q} onChange={(e) => onQ(e.target.value)} />
      </div>
      <div className="chips">
        {statuses.map((s) => (
          <button key={s.key} className={`chip ${status === s.key ? "on" : ""}`} onClick={() => onStatus(s.key)}>
            {s.label} ({s.count})
          </button>
        ))}
      </div>
      <select className="select" style={{ width: 210 }} value={semester} onChange={(e) => onSemester(e.target.value)} aria-label="Học kỳ">
        <option value="">Tất cả học kỳ</option>
        {semesters.map((s) => (
          <option key={s}>{s}</option>
        ))}
      </select>
    </div>
  );
}
