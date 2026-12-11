package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;
import vn.edu.vju.lms.wrapper.StudyWrappers.ResultsView;

/** Giảng viên: tổng quan, theo dõi và bảng điểm (mục 3.1, 3.8). */
public final class TrackingWrappers {

    private TrackingWrappers() {
    }

    public record ScheduleRow(String courseId, String courseCode, String courseName, Instant startAt, Instant endAt,
            String room, String kind, String topic, int studentCount) {
    }

    public record FeedbackCount(String courseId, String courseCode, int count) {
    }

    public record LecturerOverview(ScheduleRow upcoming, List<ScheduleRow> today, int pendingAppeals,
            int openFeedback, List<FeedbackCount> feedbackByCourse) {
    }

    public record Metric(int percent, int done, int total, String label) {
    }

    public record AttentionRow(String studentId, String name, String reason, int progress) {
    }

    public record TrackingView(String courseId, String courseCode, String courseName, Metric preparation, Metric live,
            Metric postClass, List<AttentionRow> attention, List<PrepRow> preparationByLesson, List<SessionRow> sessions,
            List<AssignmentRow> assignments) {
    }

    /** "Chuẩn bị trước giờ học": students who read the slides and finished the before-class questions of a lesson. */
    public record PrepRow(String lessonId, String title, java.time.Instant date, int slideDone, int preDone, boolean hasPre, int total) {
    }

    /** "Kết quả phiên trên lớp": one live session; accuracy is the share of correct answers, null when nobody answered. */
    public record SessionRow(String id, String code, java.time.Instant date, int joined, int total, Integer accuracy, String status) {
    }

    /** "Bài tập & kiểm tra sau giờ học": submissions of the official attempt and their average score. */
    public record AssignmentRow(String lessonId, String title, String lessonTitle, java.time.Instant due, int submitted, int total,
            Double average, Double max, boolean open) {
    }

    public record RemindRequest(@NotNull List<String> studentIds) {
    }

    public record GradeColumn(String lessonId, String title) {
    }

    public record GradeRow(String studentId, String name, String email, Double selfStudy, Double averageScore,
            Integer liveCorrectRate, Instant lastAccess, List<Double> scores) {
    }

    public record GradebookView(String courseId, String courseCode, String courseName, List<GradeColumn> columns,
            List<GradeRow> rows) {
    }

    public record StudentDetail(AccountWrapper student, ResultsView results) {
    }
}
