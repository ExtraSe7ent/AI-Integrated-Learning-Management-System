package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;

/** Góp ý học liệu giữa Trưởng nhóm HP và Giảng viên (mục 3.10, 4.3, 4.4). */
public final class FeedbackWrappers {

    private FeedbackWrappers() {
    }

    /** targetType: SLIDE, QUESTION, REFERENCE. */
    public record FeedbackRequest(@NotBlank String targetType, String targetId, @NotBlank String targetLabel,
            @NotBlank String content) {
    }

    public record MessageView(String id, String authorId, String authorName, String authorRole, String kind,
            String content, Instant createdAt) {
    }

    /**
     * status: OPEN (chờ giảng viên), KEPT (GV giữ nguyên), FIXED (GV đã sửa), CLOSED (đã đóng · đã ổn).
     * flag on an OPEN item: REOPENED (Được mở lại) or REMINDED (Trưởng nhóm nhắc lại).
     */
    public record FeedbackView(String id, String courseId, String courseCode, String courseName, String lessonId,
            String lessonTitle, String targetType, String targetId, String targetLabel, String leaderId,
            String leaderName, String lecturerId, String lecturerName, String content, String status, String flag,
            String revisedFileName, boolean leaderUnread, Instant seenByLecturerAt, Instant lastRemindedAt,
            boolean canRemind, Instant createdAt, Instant updatedAt, List<MessageView> messages) {
    }

    public record TextRequest(@NotBlank String content) {
    }

    public record FixedRequest(String revisedFileName, String note) {
    }

    public record FeedbackBox(int todo, int waiting, int closed, List<FeedbackView> items) {
    }
}
