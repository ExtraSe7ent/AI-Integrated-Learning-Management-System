package vn.edu.vju.lms.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.config.DataSeeder;

/** Mục 1.1 – 1.3: đăng nhập, tài khoản bị khóa, đặt mật khẩu mới lần đầu. */
class AuthRestTest extends AbstractApiTest {

    private String login(String user, String password) throws Exception {
        return json(Map.of("username", user, "password", password));
    }

    @Test
    void loginReturnsTokenAndRoleAndIgnoresLetterCase() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(JSON).content(login("gv001", DataSeeder.PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.account.id").value(LECTURER))
                .andExpect(jsonPath("$.account.role").value("giang-vien"))
                .andExpect(jsonPath("$.account.passwordHash").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownAccountGetTheStoryboardMessage() throws Exception {
        for (String user : new String[] {STUDENT, "khongtontai"}) {
            mvc.perform(post("/api/auth/login").contentType(JSON).content(login(user, "sai-mat-khau")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID"))
                    .andExpect(jsonPath("$.message").value("Không đăng nhập được. Mã tài khoản hoặc mật khẩu chưa đúng."));
        }
    }

    @Test
    void deactivatedAccountIsLocked() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(JSON).content(login("23110158", DataSeeder.PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOCKED"))
                .andExpect(jsonPath("$.message").value("Tài khoản đang bị khóa. Liên hệ phòng Đào tạo để được mở khóa."));
    }

    @Test
    void firstLoginMustSetANewPasswordBeforeAnythingElse() throws Exception {
        var headers = auth(DataSeeder.FIRST_LOGIN);
        mvc.perform(get("/api/auth/me").headers(headers)).andExpect(jsonPath("$.mustChange").value(true));
        mvc.perform(get("/api/student/overview").headers(headers)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/change-password").headers(headers).contentType(JSON)
                        .content(json(Map.of("newPassword", "1234567", "confirmPassword", "1234567"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Ít nhất 8 ký tự."));
        mvc.perform(post("/api/auth/change-password").headers(headers).contentType(JSON)
                        .content(json(Map.of("newPassword", "matkhau-moi", "confirmPassword", "matkhau-khac"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Mật khẩu nhập lại chưa khớp."));
        mvc.perform(post("/api/auth/change-password").headers(headers).contentType(JSON)
                        .content(json(Map.of("newPassword", "matkhau-moi", "confirmPassword", "matkhau-moi"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mustChange").value(false));
        mvc.perform(get("/api/student/overview").headers(headers)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(JSON).content(login(DataSeeder.FIRST_LOGIN, "matkhau-moi")))
                .andExpect(status().isOk());
    }

    @Test
    void endpointsNeedATokenAndTheRightRole() throws Exception {
        mvc.perform(get("/api/student/overview")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/accounts").headers(auth(STUDENT))).andExpect(status().isForbidden());
        mvc.perform(get("/api/dean/overview").headers(auth(LECTURER))).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/overview").headers(auth(DEAN))).andExpect(status().isForbidden());
    }
}
