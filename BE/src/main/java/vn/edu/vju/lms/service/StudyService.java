package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOutline;
import vn.edu.vju.lms.wrapper.StudyWrappers.ProgressResult;
import vn.edu.vju.lms.wrapper.StudyWrappers.ResultsView;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentLesson;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentOverview;

/** Sinh viên tự học: tổng quan, khóa học, slide, tài liệu và kết quả học tập (mục 2.1 – 2.3, 2.9). */
public interface StudyService {

    StudentOverview overview();

    List<CourseCard> courses(String q, String status, String semester);

    CourseOutline outline(String courseId);

    StudentLesson lesson(String lessonId);

    ProgressResult slideProgress(String lessonId, int page);

    void openReference(String referenceId);

    /** Position in a reference video (mục 2.10): resume point, furthest point and "Đã xem hết". */
    vn.edu.vju.lms.wrapper.LessonWrappers.WatchInfo videoProgress(String referenceId,
            vn.edu.vju.lms.wrapper.StudyWrappers.VideoProgressRequest request);

    ResultsView results(String courseId);

    ResultsView resultsFor(String courseId, String studentId);

    /** "Xem như sinh viên" (mục 3.6): the lecturer sees the lesson as a student would, nothing is recorded. */
    CourseOutline previewOutline(String lessonId);

    StudentLesson previewLesson(String lessonId);
}
