package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.service.CourseCards;

/** Mục 5.1 – 5.5: tổng quan khoa, tạo khóa học, thêm và gỡ sinh viên. */
class DeanCourseRestTest extends AbstractApiTest {

    private Map<String, Object> course(String code) {
        return Map.of("code", code, "credits", 3, "semester", CourseCards.CURRENT_SEMESTER, "name", "Học máy ứng dụng",
                "leaderId", "TN002", "lecturerId", "GV004");
    }

    @Test
    void overviewShowsFacultyNumbers() throws Exception {
        var overview = getAs(DEAN, "/api/dean/overview");
        assertThat(overview.path("semester").asText()).isEqualTo(CourseCards.CURRENT_SEMESTER);
        assertThat(overview.path("courses").asInt()).isGreaterThanOrEqualTo(3);
        assertThat(overview.path("students").asInt()).isGreaterThan(0);
    }

    @Test
    void createCourseNotifiesPeopleAndRejectsDuplicateCode() throws Exception {
        var created = postAs(DEAN, "/api/dean/courses", course("CSE905"));
        assertThat(created.path("message").asText()).isEqualTo("Đã tạo khóa học CSE905 · đã thông báo giảng viên và trưởng nhóm HP");
        assertThat(created.path("course").path("studentCount").asInt()).isZero();
        assertThat(created.path("course").path("recentlyCreated").asBoolean()).isTrue();
        mvc.perform(post("/api/dean/courses").headers(auth(DEAN)).contentType(JSON).content(json(course("cse905"))))
                .andExpect(status().isBadRequest());
        assertThat(getAs("GV004", "/api/lecturer/courses").toString()).contains("CSE905");
        assertThat(getAs("TN002", "/api/leader/courses").toString()).contains("CSE905");
        assertThat(getAs("GV004", "/api/notifications").toString()).contains("CSE905");
        var tasks = getAs(DEAN, "/api/dean/overview").path("tasks").toString();
        assertThat(tasks).contains("CSE905 chưa có sinh viên");
    }

    @Test
    void lecturerMustHaveTheLecturerRole() throws Exception {
        var body = new java.util.HashMap<>(course("CSE906"));
        body.put("lecturerId", STUDENT);
        mvc.perform(post("/api/dean/courses").headers(auth(DEAN)).contentType(JSON).content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addStudentsFromExcelSkipsInvalidRowsThenRemove() throws Exception {
        String id = postAs(DEAN, "/api/dean/courses", course("CSE907")).path("course").path("id").asText();
        var rows = List.of(Map.of("row", 2, "code", "23110160"), Map.of("row", 3, "code", "23110161"),
                Map.of("row", 12, "code", "23110999"), Map.of("row", 27, "code", "2311O204"));
        var check = postAs(DEAN, "/api/dean/courses/" + id + "/students/check", Map.of("rows", rows));
        assertThat(check.path("valid").asInt()).isEqualTo(2);
        assertThat(check.path("issues").toString()).contains("Không tìm thấy trong hệ thống", "Sai định dạng mã");
        var added = postAs(DEAN, "/api/dean/courses/" + id + "/students", Map.of("rows", rows));
        assertThat(added.path("message").asText()).isEqualTo("Đã thêm 2 sinh viên vào khóa học CSE907");
        assertThat(getAs("23110160", "/api/student/courses").toString()).contains("CSE907");
        var removed = postAs(DEAN, "/api/dean/courses/" + id + "/students/remove", Map.of("codes", List.of("23110160")));
        assertThat(removed.path("count").asInt()).isEqualTo(1);
        assertThat(getAs("23110160", "/api/student/courses").toString()).doesNotContain("CSE907");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/dean/courses/" + id).headers(auth(DEAN)))
                .andExpect(jsonPath("$.students.length()").value(1));
    }
}
