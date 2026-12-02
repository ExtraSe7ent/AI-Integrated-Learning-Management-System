package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class LessonWrappers {

    private LessonWrappers() {
    }

    public record LessonItem(String id, String title, int position, String status, boolean hasSlide, Integer slidePages,
            String slideFileName, Instant publishedAt, Instant updatedAt, int questionCount, int referenceCount,
            int openFeedback, int pendingChanges) {
    }

    public record CreateLessonRequest(@NotBlank String title) {
    }

    public record OrderRequest(@NotNull List<String> lessonIds) {
    }

    public record SlideInfo(String fileName, Integer pages, Long size, String url, boolean pending, int minutes) {
    }

    public record ReferenceView(String id, String kind, String title, String url, String fileName, Long fileSize,
            String mime, Instant createdAt, Integer openedCount, Integer totalStudents, String pendingAction,
            Boolean opened) {
    }

    public record LinkRequest(@NotBlank String title, @NotBlank String url) {
    }

    public record PhaseSettings(String phase, Instant openAt, Instant closeAt, String title, Integer durationMinutes) {
    }

    public record ScheduleRequest(@NotBlank String phase, Instant openAt, Instant closeAt, String title,
            Integer durationMinutes) {
    }

    public record LessonDetail(LessonItem lesson, String courseId, String courseCode, String courseName,
            String lecturerName, SlideInfo slide, SlideInfo pendingSlide, List<ReferenceView> references,
            PhaseSettings pre, PhaseSettings post, int studentCount) {
    }

    public record LessonStudentRow(String id, String name, int slidePage, int slidePages, int preAnswered,
            int preTotal, boolean preDone, Instant lastAccessAt) {
    }

    public record PendingChange(String kind, String action, String label, String detail) {
    }

    public record PendingChanges(List<PendingChange> changes, int affectedStudents, int attemptsToRegrade,
            int openFeedback) {
    }
}
