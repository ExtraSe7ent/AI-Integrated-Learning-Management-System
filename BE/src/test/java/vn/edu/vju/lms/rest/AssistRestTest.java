package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import vn.edu.vju.lms.AbstractApiTest;

/** Figma "06 · AI": nhắc hạn, trợ lý theo học liệu, luyện tập, chấm nháp tự luận, phân tích học tập. */
class AssistRestTest extends AbstractApiTest {

    @Test
    void tutorAnswersFromSlidesAndPracticeIsGeneratedFromPages() throws Exception {
        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        String lesson = postAs(LECTURER, "/api/courses/" + course + "/lessons", Map.of("title", "Bai tro ly")).path("id").asText();
        mvc.perform(multipart("/api/lessons/" + lesson + "/slide")
                        .file(new MockMultipartFile("file", "Tro_ly.pdf", "application/pdf", textPdf(
                                "PUT replaces the whole resource representation on the server",
                                "PATCH updates only part of a resource and keeps other fields")))
                        .headers(auth(LECTURER)))
                .andExpect(status().isOk());
        postAs(LECTURER, "/api/lessons/" + lesson + "/publish", Map.of());

        JsonNode answer = postAs(STUDENT, "/api/student/assist/lessons/" + lesson + "/ask", Map.of("question", "PATCH updates what?"));
        assertThat(answer.path("grounded").asBoolean()).isTrue();
        assertThat(answer.path("pages").get(0).asInt()).isEqualTo(2);
        assertThat(answer.path("answer").asText()).containsIgnoringCase("patch");

        JsonNode outside = postAs(STUDENT, "/api/student/assist/lessons/" + lesson + "/ask", Map.of("question", "Kubernetes autoscaling"));
        assertThat(outside.path("grounded").asBoolean()).isFalse();
        assertThat(outside.path("pages").size()).isZero();

        JsonNode practice = postAs(STUDENT, "/api/student/assist/lessons/" + lesson + "/practice",
                Map.of("fromPage", 1, "toPage", 2, "count", 2));
        assertThat(practice.path("questions").size()).isEqualTo(2);
        JsonNode first = practice.path("questions").get(0);
        assertThat(first.path("options").size()).isGreaterThanOrEqualTo(2);
        assertThat(first.path("correctIndex").asInt()).isBetween(0, first.path("options").size() - 1);
    }

    @Test
    void lecturerApprovesEssayDraftAndSeesInsights() throws Exception {
        String lesson = cse301Lesson(1);
        JsonNode attempt = postAs(STUDENT, "/api/student/lessons/" + lesson + "/post-class/attempts", Map.of());
        String id = attempt.path("id").asText();
        JsonNode qs = attempt.path("questions");
        var answers = Map.of(qs.get(0).path("id").asText(), List.of("1"),
                qs.get(1).path("id").asText(), List.of("get", "404"),
                qs.get(2).path("id").asText(), List.of("POST /loans tạo lượt mượn"));
        call(STUDENT, put("/api/student/attempts/" + id + "/answers").contentType(JSON).content(json(Map.of("answers", answers))));
        postAs(STUDENT, "/api/student/attempts/" + id + "/submit", Map.of());

        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        JsonNode draft = null;
        for (JsonNode d : getAs(LECTURER, "/api/lecturer/assist/courses/" + course + "/essay-drafts")) {
            if (id.equals(d.path("attemptId").asText())) {
                draft = d;
            }
        }
        assertThat(draft).isNotNull();
        String essay = draft.path("questionId").asText();
        JsonNode approved = postAs(LECTURER, "/api/lecturer/assist/attempts/" + id + "/questions/" + essay + "/approve",
                Map.of("points", 1.5, "comment", "Cần bổ sung mã lỗi 409."));
        assertThat(approved.path("aiPoints").asDouble()).isEqualTo(draft.path("aiPoints").asDouble());
        for (JsonNode d : getAs(LECTURER, "/api/lecturer/assist/courses/" + course + "/essay-drafts")) {
            assertThat(d.path("attemptId").asText() + d.path("questionId").asText()).isNotEqualTo(id + essay);
        }
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/lecturer/assist/attempts/" + id + "/questions/" + essay + "/approve")
                        .headers(auth(LECTURER)).contentType(JSON).content(json(Map.of("points", 99))))
                .andExpect(status().isBadRequest());

        JsonNode insights = getAs(LECTURER, "/api/lecturer/assist/courses/" + course + "/insights");
        assertThat(insights.path("courseCode").asText()).isEqualTo("CSE301");
        assertThat(insights.path("attempts").asInt()).isPositive();
        assertThat(insights.path("rows").isArray()).isTrue();
    }

    @Test
    void reminderScanRecordsEachDeadlineOnce() throws Exception {
        assertThat(getAs(ADMIN, "/api/admin/reminders/due").isArray()).isTrue();
        JsonNode first = postAs(ADMIN, "/api/admin/reminders/send", Map.of());
        JsonNode second = postAs(ADMIN, "/api/admin/reminders/send", Map.of());
        assertThat(second.path("recorded").asInt()).isZero();
        assertThat(getAs(ADMIN, "/api/admin/reminders/log").size()).isGreaterThanOrEqualTo(first.path("recorded").asInt());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/reminders/due")
                .headers(auth(STUDENT))).andExpect(status().isForbidden());
    }

    private static byte[] textPdf(String... pages) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String text : pages) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    stream.newLineAtOffset(50, 700);
                    stream.showText(text);
                    stream.endText();
                }
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}
