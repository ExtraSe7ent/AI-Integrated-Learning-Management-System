package vn.edu.vju.lms.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * "Tạo bằng AI" (mục 3.5 bước 6, mục 3.7 bước 4): suggests questions from the slide text. Suggestions are never
 * saved here; the lecturer keeps the ones they press "Lưu câu hỏi" on.
 */
@Component
public class QuestionGenerator {

    /** One suggestion; correct holds the option index for MCQ, accepted answers per blank for FILL. */
    public record Suggestion(String type, String content, List<String> options, Integer correctIndex,
            List<List<String>> blanks, String sampleAnswer, String explanation) {
    }

    private final AiClient ai;

    public QuestionGenerator(AiClient ai) {
        this.ai = ai;
    }

    public List<Suggestion> suggest(String lessonTitle, List<String> pages, String type, int count) {
        String source = String.join("\n---\n", pages);
        if (ai.enabled() && !source.isBlank()) {
            Optional<List<Suggestion>> fromModel = ai.complete(
                    "Bạn là trợ giảng đại học. Chỉ trả lời bằng JSON hợp lệ, tiếng Việt.",
                    prompt(lessonTitle, source, type, count)).flatMap(ai::json).map(this::parse);
            if (fromModel.isPresent() && !fromModel.get().isEmpty()) {
                return fromModel.get().stream().limit(count).toList();
            }
        }
        return ruleBased(lessonTitle, pages, type, count);
    }

    private static String prompt(String title, String source, String type, int count) {
        String shape = switch (type) {
            case "FILL" -> "{\"type\":\"FILL\",\"content\":\"câu có ___ ở chỗ trống\",\"blanks\":[[\"đáp án\",\"đáp án chấp nhận thêm\"]],\"explanation\":\"...\"}";
            case "ESSAY" -> "{\"type\":\"ESSAY\",\"content\":\"câu hỏi\",\"sampleAnswer\":\"đáp án mẫu\",\"explanation\":\"...\"}";
            default -> "{\"type\":\"MCQ\",\"content\":\"câu hỏi\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctIndex\":0,\"explanation\":\"...\"}";
        };
        return "Bài học: " + title + "\nNội dung slide:\n" + source + "\n\nHãy tạo " + count
                + " câu hỏi bám sát nội dung slide. Trả về mảng JSON, mỗi phần tử có dạng: " + shape;
    }

    private List<Suggestion> parse(JsonNode node) {
        List<Suggestion> result = new ArrayList<>();
        if (!node.isArray()) {
            return result;
        }
        for (JsonNode item : node) {
            String type = item.path("type").asText("MCQ");
            List<String> options = new ArrayList<>();
            item.path("options").forEach(o -> options.add(o.asText()));
            List<List<String>> blanks = new ArrayList<>();
            item.path("blanks").forEach(b -> {
                List<String> accepted = new ArrayList<>();
                b.forEach(a -> accepted.add(a.asText()));
                blanks.add(accepted);
            });
            String content = item.path("content").asText("");
            if (content.isBlank()) {
                continue;
            }
            result.add(new Suggestion(type, content, options,
                    item.has("correctIndex") ? item.path("correctIndex").asInt() : null, blanks,
                    item.path("sampleAnswer").asText(null), item.path("explanation").asText(null)));
        }
        return result;
    }

    /** Without a model: questions built from the slide's own lines, so they always point back to the slide. */
    List<Suggestion> ruleBased(String title, List<String> pages, String type, int count) {
        List<String> lines = new ArrayList<>();
        for (String page : pages) {
            Arrays.stream(page.split("\\R")).map(String::trim)
                    .map(l -> l.replaceFirst("^[•\\-–\\d/.\\s]+", ""))
                    .filter(l -> l.split("\\s+").length >= 4 && l.length() <= 160)
                    .forEach(lines::add);
        }
        if (lines.isEmpty()) {
            lines.add(title.replaceFirst("^Bài\\s*\\d+\\s*:\\s*", "") + " là nội dung chính của bài học này");
        }
        List<Suggestion> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String line = lines.get(i % lines.size());
            switch (type) {
                case "FILL" -> {
                    String keyword = Arrays.stream(line.split("\\s+"))
                            .map(w -> w.replaceAll("[,.;:!?()\"]", ""))
                            .max(Comparator.comparingInt(String::length)).orElse(line);
                    result.add(new Suggestion("FILL", line.replaceFirst(java.util.regex.Pattern.quote(keyword), "___"),
                            List.of(), null, List.of(List.of(keyword)), null, "Theo slide: \"" + line + "\""));
                }
                case "ESSAY" -> result.add(new Suggestion("ESSAY",
                        "Trình bày và cho ví dụ minh họa: " + line, List.of(), null, List.of(), line,
                        "Đáp án mẫu lấy từ nội dung slide."));
                default -> {
                    List<String> options = new ArrayList<>();
                    options.add(line);
                    for (int k = 1; options.size() < 4 && k < lines.size() + 4; k++) {
                        String other = k < lines.size() ? lines.get((i + k) % lines.size()) : null;
                        String distractor = other == null || other.equals(line) ? negate(line, k) : negate(other, k);
                        if (!options.contains(distractor)) {
                            options.add(distractor);
                        }
                    }
                    int correct = i % options.size();
                    String first = options.get(correct);
                    options.set(correct, line);
                    options.set(0, first);
                    result.add(new Suggestion("MCQ", "Theo nội dung bài \"" + title + "\", phát biểu nào sau đây đúng?",
                            options, correct, List.of(), null, "Phát biểu đúng có trong slide: \"" + line + "\""));
                }
            }
        }
        return result;
    }

    private static String negate(String line, int variant) {
        return switch (variant % 3) {
            case 0 -> "Không phải: " + line;
            case 1 -> line.replaceFirst("\\blà\\b", "không phải là");
            default -> "Chỉ đúng trong trường hợp đặc biệt: " + line;
        };
    }
}
