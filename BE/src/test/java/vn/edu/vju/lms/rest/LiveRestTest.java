package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.service.LiveService;

/** Mục 3.7, 2.8: tạo phiên, nhập mã, trả lời, kết thúc, kết quả. */
class LiveRestTest extends AbstractApiTest {

    private static final String PLAYER = "23110155";

    @Test
    void sessionFromCreationToResults() throws Exception {
        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        String lesson = cse301Lesson(1);
        mvc.perform(post("/api/live/sessions").headers(auth(LECTURER)).contentType(JSON)
                        .content(json(Map.of("courseId", course, "lessonId", lesson, "questions", List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(LiveService.NO_QUESTION));

        var question = Map.of("type", "MCQ", "content", "Phương thức nào tạo tài nguyên?",
                "options", List.of("GET", "POST", "PUT", "DELETE"), "correct", List.of("1"), "seconds", 20);
        JsonNode host = postAs(LECTURER, "/api/live/sessions", Map.of("courseId", course, "lessonId", lesson,
                "title", "Kiểm tra nhanh", "questions", List.of(question)));
        String id = host.path("session").path("id").asText();
        String code = host.path("session").path("code").asText();
        assertThat(code).matches("\\d{6}");
        assertThat(host.path("state").path("phase").asText()).isEqualTo("WAITING");

        mvc.perform(post("/api/live/join").headers(auth(PLAYER)).contentType(JSON).content(json(Map.of("code", "000001"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(LiveService.NOT_FOUND));
        mvc.perform(post("/api/live/join").headers(auth("23110190")).contentType(JSON).content(json(Map.of("code", code))))
                .andExpect(status().isForbidden());
        postAs(PLAYER, "/api/live/join", Map.of("code", code));
        assertThat(getAs(LECTURER, "/api/live/sessions/" + id + "/host").path("participants").size()).isEqualTo(1);
        assertThat(getAs(PLAYER, "/api/live/sessions/" + id + "/state").path("state").path("phase").asText()).isEqualTo("WAITING");

        postAs(LECTURER, "/api/live/sessions/" + id + "/start", Map.of());
        Thread.sleep(3200);
        JsonNode state = getAs(PLAYER, "/api/live/sessions/" + id + "/state");
        assertThat(state.path("state").path("phase").asText()).isEqualTo("QUESTION");
        assertThat(state.path("question").has("correct")).isFalse();
        String qid = state.path("question").path("id").asText();
        postAs(PLAYER, "/api/live/sessions/" + id + "/answers", Map.of("questionId", qid, "answer", List.of("1")));
        mvc.perform(post("/api/live/sessions/" + id + "/answers").headers(auth(PLAYER)).contentType(JSON)
                .content(json(Map.of("questionId", qid, "answer", List.of("1"))))).andExpect(status().isBadRequest());

        postAs(LECTURER, "/api/live/sessions/" + id + "/end", Map.of());
        JsonNode mine = getAs(PLAYER, "/api/live/sessions/" + id + "/state").path("result");
        assertThat(mine.path("rank").asInt()).isEqualTo(1);
        assertThat(mine.path("correct").asInt()).isEqualTo(1);
        assertThat(mine.path("score").asInt()).isBetween(500, 1000);
        JsonNode results = getAs(LECTURER, "/api/live/sessions/" + id + "/results");
        assertThat(results.path("participants").asInt()).isEqualTo(1);
        assertThat(results.path("correctRate").asInt()).isEqualTo(100);
        mvc.perform(post("/api/live/join").headers(auth(PLAYER)).contentType(JSON).content(json(Map.of("code", code))))
                .andExpect(status().isBadRequest());
    }
}
