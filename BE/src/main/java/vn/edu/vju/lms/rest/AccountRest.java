package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.vju.lms.common.web.PageResponse;
import vn.edu.vju.lms.wrapper.AccountWrappers.DeleteRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportCheck;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportResult;
import vn.edu.vju.lms.wrapper.AccountWrappers.ResetPasswordResponse;
import vn.edu.vju.lms.wrapper.AccountWrappers.RoleRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;

@Tag(name = "Admin · Quản lý tài khoản", description = "Mục 6.1 – 6.6")
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
public interface AccountRest {

    @Operation(summary = "Tìm theo mã, họ tên hoặc email; lọc theo vai trò và trạng thái; phân trang")
    @GetMapping
    ResponseEntity<PageResponse<AccountWrapper>> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) String role, @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "8") int size);

    @Operation(summary = "Chi tiết tài khoản")
    @GetMapping("/{id}")
    ResponseEntity<AccountWrapper> get(@PathVariable String id);

    @Operation(summary = "Đổi vai trò")
    @PutMapping("/{id}/role")
    ResponseEntity<AccountWrapper> changeRole(@PathVariable String id, @Valid @RequestBody RoleRequest request);

    @Operation(summary = "Đặt lại mật khẩu, gửi mật khẩu tạm qua email; tài khoản phải đổi ở lần đăng nhập tiếp theo")
    @PostMapping("/{id}/reset-password")
    ResponseEntity<ResetPasswordResponse> resetPassword(@PathVariable String id);

    @Operation(summary = "Vô hiệu hóa tài khoản (giữ nguyên dữ liệu)")
    @PostMapping("/{id}/deactivate")
    ResponseEntity<AccountWrapper> deactivate(@PathVariable String id);

    @Operation(summary = "Kích hoạt lại tài khoản")
    @PostMapping("/{id}/activate")
    ResponseEntity<AccountWrapper> activate(@PathVariable String id);

    @Operation(summary = "Xóa tài khoản, phải nhập lại đúng mã tài khoản để xác nhận")
    @PostMapping("/{id}/delete")
    ResponseEntity<Void> delete(@PathVariable String id, @RequestBody DeleteRequest request);

    @Operation(summary = "Import · Kiểm tra dữ liệu trước khi nhập")
    @PostMapping("/import/check")
    ResponseEntity<ImportCheck> checkImport(@Valid @RequestBody ImportRequest request);

    @Operation(summary = "Import · Nhập các dòng hợp lệ, bỏ qua dòng lỗi")
    @PostMapping("/import")
    ResponseEntity<ImportResult> importAccounts(@Valid @RequestBody ImportRequest request);
}
