package vn.edu.vju.lms.wrapper;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** Hỏi trên lớp (mục 2.8, 3.7). */
public final class LiveWrappers {

    private LiveWrappers() {
    }

    /** type: MCQ (một đáp án), MULTI (nhiều đáp án), FILL (điền đáp án ngắn). correct holds option indexes or accepted texts. */
    public record LiveQuestionRequest(@NotBlank String type, @NotBlank String content, List<String> options,
            @NotNull List<String> correct, String explanation, @Min(5) @Max(300) int seconds) {
    }

    public record CreateLiveRequest(@NotBlank String courseId, @NotBlank String lessonId, String title,
            Instant scheduledAt, @NotNull @Valid List<LiveQuestionRequest> questions) {
    }

    public record LiveSessionRow(String id, String code, String title, String lessonId, String lessonTitle,
            String courseId, String courseCode, String courseName, Instant date, String status, int joined,
            int enrolled) {
    }

    public record LiveQuestionView(String id, int number, String type, String content, List<String> options,
            List<String> correct, String explanation, int seconds) {
    }

    /** phase: WAITING, COUNTDOWN, QUESTION, REVEAL, FINISHED (hết câu, chờ GV kết thúc), ENDED. */
    public record LiveState(String status, String phase, int index, int total, long remainingMs, int countdown) {
    }

    public record RankRow(int rank, String studentId, String name, int score, int correct) {
    }

    public record QuestionStats(String questionId, List<Integer> optionCounts, int answered, int participants,
            int correctCount) {
    }

    public record LiveHostView(LiveSessionRow session, List<String> participants, List<LiveQuestionView> questions,
            LiveState state, QuestionStats current, List<RankRow> leaderboard, int totalSeconds) {
    }

    public record JoinRequest(@NotBlank String code) {
    }

    public record JoinResponse(String sessionId) {
    }

    public record LiveAnswerRequest(@NotBlank String questionId, @NotNull List<String> answer) {
    }

    public record StudentLiveQuestion(String id, int number, String type, String content, List<String> options,
            int seconds) {
    }

    public record LiveReviewItem(int number, String type, String content, List<String> options, List<String> correct,
            List<String> yourAnswer, boolean correctAnswer, String explanation) {
    }

    public record MyLiveResult(int rank, int participants, int score, int correct, int total, double averageSeconds,
            List<RankRow> leaderboard, List<LiveReviewItem> review) {
    }

    public record StudentLiveView(String sessionId, String title, String courseCode, String courseName,
            String lessonTitle, LiveState state, StudentLiveQuestion question, List<String> myAnswer,
            Boolean lastCorrect, List<String> correct, String explanation, MyLiveResult result) {
    }

    public record QuestionResultRow(int number, String type, String content, List<String> options,
            List<String> correct, int correctRate, List<Integer> distribution, double averageSeconds,
            boolean mostWrong) {
    }

    public record LiveResultView(LiveSessionRow session, int participants, int enrolled, int correctRate,
            long durationSeconds, int questionCount, List<RankRow> ranking, List<QuestionResultRow> questions) {
    }

    public record LiveAiRequest(@NotBlank String lessonId, @Min(1) @Max(10) int count) {
    }
}
