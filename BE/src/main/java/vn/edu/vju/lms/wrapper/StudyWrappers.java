package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideInfo;

/** Student self-study screens (mục 2.1 – 2.3, 2.9). */
public final class StudyWrappers {

    private StudyWrappers() {
    }

    public record ContinueCard(String courseId, String courseCode, String courseName, String lessonId,
            String lessonTitle, int progress) {
    }

    /** urgency: URGENT (nền đỏ, hết hạn trong 24 giờ), SOON (đồng hồ, trong 3 ngày), NORMAL. */
    public record TaskItem(String lessonId, String courseId, String courseCode, String courseName, String title,
            String phase, Instant dueAt, String urgency) {
    }

    public record AppealItem(String id, String courseId, String question, String courseName, Instant createdAt,
            String status) {
    }

    public record StudentOverview(ContinueCard continueLearning, List<TaskItem> tasks, List<AppealItem> appeals) {
    }

    /** key: SLIDE, VIDEO, REFERENCES, PRE, POST. */
    public record Activity(String key, String title, String subtitle, boolean done, boolean locked) {
    }

    public record OutlineLesson(String id, String title, int position, int doneCount, int totalCount,
            List<Activity> activities) {
    }

    public record CourseOutline(CourseCard course, int progress, List<OutlineLesson> lessons) {
    }

    public record SlidePageDesc(int page, String title, String content, String example) {
    }

    public record VideoChapterDesc(String referenceId, int startSeconds, String title, String content) {
    }

    public record StudentLesson(String id, String courseId, String courseCode, String courseName, String title,
            int courseProgress, SlideInfo slide, int slidePage, boolean slideDone, List<ReferenceView> references,
            List<ReferenceView> videos, boolean preview, String slideDescription, List<SlidePageDesc> slidePages,
            List<VideoChapterDesc> videoChapters) {
    }

    /** Sent while a video plays, on pause and at the end; durationSeconds as the player reports it. */
    public record VideoProgressRequest(@Min(0) int positionSeconds, Integer durationSeconds, boolean ended) {
    }

    public record SlideProgressRequest(@Min(1) int page) {
    }

    public record ProgressResult(boolean slideDone, boolean justCompleted, int courseProgress) {
    }

    public record CourseOption(String id, String code, String name) {
    }

    public record AssignmentRow(String lessonId, String title, Double score, String status) {
    }

    public record SelfStudyRow(String lessonId, String title, String status) {
    }

    public record ResultsView(List<CourseOption> courses, String courseId, String courseCode, String courseName,
            int liveSessions, Double averageScore, Double selfStudyScore, List<AssignmentRow> assignments,
            List<SelfStudyRow> selfStudy, List<TrendPoint> trend) {
    }

    /** One point of "Điểm bài tập gần nhất": this student's score and the class average on one assignment (scale 10). */
    public record TrendPoint(String lessonId, String label, Double score, Double average) {
    }
}
