package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import vn.edu.vju.lms.security.Role;

public final class AuthWrappers {

    private AuthWrappers() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, AccountWrapper account) {
    }

    /** oldPassword is only checked when the account is not in the forced first-login change (mục 1.2). */
    public record ChangePasswordRequest(String oldPassword, @NotBlank String newPassword, String confirmPassword) {
    }

    public record AccountWrapper(String id, String name, String email, Role role, String roleLabel, String unit,
            String major, boolean active, boolean mustChange, Instant createdAt, Instant lastLoginAt) {
    }
}
