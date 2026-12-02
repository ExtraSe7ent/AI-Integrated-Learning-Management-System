package vn.edu.vju.lms.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.service.TextNormalizer;

/**
 * Draft grade of an essay against the lecturer's sample answer (mục 3.5 bước 5). The draft only counts as
 * "tạm tính"; the lecturer approves it before it becomes final.
 */
@Component
public class EssayGrader {

    public record Draft(double points, String comment) {
    }

    private final AiClient ai;

    public EssayGrader(AiClient ai) {
        this.ai = ai;
    }

    public Draft grade(String question, String sample, String answer, double max) {
        if (answer == null || answer.isBlank()) {
            return new Draft(0, "Chưa có câu trả lời.");
        }
        if (ai.enabled()) {
            Optional<Draft> fromModel = ai.complete(
                    "Bạn là trợ giảng chấm bài tự luận. Chỉ trả lời JSON {\"points\": số, \"comment\": \"nhận xét ngắn\"}.",
                    "Câu hỏi: " + question + "\nĐáp án mẫu: " + sample + "\nBài làm: " + answer + "\nThang điểm tối đa: " + max)
                    .flatMap(ai::json).map(node -> toDraft(node, max));
            if (fromModel.isPresent()) {
                return fromModel.get();
            }
        }
        return byKeywords(sample, answer, max);
    }

    private static Draft toDraft(JsonNode node, double max) {
        double points = Math.max(0, Math.min(max, node.path("points").asDouble(0)));
        return new Draft(Math.round(points * 2) / 2.0, node.path("comment").asText("AI chấm nháp theo đáp án mẫu."));
    }

    /** Share of the sample answer's key words found in the answer, rounded to half points. */
    static Draft byKeywords(String sample, String answer, double max) {
        Set<String> keys = words(sample);
        if (keys.isEmpty()) {
            return new Draft(0, "Chưa có đáp án mẫu để chấm nháp.");
        }
        Set<String> got = words(answer);
        long hit = keys.stream().filter(got::contains).count();
        double ratio = hit / (double) keys.size();
        double points = Math.round(Math.min(1, ratio * 1.25) * max * 2) / 2.0;
        return new Draft(points, "AI chấm nháp: bài làm nêu được " + hit + "/" + keys.size()
                + " ý chính của đáp án mẫu. Chờ giảng viên duyệt.");
    }

    private static Set<String> words(String text) {
        return Arrays.stream(TextNormalizer.search(text).split("[^\\p{L}\\p{N}]+"))
                .filter(w -> w.length() >= 3).collect(Collectors.toCollection(HashSet::new));
    }
}
