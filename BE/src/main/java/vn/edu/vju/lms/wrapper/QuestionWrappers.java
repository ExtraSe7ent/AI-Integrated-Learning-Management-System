package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;

public final class QuestionWrappers {

    private QuestionWrappers() {
    }

    /** type: MCQ (trắc nghiệm), FILL (điền từ, "___" marks a blank), ESSAY (tự luận). */
    public record QuestionView(String id, String phase, int number, String type, String content, List<String> options,
            Integer correctIndex, List<List<String>> blanks, String sampleAnswer, String explanation, double points,
            String pendingAction, boolean aiSuggested) {
    }

    public record QuestionRequest(@NotBlank String phase, @NotBlank String type, @NotBlank String content,
            List<String> options, Integer correctIndex, List<List<String>> blanks, String sampleAnswer,
            String explanation, @NotNull Double points) {
    }

    /** Several questions added together: all of them are saved, or none (used by the MCP tool create_questions). */
    public record QuestionBatch(@NotNull @jakarta.validation.constraints.Size(min = 1, max = 50) List<QuestionRequest> questions) {
    }

    public record AiSuggestRequest(@NotBlank String phase, @NotBlank String type, @Min(1) @Max(10) int count) {
    }

    public record QuestionGroups(PhaseSettings preSettings, List<QuestionView> pre, PhaseSettings postSettings,
            List<QuestionView> post) {
    }
}
