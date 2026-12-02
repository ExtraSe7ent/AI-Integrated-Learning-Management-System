package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;

/** Mục 3.10, 4.1 – 4.4: góp ý học liệu giữa Trưởng nhóm HP và Giảng viên. */
class FeedbackRestTest extends AbstractApiTest {

    @Test
    void feedbackRoundTrip() throws Exception {
        String lesson = cse301Lesson(2);
        JsonNode sent = postAs(LEADER, "/api/lessons/" + lesson + "/feedback",
                Map.of("targetType", "SLIDE", "targetLabel", "Slide · Trang 2", "content", "Nên thêm ví dụ PATCH."));
        String id = sent.path("id").asText();
        assertThat(sent.path("status").asText()).isEqualTo("OPEN");
        assertThat(getAs(LECTURER, "/api/notifications").toString()).contains("Slide · Trang 2");

        // Only the course leader of the course may comment; the lecturer may not.
        mvc.perform(post("/api/lessons/" + lesson + "/feedback").headers(auth(LECTURER)).contentType(JSON)
                .content(json(Map.of("targetType", "SLIDE", "targetLabel", "x", "content", "x")))).andExpect(status().isForbidden());

        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        assertThat(getAs(LECTURER, "/api/courses/" + course + "/feedback?tab=TODO").toString()).contains(id);
        assertThat(getAs(LECTURER, "/api/feedback/" + id).path("seenByLecturerAt").isMissingNode()).isFalse();

        mvc.perform(post("/api/feedback/" + id + "/keep").headers(auth(LECTURER)).contentType(JSON)
                .content(json(Map.of("content", " ")))).andExpect(status().isBadRequest());
        JsonNode kept = postAs(LECTURER, "/api/feedback/" + id + "/keep", Map.of("content", "Ví dụ PATCH đã có ở Bài 4."));
        assertThat(kept.path("status").asText()).isEqualTo("KEPT");
        assertThat(getAs(LEADER, "/api/leader/overview").path("lecturerResponded").asInt()).isGreaterThanOrEqualTo(1);

        JsonNode reopened = postAs(LEADER, "/api/feedback/" + id + "/reply", Map.of("content", "Bài 2 vẫn nên có ví dụ."));
        assertThat(reopened.path("status").asText()).isEqualTo("OPEN");
        assertThat(reopened.path("flag").asText()).isEqualTo("REOPENED");

        JsonNode fixed = postAs(LECTURER, "/api/feedback/" + id + "/fixed",
                Map.of("revisedFileName", "HTTP_Methods_Bai2.pdf", "note", "Đã thêm ví dụ PATCH ở trang 4."));
        assertThat(fixed.path("status").asText()).isEqualTo("FIXED");
        JsonNode closed = postAs(LEADER, "/api/feedback/" + id + "/close", Map.of());
        assertThat(closed.path("status").asText()).isEqualTo("CLOSED");
        assertThat(closed.path("messages").size()).isEqualTo(5);
        mvc.perform(post("/api/feedback/" + id + "/remind").headers(auth(LEADER))).andExpect(status().isBadRequest());
        assertThat(postAs(LEADER, "/api/feedback/" + id + "/reopen", Map.of("content", "Mở lại")).path("status").asText())
                .isEqualTo("OPEN");
    }

    @Test
    void remindAtMostOncePerDayWhenTheLecturerHasNotOpenedIt() throws Exception {
        JsonNode unseen = null;
        for (JsonNode f : getAs(LEADER, "/api/lessons/" + cse301Lesson(1) + "/feedback")) {
            if (f.path("canRemind").asBoolean()) {
                unseen = f;
            }
        }
        assertThat(unseen).isNotNull();
        JsonNode reminded = postAs(LEADER, "/api/feedback/" + unseen.path("id").asText() + "/remind", Map.of());
        assertThat(reminded.path("flag").asText()).isEqualTo("REMINDED");
        mvc.perform(post("/api/feedback/" + unseen.path("id").asText() + "/remind").headers(auth(LEADER)))
                .andExpect(status().isBadRequest());
    }
}
