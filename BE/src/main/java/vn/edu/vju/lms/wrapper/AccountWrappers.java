package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import vn.edu.vju.lms.security.Role;

/** Admin account management (mục 6.1 – 6.6). */
public final class AccountWrappers {

    private AccountWrappers() {
    }

    public record RoleRequest(@NotNull Role role) {
    }

    /** temporaryPassword is only returned when no mail server is configured, so the admin can pass it on. */
    public record ResetPasswordResponse(String email, boolean emailed, String temporaryPassword) {
    }

    public record DeleteRequest(String confirmCode) {
    }

    public record ImportRow(Integer row, String code, String name, String email, String unit, String major) {
    }

    public record ImportRequest(@NotNull Role role, @NotNull List<ImportRow> rows) {
    }

    public record RowIssue(int row, String code, String message) {
    }

    public record ImportCheck(int total, int valid, List<RowIssue> issues) {
    }

    public record ImportResult(int imported, long totalAccounts, String message) {
    }
}
