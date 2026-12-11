import { useEffect, useState } from "react";
import { studentApi } from "../api/endpoints";
import type { StudentLesson } from "../api/types";
import { useLoad } from "../shared/UI";

/** Chọn khóa học và bài học (đã công bố, có slide) cho trợ lý AI và luyện tập. */
export function useLessonPicker() {
  const courses = useLoad(() => studentApi.courses({}), []);
  const [courseId, setCourseId] = useState("");
  const [lessonId, setLessonId] = useState("");
  const outline = useLoad(() => (courseId ? studentApi.outline(courseId) : Promise.resolve(undefined)), [courseId]);
  const lesson = useLoad<StudentLesson | undefined>(() => (lessonId ? studentApi.lesson(lessonId) : Promise.resolve(undefined)), [lessonId]);
  const lessons = (outline.data?.lessons ?? []).filter((l) => l.activities.some((a) => a.key === "SLIDE"));

  useEffect(() => {
    if (!courseId && courses.data?.length) setCourseId(courses.data[0].id);
  }, [courses.data, courseId]);
  useEffect(() => {
    if (lessons.length && !lessons.some((l) => l.id === lessonId)) setLessonId(lessons[0].id);
  }, [lessons, lessonId]);

  const picker = (
    <div className="grid-2 tight-2">
      <label className="req-field">
        <span className="label">Khóa học</span>
        <select className="select" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
          {(courses.data ?? []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.code} · {c.name}
            </option>
          ))}
        </select>
      </label>
      <label className="req-field">
        <span className="label">Bài học</span>
        <select className="select" value={lessonId} onChange={(e) => setLessonId(e.target.value)} disabled={!lessons.length}>
          {lessons.length === 0 && <option>Chưa có bài có slide</option>}
          {lessons.map((l) => (
            <option key={l.id} value={l.id}>
              {l.title}
            </option>
          ))}
        </select>
      </label>
    </div>
  );
  return { picker, courseId, lessonId, lesson: lesson.data, loading: !courses.data, error: courses.error };
}
