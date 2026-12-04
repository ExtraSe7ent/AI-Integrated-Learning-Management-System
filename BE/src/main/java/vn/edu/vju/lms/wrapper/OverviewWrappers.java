package vn.edu.vju.lms.wrapper;

import java.time.Instant;
import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;

/** Trang tổng quan của Trưởng nhóm HP (mục 4.1) và Trưởng khoa (mục 5.1). */
public final class OverviewWrappers {

    private OverviewWrappers() {
    }

    public record FeedbackStats(int open, int waitingLecturer, int lecturerResponded, int closed) {
    }

    public record LeaderOverview(int lecturerResponded, int unseen, Instant unseenSince, int needReReview,
            String firstReReviewLessonId, String firstUnseenId, String firstRespondedId, List<CourseCard> courses,
            FeedbackStats stats) {
    }

    public record DeanTask(String courseId, String kind, String title, String detail) {
    }

    public record DeanOverview(String semester, List<String> semesters, int courses, int students, int completion,
            List<DeanTask> tasks, List<CourseCard> rows) {
    }

    public record NotificationView(String id, String category, String message, String link, boolean read,
            Instant createdAt) {
    }

    public record NotificationList(int unread, List<NotificationView> items) {
    }
}
