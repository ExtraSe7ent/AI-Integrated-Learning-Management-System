import { useEffect, useState } from "react";
import { lecturerApi } from "../api/endpoints";
import { useLoad } from "../shared/UI";

/** Ô chọn khóa giảng dạy dùng cho chấm nháp và phân tích học tập. */
export function useCoursePicker() {
  const courses = useLoad(() => lecturerApi.courses({}), []);
  const [courseId, setCourseId] = useState("");
  useEffect(() => {
    if (!courseId && courses.data?.length) setCourseId(courses.data[0].id);
  }, [courses.data, courseId]);
  const picker = (
    <label className="req-field course-picker">
      <span className="label">Khóa học</span>
      <select className="select" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
        {(courses.data ?? []).map((c) => (
          <option key={c.id} value={c.id}>
            {c.code} · {c.name}
          </option>
        ))}
      </select>
    </label>
  );
  return { picker, courseId, loading: !courses.data, error: courses.error, empty: courses.data?.length === 0 };
}
