package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** Tính năng hỗ trợ học tập (Figma "06 · AI"): nhắc hạn, trợ lý theo học liệu, luyện tập, chấm nháp, phân tích. */
public final class AssistWrappers {

    private AssistWrappers() {
    }

    /** A student whose self-study or assignment closes within 24 hours and is not submitted yet. */
    public record DueReminder(String studentId, String studentName, String studentEmail, String courseId, String courseCode,
            String lessonId, String title, String phase, Instant deadline, String progress, boolean reminded,
            String emailSubject, String emailBody) {
    }

    public record ReminderEntry(String id, Instant createdAt, String studentId, String studentName, String courseCode,
            String lessonTitle, String channel, String status) {
    }

    public record ReminderScan(int students, int recorded, int emailed, boolean mailConfigured, List<DueReminder> due) {
    }

    public record AskRequest(@NotBlank @Size(max = 1000) String question) {
    }

    /** grounded: the answer comes from the lesson's slides; simulated: no language model is configured. */
    public record TutorAnswer(String answer, List<Integer> pages, boolean grounded, boolean simulated) {
    }

    public record PracticeRequest(@Min(1) int fromPage, @Min(1) int toPage, @Min(1) @Max(10) Integer count) {
    }

    public record PracticeQuestion(int number, String content, List<String> options, int correctIndex, String explanation) {
    }

    public record PracticeSet(String lessonTitle, int fromPage, int toPage, List<PracticeQuestion> questions) {
    }

    public record EssayDraft(String attemptId, String questionId, String studentId, String studentName, String lessonId,
            String lessonTitle, String question, String answer, double aiPoints, String aiComment, double max,
            Instant submittedAt) {
    }

    public record ReviewRequest(@Min(0) double points, @Size(max = 2000) String comment) {
    }

    public record InsightRow(String topic, String observed, String suggestion, String lessonId, int wrong, int total) {
    }

    public record CourseInsights(String courseId, String courseCode, String courseName, List<InsightRow> rows,
            int studentsNeedingSupport, int attempts) {
    }
}
