package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;

/** Mục 2.4 – 2.7, 3.9: bài tập trước/sau lớp, lượt chính thức và luyện tập, phúc khảo. */
class AssessmentRestTest extends AbstractApiTest {

    @Test
    void afterClassFirstAttemptCountsAndAppealUpdatesIt() throws Exception {
        String lesson = cse301Lesson(1);
        var intro = getAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class");
        assertThat(intro.path("title").asText()).isEqualTo("Thiết kế API quản lý thư viện");
        assertThat(intro.path("durationMinutes").asInt()).isEqualTo(30);
        assertThat(intro.path("open").asBoolean()).isTrue();

        JsonNode attempt = postAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class/attempts", Map.of());
        assertThat(attempt.path("official").asBoolean()).isTrue();
        assertThat(attempt.path("questions").get(0).has("correctIndex")).isFalse();
        String id = attempt.path("id").asText();
        JsonNode qs = attempt.path("questions");
        var answers = Map.of(qs.get(0).path("id").asText(), List.of("0"),
                qs.get(1).path("id").asText(), List.of("post", "200"),
                qs.get(2).path("id").asText(), List.of("POST /loans để mượn sách, PATCH /loans/{id} để trả sách"));
        call(STUDENT, put("/api/student/attempts/" + id + "/answers").contentType(JSON).content(json(Map.of("answers", answers))));
        JsonNode result = postAs(STUDENT, "/api/student/attempts/" + id + "/submit", Map.of());
        JsonNode review = result.path("review");
        assertThat(review.get(0).path("status").asText()).isEqualTo("CORRECT");
        assertThat(review.get(1).path("status").asText()).isEqualTo("PARTIAL");
        assertThat(review.get(1).path("points").asDouble()).isEqualTo(1.5);
        assertThat(review.get(2).path("status").asText()).isEqualTo("PENDING");
        assertThat(result.path("provisional").asBoolean()).isTrue();
        double official = result.path("score").asDouble();
        mvc.perform(post("/api/student/attempts/" + id + "/submit").headers(auth(STUDENT))).andExpect(status().isBadRequest());

        // Lượt 2 is practice: it never changes the official score.
        JsonNode practice = postAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class/attempts", Map.of());
        assertThat(practice.path("number").asInt()).isEqualTo(2);
        assertThat(practice.path("official").asBoolean()).isFalse();
        postAs(STUDENT, "/api/student/attempts/" + practice.path("id").asText() + "/submit", Map.of());
        var summary = getAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class").path("attempts");
        assertThat(summary.size()).isEqualTo(2);
        assertThat(summary.get(0).path("score").asDouble()).isEqualTo(official);

        // Phúc khảo: only lượt 1, one waiting request per question.
        String q2 = qs.get(1).path("id").asText();
        mvc.perform(post("/api/student/attempts/" + practice.path("id").asText() + "/appeals").headers(auth(STUDENT))
                .contentType(JSON).content(json(Map.of("questionId", q2, "reason", "x")))).andExpect(status().isBadRequest());
        String appeal = postAs(STUDENT, "/api/student/attempts/" + id + "/appeals",
                Map.of("questionId", q2, "reason", "Em ghi 201 Created cũng đúng.")).path("id").asText();
        mvc.perform(post("/api/student/attempts/" + id + "/appeals").headers(auth(STUDENT))
                .contentType(JSON).content(json(Map.of("questionId", q2, "reason", "lần nữa")))).andExpect(status().isBadRequest());
        assertThat(getAs(LECTURER, "/api/lecturer/appeals?status=PENDING").toString()).contains(appeal);

        mvc.perform(post("/api/lecturer/appeals/" + appeal + "/respond").headers(auth(LECTURER)).contentType(JSON)
                .content(json(Map.of("newPoints", 5, "response", "x")))).andExpect(status().isBadRequest());
        var answered = postAs(LECTURER, "/api/lecturer/appeals/" + appeal + "/respond",
                Map.of("newPoints", 3, "response", "Chấp nhận, chấm lại câu 2."));
        assertThat(answered.path("status").asText()).isEqualTo("RESPONDED");
        assertThat(answered.path("newTotal").asDouble()).isEqualTo(official + 1.5);
        var after = getAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class").path("attempts").get(0);
        assertThat(after.path("score").asDouble()).isEqualTo(official + 1.5);
        assertThat(after.path("previousScore").asDouble()).isEqualTo(official);
        assertThat(getAs(STUDENT, "/api/notifications").toString()).contains("Điểm Lượt 1 đã được cập nhật");
        assertThat(getAs(STUDENT, "/api/student/appeals/" + appeal).path("response").asText()).isEqualTo("Chấp nhận, chấm lại câu 2.");
    }

    @Test
    void beforeClassWorkIsSubmittedOnce() throws Exception {
        String lesson = cse301Lesson(2);
        var pre = getAs(STUDENT, "/api/student/lessons/" + lesson + "/pre-class");
        assertThat(pre.path("open").asBoolean()).isTrue();
        var answers = new java.util.HashMap<String, List<String>>();
        pre.path("questions").forEach(q -> answers.put(q.path("id").asText(), List.of("0")));
        call(STUDENT, put("/api/student/lessons/" + lesson + "/pre-class/answers").contentType(JSON)
                .content(json(Map.of("answers", answers))));
        var done = postAs(STUDENT, "/api/student/lessons/" + lesson + "/pre-class/submit", Map.of());
        assertThat(done.path("submitted").asBoolean()).isTrue();
        assertThat(done.path("score").asDouble()).isEqualTo(done.path("maxScore").asDouble());
        mvc.perform(post("/api/student/lessons/" + lesson + "/pre-class/submit").headers(auth(STUDENT)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void afterClassWorkIsLockedBeforeItOpens() throws Exception {
        String lesson = cse301Lesson(2);
        var post = getAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class");
        assertThat(post.path("open").asBoolean()).isFalse();
        assertThat(post.path("lockReason").asText()).isEqualTo("Mở sau buổi học · 30 phút");
        mvc.perform(post("/api/student/lessons/" + lesson + "/post-class/attempts").headers(auth(STUDENT)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lecturerApprovesAiDraftOfAnEssay() throws Exception {
        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        var items = getAs(LECTURER, "/api/lecturer/courses/" + course + "/essay-reviews");
        assertThat(items.size()).isGreaterThan(0);
        JsonNode item = items.get(items.size() - 1);
        call(LECTURER, post("/api/lecturer/attempts/" + item.path("attemptId").asText() + "/essay-approve").contentType(JSON)
                .content(json(Map.of("questionId", item.path("questionId").asText(), "points", 4))));
        assertThat(getAs(LECTURER, "/api/lecturer/courses/" + course + "/essay-reviews").size()).isEqualTo(items.size() - 1);
    }
}
