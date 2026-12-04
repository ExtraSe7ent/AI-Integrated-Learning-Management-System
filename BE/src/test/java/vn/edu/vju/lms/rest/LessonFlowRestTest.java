package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import vn.edu.vju.lms.AbstractApiTest;

/** Mục 3.3 – 3.6, 2.3: tạo bài, tải slide, công bố, cập nhật bài đã công bố, sinh viên xem slide. */
class LessonFlowRestTest extends AbstractApiTest {

    private static final String STUDENT_B = "23110150";

    private Map<String, Object> mcq(String content, int correct) {
        return Map.of("phase", "PRE", "type", "MCQ", "content", content, "options", List.of("A", "B", "C"),
                "correctIndex", correct, "points", 1);
    }

    @Test
    void lessonLifecycleFromDraftToPublishedUpdate() throws Exception {
        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        JsonNode lesson = postAs(LECTURER, "/api/courses/" + course + "/lessons", Map.of("title", "Bài 7: Caching và hiệu năng API"));
        String id = lesson.path("id").asText();
        assertThat(lesson.path("status").asText()).isEqualTo("DRAFT");
        assertThat(lesson.path("hasSlide").asBoolean()).isFalse();

        var lecturer = auth(LECTURER);
        mvc.perform(post("/api/lessons/" + id + "/publish").headers(lecturer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cần có slide trước khi công bố bài."));
        mvc.perform(multipart("/api/lessons/" + id + "/slide")
                        .file(new MockMultipartFile("file", "slide.txt", "text/plain", "x".getBytes())).headers(lecturer))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/lessons/" + id + "/slide")
                        .file(new MockMultipartFile("file", "Caching_Bai7.pdf", "application/pdf", pdf(2))).headers(lecturer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slide.pages").value(2))
                .andExpect(jsonPath("$.slide.fileName").value("Caching_Bai7.pdf"));
        String question = postAs(LECTURER, "/api/lessons/" + id + "/questions", mcq("Cache-Control dùng để làm gì?", 0)).path("id").asText();
        mvc.perform(put("/api/lessons/" + id + "/schedule").headers(lecturer).contentType(JSON)
                        .content(json(Map.of("phase", "PRE", "openAt", "2026-12-10T10:00:00Z", "closeAt", "2026-12-09T10:00:00Z"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Giờ đóng phải sau giờ mở."));

        // Draft lessons are invisible to students.
        String studentCourse = courseId(STUDENT_B, "/api/student/courses", "CSE301");
        assertThat(getAs(STUDENT_B, "/api/student/courses/" + studentCourse + "/outline").toString()).doesNotContain("Bài 7");

        postAs(LECTURER, "/api/lessons/" + id + "/publish", Map.of());
        assertThat(getAs(STUDENT_B, "/api/student/courses/" + studentCourse + "/outline").toString()).contains("Bài 7");
        var progress = postAs(STUDENT_B, "/api/student/lessons/" + id + "/slide-progress", Map.of("page", 2));
        assertThat(progress.path("slideDone").asBoolean()).isTrue();
        assertThat(progress.path("justCompleted").asBoolean()).isTrue();

        // Editing a published lesson waits for "Cập nhật"; students keep the old version until then.
        call(LECTURER, put("/api/questions/" + question).contentType(JSON).content(json(mcq("Cache-Control điều khiển điều gì?", 1))));
        postAs(LECTURER, "/api/lessons/" + id + "/questions", mcq("ETag là gì?", 2));
        var pending = getAs(LECTURER, "/api/lessons/" + id + "/pending-changes");
        assertThat(pending.path("changes").size()).isEqualTo(2);
        assertThat(pending.path("changes").toString()).contains("Câu 1 · Đã sửa", "Câu 2 · Mới", "đổi đáp án đúng");
        var pre = getAs(STUDENT_B, "/api/student/lessons/" + id + "/pre-class");
        assertThat(pre.path("questions").size()).isEqualTo(1);
        assertThat(pre.path("questions").get(0).path("content").asText()).isEqualTo("Cache-Control dùng để làm gì?");

        postAs(LECTURER, "/api/lessons/" + id + "/apply-changes", Map.of());
        pre = getAs(STUDENT_B, "/api/student/lessons/" + id + "/pre-class");
        assertThat(pre.path("questions").size()).isEqualTo(2);
        assertThat(pre.path("questions").get(0).path("content").asText()).isEqualTo("Cache-Control điều khiển điều gì?");
        assertThat(getAs(STUDENT_B, "/api/notifications").toString()).contains("vừa được cập nhật");
    }

    @Test
    void courseLeaderSeesMaterialsButCannotEditThem() throws Exception {
        String lesson = cse301Lesson(1);
        assertThat(getAs(LEADER, "/api/lessons/" + lesson).path("lesson").path("status").asText()).isEqualTo("PUBLISHED");
        mvc.perform(post("/api/lessons/" + lesson + "/questions").headers(auth(LEADER)).contentType(JSON)
                        .content(json(mcq("x", 0))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/lessons/" + lesson + "/questions").headers(auth("GV002")).contentType(JSON)
                        .content(json(mcq("x", 0))))
                .andExpect(status().isForbidden());
    }

    @Test
    void fillInQuestionAllowsAtMostFiveBlanks() throws Exception {
        String lesson = cse301Lesson(3);
        mvc.perform(post("/api/lessons/" + lesson + "/questions").headers(auth(LECTURER)).contentType(JSON)
                        .content(json(Map.of("phase", "POST", "type", "FILL", "content", "a ___ b ___ c ___ d ___ e ___ f ___",
                                "blanks", List.of(List.of("1"), List.of("2"), List.of("3"), List.of("4"), List.of("5"), List.of("6")),
                                "points", 3))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Một câu điền từ có tối đa 5 chỗ trống."));
    }
}
