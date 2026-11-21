package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.entity.ClassInfo;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;

/** The class grade sheet: roster, names and recorded scores, visible only inside the caller's class scope. */
class GradebookRestTest extends AbstractApiTest {
    private String classId;
    private String publishedId;
    private String draftId;
    private String otherLecturer;

    @BeforeEach
    void classWithOneSubmission() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        classId = "book-class-" + suffix;
        publishedId = "book-exam-" + suffix;
        draftId = "book-draft-" + suffix;
        otherLecturer = "GV-book-" + suffix;
        account(otherLecturer);
        tx.executeWithoutResult(s -> {
            ClassInfo info = new ClassInfo();
            info.setId(classId);
            info.setCourseId("cs301");
            info.setName(classId);
            info.setTerm("I");
            info.setYear("2026-2027");
            info.setRound("1");
            info.setTeacherId(LECTURER);
            info.setStudentIds(new ArrayList<>(List.of(STUDENT, OTHER_STUDENT)));
            classDao.persist(info);
        });
        createAssignment(publishedId, true);
        createAssignment(draftId, false);
        mvc.perform(put("/api/assessments/" + publishedId).headers(auth(STUDENT)).contentType(JSON)
                .content(json(Map.of("draft", Map.of("answers", List.of("1")))))).andExpect(status().isOk());
        mvc.perform(put("/api/assessments/" + publishedId).headers(auth(STUDENT)).contentType(JSON)
                .content(json(Map.of("result", Map.of("answers", List.of("1")))))).andExpect(status().isOk());
    }

    private void createAssignment(String id, boolean published) throws Exception {
        mvc.perform(post("/api/assignments").headers(auth(LECTURER)).contentType(JSON)
                .content(json(Map.of("id", id, "classId", classId, "title", "Sổ điểm " + id, "minutes", 10,
                        "attempts", 1, "opens", "2020-01-01T00:00", "closes", "2099-01-01T00:00",
                        "published", published, "questions", List.of(Map.of("type", "choice",
                                "text", "Which answer is correct?", "options", List.of("Wrong", "Right"),
                                "correct", "1", "explanation", "Because", "points", 10))))))
                .andExpect(status().isCreated());
    }

    private void account(String id) {
        UserAccount user = new UserAccount();
        user.setId(id);
        user.setName("Giảng viên khác " + id);
        user.setEmail(id.toLowerCase() + "@example.test");
        user.setEmailHash(aesService.blindIndex(user.getEmail()));
        user.setKind("teacher");
        user.setRole(Role.LECTURER);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        tx.executeWithoutResult(s -> userDao.persist(user));
    }

    private JsonNode read(String caller, String id) throws Exception {
        return mapper.readTree(mvc.perform(get("/api/class-info/" + id + "/gradebook").headers(auth(caller)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private static JsonNode student(JsonNode book, String id) {
        for (JsonNode row : book.get("students")) {
            if (id.equals(row.get("id").asText())) {
                return row;
            }
        }
        throw new AssertionError("Student not in grade sheet: " + id);
    }

    @Test
    void lecturerSeesRosterNamesAndRecordedScores() throws Exception {
        JsonNode book = read(LECTURER, classId);
        assertThat(book.get("classId").asText()).isEqualTo(classId);
        assertThat(book.get("students")).hasSize(2);
        JsonNode submitted = student(book, STUDENT);
        assertThat(submitted.get("name").asText()).isEqualTo("Người dùng " + STUDENT);
        assertThat(submitted.get("email").asText()).isEqualTo("sv001@example.edu");
        assertThat(submitted.get("grades")).hasSize(1);
        assertThat(submitted.get("grades").get(0).get("assignmentId").asText()).isEqualTo(publishedId);
        assertThat(submitted.get("grades").get(0).get("score").asDouble()).isEqualTo(10.0);
        JsonNode missing = student(book, OTHER_STUDENT);
        assertThat(missing.get("grades").get(0).has("score")).isFalse();
    }

    @Test
    void onlyPublishedAssignmentsAreColumns() throws Exception {
        JsonNode columns = read(LECTURER, classId).get("assignments");
        assertThat(columns).hasSize(1);
        assertThat(columns.get(0).get("id").asText()).isEqualTo(publishedId);
        assertThat(columns.toString()).doesNotContain(draftId);
    }

    @Test
    void adminCanReadAnyClass() throws Exception {
        assertThat(read(ADMIN, classId).get("students")).hasSize(2);
    }

    @Test
    void outsideLecturerStudentAndUnknownClassAreForbidden() throws Exception {
        for (String caller : List.of(otherLecturer, STUDENT, OTHER_STUDENT)) {
            mvc.perform(get("/api/class-info/" + classId + "/gradebook").headers(auth(caller)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/class-info/no-such-class/gradebook").headers(auth(LECTURER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/class-info/" + classId + "/gradebook")).andExpect(status().is4xxClientError());
    }
}
