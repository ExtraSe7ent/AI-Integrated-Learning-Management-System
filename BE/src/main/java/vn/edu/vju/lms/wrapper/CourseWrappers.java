package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import vn.edu.vju.lms.wrapper.AccountWrappers.RowIssue;

public final class CourseWrappers {

    private CourseWrappers() {
    }

    /**
     * One course card/row; each screen reads the fields it shows. Role-specific numbers are null when they do not
     * apply (progress for a student, open feedback for a lecturer, review progress for a course leader).
     */
    public record CourseCard(String id, String code, String name, Integer credits, String semester, String status,
            String lecturerId, String lecturerName, String leaderId, String leaderName, int studentCount,
            int lessonCount, Integer progress, boolean recentlyCreated, Integer openFeedback, Integer newResponses,
            Integer reviewedLessons, String continueLessonId, String continueLabel, Integer completion) {
    }

    public record CreateCourseRequest(@NotBlank String code, @NotNull @Min(1) Integer credits, @NotBlank String semester,
            @NotBlank String name, @NotBlank String leaderId, @NotBlank String lecturerId) {
    }

    public record CreateCourseResponse(CourseCard course, String message) {
    }

    public record EnrolledStudent(String id, String name, String email, Instant addedAt) {
    }

    public record CourseDetail(CourseCard course, List<EnrolledStudent> students) {
    }

    /** row is the Excel row number for an import, null when picked from the list. */
    public record EnrollRow(Integer row, String code) {
    }

    public record EnrollRequest(@NotNull List<EnrollRow> rows) {
    }

    public record EnrollCheck(int total, int valid, List<RowIssue> issues, List<String> validCodes) {
    }

    public record CountResult(int count, String message) {
    }

    public record CodesRequest(@NotNull List<String> codes) {
    }

    public record PersonOption(String id, String name, String email, String unit, String cohort, int teachingCount,
            boolean enrolled) {
    }
}
