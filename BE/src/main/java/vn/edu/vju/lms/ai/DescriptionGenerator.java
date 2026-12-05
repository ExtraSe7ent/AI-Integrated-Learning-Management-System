package vn.edu.vju.lms.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DescriptionGenerator {

    public record PageDescription(int page, String title, String content, String example) {}
    public record SlideDescription(String summary, List<PageDescription> pages) {}

    private final AiClient ai;

    public DescriptionGenerator(AiClient ai) {
        this.ai = ai;
    }

    public Optional<SlideDescription> generate(String lessonTitle, List<String> pageTexts) {
        if (!ai.enabled() || pageTexts.isEmpty()) {
            return Optional.empty();
        }
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < pageTexts.size(); i++) {
            source.append("--- Trang ").append(i + 1).append(" ---\n").append(pageTexts.get(i)).append("\n");
        }
        String prompt = "Bài học: " + lessonTitle + "\nNội dung slide:\n" + source
                + "\nHãy tạo mô tả cho slide này. Trả về JSON đúng định dạng sau:\n"
                + "{\"summary\":\"tóm tắt chung về toàn bộ slide (2-3 câu)\","
                + "\"pages\":[{\"page\":1,\"title\":\"tiêu đề ngắn gọn của trang\","
                + "\"content\":\"nội dung chính của trang (2-3 câu)\","
                + "\"example\":\"ví dụ minh hoạ cho trang này\"}]}\n"
                + "Lưu ý: tạo mô tả cho TẤT CẢ " + pageTexts.size() + " trang. "
                + "Mỗi trang cần có title, content và example. Viết bằng tiếng Việt.";

        return ai.complete(
                "Bạn là trợ giảng đại học. Chỉ trả lời bằng JSON hợp lệ, tiếng Việt.",
                prompt).flatMap(ai::json).map(this::parse);
    }

    private SlideDescription parse(JsonNode node) {
        String summary = node.path("summary").asText("");
        List<PageDescription> pages = new ArrayList<>();
        JsonNode pagesNode = node.path("pages");
        if (pagesNode.isArray()) {
            for (JsonNode p : pagesNode) {
                pages.add(new PageDescription(
                        p.path("page").asInt(pages.size() + 1),
                        p.path("title").asText(""),
                        p.path("content").asText(""),
                        p.path("example").asText("")));
            }
        }
        return new SlideDescription(summary, pages);
    }
}
