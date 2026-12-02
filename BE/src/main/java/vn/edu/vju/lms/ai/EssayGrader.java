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
 * Grade of an essay against the lecturer's sample answer (mục 3.5 bước 5). The grade is official at once; a
 * student who disagrees sends an appeal and the lecturer regrades by hand.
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
        return new Draft(Math.round(points * 2) / 2.0, node.path("comment").asText("AI chấm theo đáp án mẫu."));
    }

    /** Covering this share of the sample answer's key terms earns full points (a sample answer is usually wordier). */
    static final double FULL_COVERAGE = 0.6;

    /** Vietnamese function words (without diacritics) that carry no idea of their own. */
    private static final Set<String> STOPWORDS = Set.of("va", "la", "cua", "cho", "cac", "nhung", "mot", "duoc", "de",
            "trong", "voi", "khi", "thi", "neu", "nay", "do", "o", "co", "khong", "cung", "nhu", "vi", "ma", "bang", "tu",
            "den", "ra", "vao", "len", "the", "hien", "dung", "su", "viec", "phai", "nen", "rang", "hay", "hoac", "theo",
            "tren", "duoi", "sau", "truoc", "moi", "nhieu", "it", "rat", "da", "dang", "se", "can", "and",
            "for", "with", "from", "that", "this");

    /**
     * Without a language model: share of the sample answer's key terms (function words removed) found in the answer,
     * scaled so that FULL_COVERAGE earns full points, rounded to half points.
     */
    static Draft byKeywords(String sample, String answer, double max) {
        Set<String> keys = words(sample);
        if (keys.isEmpty()) {
            return new Draft(0, "Chưa có đáp án mẫu để chấm.");
        }
        Set<String> got = words(answer);
        long hit = keys.stream().filter(got::contains).count();
        double ratio = Math.min(1, hit / (double) keys.size() / FULL_COVERAGE);
        double points = Math.round(ratio * max * 2) / 2.0;
        return new Draft(points, "AI chấm theo đáp án mẫu: bài làm nêu được " + hit + "/" + keys.size()
                + " ý chính. Nếu thấy chưa chính xác, hãy gửi phúc khảo.");
    }

    private static Set<String> words(String text) {
        return Arrays.stream(TextNormalizer.search(text).split("[^\\p{L}\\p{N}]+"))
                .filter(w -> w.length() >= 2 && !STOPWORDS.contains(w)).collect(Collectors.toCollection(HashSet::new));
    }
}
