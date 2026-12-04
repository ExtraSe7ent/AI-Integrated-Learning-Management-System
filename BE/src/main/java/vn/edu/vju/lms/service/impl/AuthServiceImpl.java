package vn.edu.vju.lms.service.impl;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.AuthenticationFailedException;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.JwtService;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AuthService;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;
import vn.edu.vju.lms.wrapper.AuthWrappers.ChangePasswordRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginResponse;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    public static final int MIN_PASSWORD = 8;

    private final IUserAccountDao userDao;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(IUserAccountDao userDao, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserAccount user = userDao.findByLogin(request.username())
                .filter(u -> u.getPasswordHash() != null && passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new AuthenticationFailedException("INVALID", INVALID));
        if (!user.isActive()) {
            throw new AuthenticationFailedException("LOCKED", LOCKED);
        }
        user.setLastLoginAt(Instant.now());
        log.info("Login {}", user.getId());
        return new LoginResponse(jwtService.issue(user.getId()), AuthService.toWrapper(user));
    }

    @Override
    @Transactional(readOnly = true)
    public AccountWrapper me() {
        return AuthService.toWrapper(current());
    }

    @Override
    @Transactional
    public AccountWrapper changePassword(ChangePasswordRequest request) {
        UserAccount user = current();
        if (!user.isMustChange() && (!StringUtils.hasText(request.oldPassword())
                || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash()))) {
            throw new BusinessRuleException("Mật khẩu hiện tại chưa đúng.");
        }
        if (request.newPassword().length() < MIN_PASSWORD) {
            throw new BusinessRuleException("Ít nhất 8 ký tự.");
        }
        if (request.confirmPassword() != null && !request.confirmPassword().equals(request.newPassword())) {
            throw new BusinessRuleException("Mật khẩu nhập lại chưa khớp.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChange(false);
        log.info("Password changed for {}", user.getId());
        return AuthService.toWrapper(user);
    }

    private UserAccount current() {
        return userDao.findById(UserPrincipal.current().id())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
    }
}
