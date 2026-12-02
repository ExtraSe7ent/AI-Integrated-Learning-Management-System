package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Pre-class and post-class exercises, results, appeals and essay review (mục 2.4 – 2.7, 3.9). */
public final class AssessmentWrappers {

    private AssessmentWrappers() {
    }

    /** What a student sees of a question: never the answer key. */
    public record StudentQuestion(String id, int number, String type, String content, List<String> options,
            int blankCount, double points) {
    }

    public record AnswersRequest(@NotNull Map<String, List<String>> answers) {
    }

    public record PreClassView(String lessonId, String title, Instant openAt, Instant dueAt, boolean open,
            String lockReason, boolean submitted, Instant submittedAt, List<StudentQuestion> questions,
            Map<String, List<String>> answers, Double score, Double maxScore) {
    }

    public record AttemptSummary(String id, int number, boolean official, Instant startedAt, Instant submittedAt,
            Double score, Double maxScore, boolean provisional, Double previousScore, String appealStatus,
            String appealId) {
    }

    public record PostClassView(String lessonId, String lessonTitle, String title, int durationMinutes,
            int questionCount, double totalPoints, Instant openAt, Instant closeAt, boolean open, boolean closed,
            String lockReason, AttemptSummary inProgress, List<AttemptSummary> attempts) {
    }

    public record QuestionReview(String questionId, int number, String type, String content, List<String> options,
            List<String> yourAnswer, List<String> correctAnswer, double points, double max, String status,
            String explanation, String aiComment) {
    }

    public record AttemptView(String id, String lessonId, String phase, int number, boolean official,
            Instant startedAt, Instant deadlineAt, Instant submittedAt, List<StudentQuestion> questions,
            Map<String, List<String>> answers, Double score, Double maxScore, boolean provisional,
            List<QuestionReview> review) {
    }

    public record AppealRequest(@NotBlank String questionId, @NotBlank String reason) {
    }

    public record AppealView(String id, String attemptId, int attemptNumber, String lessonId, String lessonTitle,
            String courseId, String courseCode, String courseName, String studentId, String studentName,
            String questionId, int questionNumber, String questionType, String questionContent,
            List<String> questionOptions, List<String> studentAnswer, List<String> correctAnswer, String reason,
            String status, Double oldPoints, Double newPoints, Double maxPoints, Double oldTotal, Double newTotal,
            String response, Instant createdAt, Instant respondedAt, String respondedByName) {
    }

    public record AppealResponseRequest(@NotNull Double newPoints, @NotBlank String response) {
    }

    public record EssayReviewItem(String attemptId, String studentId, String studentName, String lessonId,
            String lessonTitle, String questionId, int questionNumber, String content, String answer,
            String sampleAnswer, Double aiDraft, String aiComment, double max) {
    }

    public record EssayApproveRequest(@NotBlank String questionId, @NotNull Double points) {
    }
}
