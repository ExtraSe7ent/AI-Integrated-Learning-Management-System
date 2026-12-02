package vn.edu.vju.lms.service.impl;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.common.web.PageResponse;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AccountService;
import vn.edu.vju.lms.service.AuthService;
import vn.edu.vju.lms.service.MailService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportCheck;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportResult;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportRow;
import vn.edu.vju.lms.wrapper.AccountWrappers.ResetPasswordResponse;
import vn.edu.vju.lms.wrapper.AccountWrappers.RowIssue;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;

@Service
public class AccountServiceImpl implements AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern CODE = Pattern.compile("^[A-Za-z0-9]{3,20}$");
    private static final String DEFAULT_UNIT = "Khoa Công nghệ tiên tiến";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final IUserAccountDao userDao;
    private final ICourseDao courseDao;
    private final IEnrollmentDao enrollmentDao;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final LmsProperties properties;

    public AccountServiceImpl(IUserAccountDao userDao, ICourseDao courseDao, IEnrollmentDao enrollmentDao,
            PasswordEncoder passwordEncoder, MailService mailService, LmsProperties properties) {
        this.userDao = userDao;
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.properties = properties;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AccountWrapper> search(String q, Role role, Boolean active, int page, int size) {
        List<AccountWrapper> rows = userDao.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> active == null || u.isActive() == active)
                .filter(u -> TextNormalizer.matches(q, u.getId(), u.getName(), u.getEmail()))
                .sorted(Comparator.comparing(UserAccount::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(UserAccount::getId))
                .map(AuthService::toWrapper)
                .toList();
        return PageResponse.of(rows, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountWrapper get(String id) {
        return AuthService.toWrapper(require(id));
    }

    @Override
    @Transactional
    public AccountWrapper changeRole(String id, Role role) {
        UserAccount user = require(id);
        if (user.getId().equals(UserPrincipal.current().id())) {
            throw new BusinessRuleException("Không thể đổi vai trò của chính bạn.");
        }
        user.setRole(role);
        log.info("Role of {} changed to {}", id, role);
        return AuthService.toWrapper(user);
    }

    @Override
    @Transactional
    public ResetPasswordResponse resetPassword(String id) {
        UserAccount user = require(id);
        String temporary = mailService.configured() ? randomPassword() : properties.getDefaultPassword();
        user.setPasswordHash(passwordEncoder.encode(temporary));
        user.setMustChange(true);
        boolean emailed = mailService.send(user.getEmail(), "VJU Learning · Mật khẩu tạm",
                "Xin chào " + user.getName() + ",\n\nMật khẩu tạm của tài khoản " + user.getId() + " là: " + temporary
                        + "\nBạn sẽ phải đặt mật khẩu mới ở lần đăng nhập tiếp theo.\n\nVJU Learning");
        log.info("Password reset for {} (emailed: {})", id, emailed);
        return new ResetPasswordResponse(user.getEmail(), emailed, emailed ? null : temporary);
    }

    @Override
    @Transactional
    public AccountWrapper setActive(String id, boolean active) {
        UserAccount user = require(id);
        if (!active && user.getId().equals(UserPrincipal.current().id())) {
            throw new BusinessRuleException("Không thể vô hiệu hóa tài khoản đang đăng nhập.");
        }
        user.setActive(active);
        log.info("Account {} active={}", id, active);
        return AuthService.toWrapper(user);
    }

    @Override
    @Transactional
    public void delete(String id, String confirmCode) {
        UserAccount user = require(id);
        if (!user.getId().equals(confirmCode)) {
            throw new BusinessRuleException("Mã xác nhận không khớp với mã tài khoản.");
        }
        if (user.getId().equals(UserPrincipal.current().id())) {
            throw new BusinessRuleException("Không thể xóa tài khoản đang đăng nhập.");
        }
        if (!courseDao.findByLecturer(id).isEmpty() || !courseDao.findByLeader(id).isEmpty()) {
            throw new BusinessRuleException("Tài khoản đang được phân công phụ trách khóa học. Hãy phân công người khác trước khi xóa.");
        }
        enrollmentDao.findByStudent(id).forEach(enrollmentDao::remove);
        userDao.remove(user);
        log.info("Account {} deleted", id);
    }

    @Override
    @Transactional(readOnly = true)
    public ImportCheck checkImport(ImportRequest request) {
        List<RowIssue> issues = validate(request.rows());
        Set<Integer> bad = new HashSet<>(issues.stream().map(RowIssue::row).toList());
        int valid = (int) numbered(request.rows()).stream().filter(r -> !bad.contains(r.row())).count();
        return new ImportCheck(request.rows().size(), valid, issues);
    }

    @Override
    @Transactional
    public ImportResult importAccounts(ImportRequest request) {
        List<ImportRow> rows = numbered(request.rows());
        Set<Integer> bad = new HashSet<>(validate(rows).stream().map(RowIssue::row).toList());
        int imported = 0;
        Instant now = Instant.now();
        for (ImportRow row : rows) {
            if (bad.contains(row.row())) {
                continue;
            }
            UserAccount user = new UserAccount();
            user.setId(row.code().trim());
            user.setName(row.name().trim());
            user.setEmail(row.email().trim());
            user.setRole(request.role());
            user.setUnit(StringUtils.hasText(row.unit()) ? row.unit().trim() : DEFAULT_UNIT);
            user.setMajor(StringUtils.hasText(row.major()) ? row.major().trim() : null);
            user.setPasswordHash(passwordEncoder.encode(properties.getDefaultPassword()));
            user.setMustChange(true);
            user.setActive(true);
            user.setCreatedAt(now);
            userDao.persist(user);
            imported++;
        }
        log.info("Imported {} {} accounts", imported, request.role());
        return new ImportResult(imported, userDao.count(), "Đã nhập " + imported + " tài khoản");
    }

    /** Row numbers default to the Excel layout: header on row 1, data from row 2. */
    private static List<ImportRow> numbered(List<ImportRow> rows) {
        List<ImportRow> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ImportRow r = rows.get(i);
            result.add(new ImportRow(r.row() == null ? i + 2 : r.row(), r.code(), r.name(), r.email(), r.unit(), r.major()));
        }
        return result;
    }

    private List<RowIssue> validate(List<ImportRow> input) {
        List<RowIssue> issues = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ImportRow row : numbered(input)) {
            String code = row.code() == null ? "" : row.code().trim();
            String label = code.isEmpty() ? (row.email() == null ? "" : row.email()) : code;
            if (code.isEmpty() || !StringUtils.hasText(row.name()) || !StringUtils.hasText(row.email())) {
                issues.add(new RowIssue(row.row(), label, "Thiếu cột bắt buộc (Mã, Họ tên, Email)"));
            } else if (!CODE.matcher(code).matches()) {
                issues.add(new RowIssue(row.row(), code, "Sai định dạng mã"));
            } else if (!seen.add(code.toLowerCase(Locale.ROOT))) {
                issues.add(new RowIssue(row.row(), code, "Mã bị trùng trong file"));
            } else if (userDao.findByLogin(code).isPresent()) {
                issues.add(new RowIssue(row.row(), code, "Mã tài khoản đã tồn tại"));
            } else if (!EMAIL.matcher(row.email().trim()).matches()) {
                issues.add(new RowIssue(row.row(), row.email().trim(), "Email sai định dạng"));
            }
        }
        return issues;
    }

    private UserAccount require(String id) {
        return userDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
    }

    private static String randomPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            builder.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return builder.toString();
    }
}
