import type { ReactNode } from "react";
import { BookOpen, Calendar, Users } from "lucide-react";
import type { CourseCard as Card } from "../api/types";
import { Progress, StatusBadge } from "./UI";

const COVER_THEMES = ["rose", "sage", "sand"] as const;

function coverTheme(index: number) {
  return COVER_THEMES[index % COVER_THEMES.length];
}

/** Thẻ khóa học dùng chung cho sinh viên, giảng viên và trưởng nhóm HP (Hình 10, 29, 49). */
export function CourseCardView({
  course,
  children,
  chips,
  index = 0,
  lecturerLine,
  detail,
  progress,
}: {
  course: Card;
  children?: ReactNode;
  chips?: ReactNode;
  index?: number;
  /** Replaces the lecturer line (e.g. "TS. A · 36 sinh viên"). */
  lecturerLine?: ReactNode;
  /** Replaces the default "sinh viên / bài học" row. */
  detail?: ReactNode;
  /** Progress bar with its own label instead of the percentage. */
  progress?: { value: number; label: string };
}) {
  const theme = coverTheme(index);
  return (
    <div className={`course-card cover-${theme}`}>
      <div className="course-cover">
        <span className="course-code-label">{course.code}</span>
        <div className="course-cover-title">{course.name}</div>
      </div>
      <div className="course-card-body">
        <div className="course-meta">
          <span className="course-semester">
            {course.semester}
            {course.credits ? ` · ${course.credits} tín chỉ` : ""}
          </span>
          <StatusBadge status={course.status} />
        </div>
        <h3 className="course-name">{course.name}</h3>
        <p className="course-lecturer">{lecturerLine ?? course.lecturerName ?? "Chưa phân công"}</p>
        {detail ?? (
          <div className="course-detail">
            <span>
              <Users size={15} /> {course.studentCount} sinh viên
            </span>
            <span>
              <BookOpen size={15} /> {course.lessonCount} bài học
            </span>
          </div>
        )}
        {progress && (
          <div className="course-progress">
            <Progress value={progress.value} />
            <span className="course-progress-label">{progress.label}</span>
          </div>
        )}
        {!progress && course.progress !== undefined && (
          <div className="course-progress">
            <Progress value={course.progress} />
            <span className="course-progress-label">{course.progress}%</span>
          </div>
        )}
        {chips}
        {children}
      </div>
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
    <div className="course-filters">
      <div className="course-filter-row">
        <div className="status-tabs" role="tablist">
          {statuses.map((s) => (
            <button
              key={s.key}
              role="tab"
              className={`status-tab${status === s.key ? " active" : ""}`}
              aria-selected={status === s.key}
              onClick={() => onStatus(s.key)}
            >
              {s.label} <span className="count-chip">{s.count}</span>
            </button>
          ))}
        </div>
        <div className="course-filter-right">
          <div className="semester-select">
            <Calendar size={16} />
            <select className="select" value={semester} onChange={(e) => onSemester(e.target.value)} aria-label="Học kỳ">
              <option value="">Tất cả học kỳ</option>
              {semesters.map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <div className="search">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.5-3.5" />
            </svg>
            <input className="input" placeholder="Tìm tên hoặc mã học phần…" value={q} onChange={(e) => onQ(e.target.value)} />
          </div>
        </div>
      </div>
    </div>
  );
}
