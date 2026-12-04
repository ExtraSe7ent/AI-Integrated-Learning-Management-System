package vn.edu.vju.lms.service;

import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;
import vn.edu.vju.lms.wrapper.AuthWrappers.ChangePasswordRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginResponse;

/** Đăng nhập, đặt mật khẩu mới, hồ sơ cá nhân (mục 1.1 – 1.3). */
public interface AuthService {

    String INVALID = "Không đăng nhập được. Mã tài khoản hoặc mật khẩu chưa đúng.";
    String LOCKED = "Tài khoản đang bị khóa. Liên hệ phòng Đào tạo để được mở khóa.";

    LoginResponse login(LoginRequest request);

    AccountWrapper me();

    AccountWrapper changePassword(ChangePasswordRequest request);

    static AccountWrapper toWrapper(UserAccount user) {
        return new AccountWrapper(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getRole() == null ? null : user.getRole().label(), user.getUnit(), user.getMajor(),
                user.isActive(), user.isMustChange(), user.getCreatedAt(), user.getLastLoginAt());
    }
}
