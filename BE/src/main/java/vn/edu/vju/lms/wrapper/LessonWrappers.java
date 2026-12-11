package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

    /**
     * kind FILE, LINK or VIDEO. For a video: {@code video} describes it; {@code watch} is the student's own progress
     * (students only); openedCount is the number of students who opened the file or started the video.
     */
    public record ReferenceView(String id, String kind, String title, String url, String fileName, Long fileSize,
            String mime, Instant createdAt, Integer openedCount, Integer totalStudents, String pendingAction,
            Boolean opened, VideoInfo video, WatchInfo watch) {
    }

    /**
     * source YOUTUBE, VIMEO or UPLOAD; status READY, PROCESSING or FAILED. streamUrl is a signed address for an
     * uploaded video (a {@code <video>} element cannot send the login token); watchUrl opens the provider's page.
     */
    public record VideoInfo(String source, String videoId, String watchUrl, String thumbnailUrl, Integer durationSeconds,
            String status, String statusMessage, String description, String addedBy, String streamUrl) {
    }

    /** percent of the video reached; completed = "Đã xem hết". */
    public record WatchInfo(int positionSeconds, int percent, boolean completed) {
    }

    /** Result of recognising a pasted link ("Đã nhận diện video"); warning when the provider gave no details. */
    public record VideoLookup(String source, String videoId, String watchUrl, String title, String thumbnailUrl,
            Integer durationSeconds, String description, String warning) {
    }

    /** durationSeconds: what the lecturer's browser measured for a YouTube video (oEmbed does not give it). */
    public record VideoLinkRequest(@NotBlank String url, @NotBlank @Size(max = 255) String title,
            @Size(max = 2000) String description, Integer durationSeconds) {
    }

    public record ReferenceUpdate(@NotBlank @Size(max = 255) String title, @Size(max = 2000) String description) {
    }

    public record LinkRequest(@NotBlank String title, @NotBlank String url) {
    }

    public record PhaseSettings(String phase, Instant openAt, Instant closeAt, String title, Integer durationMinutes) {
    }

    public record ScheduleRequest(@NotBlank String phase, Instant openAt, Instant closeAt, String title,
            Integer durationMinutes) {
    }

    /** Staged (not-yet-applied) schedule for a published lesson; applied to the live fields on "Cập nhật". */
    public record PendingSchedule(boolean hasPre, Instant preOpenAt, Instant preCloseAt, boolean hasPost,
            Instant postOpenAt, Instant postCloseAt, String postTitle, Integer postDurationMinutes) {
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

    public record SlideDescriptionRequest(String slideDescription,
            List<SlidePageDescRequest> pages) {
    }

    public record SlidePageDescRequest(int page, @Size(max = 255) String title,
            @Size(max = 4000) String content, @Size(max = 2000) String example) {
    }

    public record VideoChapterRequest(int startSeconds, @Size(max = 255) String title,
            @Size(max = 4000) String content, @Size(max = 4000) String example) {
    }

    /** "Mô tả video" (Figma 03 · Tải video): tóm tắt chung và nội dung, ví dụ của từng phần. */
    public record VideoDescriptionRequest(@Size(max = 4000) String summary, @Valid List<VideoChapterRequest> chapters) {
    }

    public record VideoDescriptionView(String summary, Integer durationSeconds, List<VideoChapterView> chapters) {
    }

    public record SlidePageDescView(int page, String title, String content, String example) {
    }

    public record VideoChapterView(String id, int startSeconds, String title, String content, String example) {
    }

    public record SlideDescriptionView(String slideDescription, List<SlidePageDescView> pages) {
    }
}
