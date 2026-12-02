package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.config.DataSeeder;

/** Mục 6.1 – 6.6: tìm, lọc, import, đổi vai trò, đặt lại mật khẩu, vô hiệu hóa, xóa. */
class AdminAccountRestTest extends AbstractApiTest {

    @Test
    void searchAndFilterAccounts() throws Exception {
        var lecturers = getAs(ADMIN, "/api/admin/accounts?role=giang-vien&active=true&size=50");
        assertThat(lecturers.path("totalElements").asInt()).isGreaterThanOrEqualTo(4);
        lecturers.path("content").forEach(a -> assertThat(a.path("role").asText()).isEqualTo("giang-vien"));
        var byName = getAs(ADMIN, "/api/admin/accounts?q=nguyen quang anh");
        assertThat(byName.path("content").get(0).path("id").asText()).isEqualTo(STUDENT);
        assertThat(getAs(ADMIN, "/api/admin/accounts?active=false&q=23110158").path("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void importSkipsRowsWithErrors() throws Exception {
        var rows = List.of(
                Map.of("row", 2, "code", "25110001", "name", "Sinh viên A", "email", "a@example.edu"),
                Map.of("row", 12, "code", STUDENT, "name", "Trùng mã", "email", "b@example.edu"),
                Map.of("row", 27, "code", "25110002", "name", "Sai email", "email", "an@"));
        var check = postAs(ADMIN, "/api/admin/accounts/import/check", Map.of("role", "sinh-vien", "rows", rows));
        assertThat(check.path("valid").asInt()).isEqualTo(1);
        assertThat(check.path("issues").get(0).path("message").asText()).isEqualTo("Mã tài khoản đã tồn tại");
        assertThat(check.path("issues").get(1).path("message").asText()).isEqualTo("Email sai định dạng");
        var result = postAs(ADMIN, "/api/admin/accounts/import", Map.of("role", "sinh-vien", "rows", rows));
        assertThat(result.path("message").asText()).isEqualTo("Đã nhập 1 tài khoản");
        assertThat(getAs(ADMIN, "/api/admin/accounts/25110001").path("mustChange").asBoolean()).isTrue();
    }

    @Test
    void roleResetDeactivateAndDeleteWithConfirmation() throws Exception {
        postAs(ADMIN, "/api/admin/accounts/import", Map.of("role", "giang-vien",
                "rows", List.of(Map.of("code", "GV090", "name", "Giảng viên thử", "email", "gv090@example.edu"))));
        var admin = auth(ADMIN);
        mvc.perform(put("/api/admin/accounts/GV090/role").headers(admin).contentType(JSON).content(json(Map.of("role", "truong-khoa"))))
                .andExpect(jsonPath("$.role").value("truong-khoa"));
        mvc.perform(post("/api/admin/accounts/GV090/reset-password").headers(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emailed").value(false))
                .andExpect(jsonPath("$.temporaryPassword").value(DataSeeder.PASSWORD));
        mvc.perform(post("/api/admin/accounts/GV090/deactivate").headers(admin)).andExpect(jsonPath("$.active").value(false));
        mvc.perform(post("/api/auth/login").contentType(JSON).content(json(Map.of("username", "GV090", "password", DataSeeder.PASSWORD))))
                .andExpect(jsonPath("$.code").value("LOCKED"));
        mvc.perform(post("/api/admin/accounts/GV090/delete").headers(admin).contentType(JSON).content(json(Map.of("confirmCode", "GV09"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/accounts/GV090/delete").headers(admin).contentType(JSON).content(json(Map.of("confirmCode", "GV090"))))
                .andExpect(status().isNoContent());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/accounts/GV090").headers(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void lecturerAssignedToACourseCannotBeDeleted() throws Exception {
        mvc.perform(post("/api/admin/accounts/" + LECTURER + "/delete").headers(auth(ADMIN)).contentType(JSON)
                        .content(json(Map.of("confirmCode", LECTURER))))
                .andExpect(status().isBadRequest());
    }
}
