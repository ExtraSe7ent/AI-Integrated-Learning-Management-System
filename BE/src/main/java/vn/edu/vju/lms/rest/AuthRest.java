package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;
import vn.edu.vju.lms.wrapper.AuthWrappers.ChangePasswordRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginResponse;

@Tag(name = "Tài khoản", description = "Đăng nhập, đặt mật khẩu mới, hồ sơ (mục 1.1 – 1.3)")
@RequestMapping("/api/auth")
public interface AuthRest {

    @Operation(summary = "Đăng nhập bằng mã tài khoản và mật khẩu, trả về JWT")
    @PostMapping("/login")
    ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request);

    @Operation(summary = "Hồ sơ của tài khoản đang đăng nhập")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    ResponseEntity<AccountWrapper> me();

    @Operation(summary = "Đặt mật khẩu mới (lần đầu đăng nhập) hoặc đổi mật khẩu")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/change-password")
    ResponseEntity<AccountWrapper> changePassword(@Valid @RequestBody ChangePasswordRequest request);
}
