package vn.edu.vju.lms.config;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;

/**
 * Accounts-only seeder: creates the demo user accounts on an empty database when lms.seed.enabled is true.
 * No courses, lessons, questions, enrollments, or other data are seeded — the user starts from scratch.
 * Every demo password is 12345678.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    public static final String PASSWORD = "12345678";
    public static final String STUDENT = "23110149";
    public static final String LECTURER = "GV001";
    public static final String LEADER = "TN001";
    public static final String DEAN = "TK001";
    public static final String ADMIN = "ADMIN";
    public static final String FIRST_LOGIN = "23110199";
    private static final String UNIT = "Khoa Công nghệ tiên tiến";
    private static final String[] LAST = {"Trần", "Lê", "Phạm", "Nguyễn", "Hoàng", "Vũ", "Đặng", "Bùi", "Đỗ", "Ngô", "Phan", "Lý"};
    private static final String[] FIRST = {"Đức Minh", "Thu Hà", "Quang Huy", "Bảo Ngọc", "Gia Bảo", "Khánh Linh", "Minh Tuấn",
        "Thảo Vy", "Hải Nam", "Phương Anh", "Anh Khoa", "Hoàng Yến", "Minh Khôi", "Ngọc Ánh", "Tuấn Kiệt", "Mai Chi"};

    private final LmsProperties properties;
    private final TransactionTemplate tx;
    private final PasswordEncoder encoder;
    private final IUserAccountDao users;

    private Instant now;
    private String passwordHash;

    public DataSeeder(LmsProperties properties, TransactionTemplate tx, PasswordEncoder encoder,
            IUserAccountDao users) {
        this.properties = properties;
        this.tx = tx;
        this.encoder = encoder;
        this.users = users;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        tx.executeWithoutResult(status -> {
            if (users.count() > 0) {
                return;
            }
            seed();
        });
    }

    private void seed() {
        now = Instant.now();
        passwordHash = encoder.encode(PASSWORD);

        // ------------------------------------------------------------ Tài khoản (mục 6)
        user(ADMIN, "Quản trị viên", "admin@example.edu", Role.ADMIN, "Phòng Đào tạo", null, true, false, 400);
        user(STUDENT, "Nguyễn Quang Anh", "student@example.edu", Role.STUDENT, UNIT, "Kỹ thuật phần mềm", true, false, 399);
        user(LECTURER, "TS. Nguyễn Minh Anh", "lecturer@example.edu", Role.LECTURER, UNIT, null, true, false, 398);
        user(LEADER, "Lê Thanh Hà", "courseleader@example.edu", Role.COURSE_LEADER, UNIT, null, true, false, 397);
        user(DEAN, "Trần Thu Hương", "dean@example.edu", Role.DEAN, UNIT, null, true, false, 396);
        user("GV002", "Trần Hoàng Nam", "gv002@example.edu", Role.LECTURER, UNIT, null, true, false, 390);
        user("GV003", "Lê Thu Hà", "gv003@example.edu", Role.LECTURER, UNIT, null, true, false, 389);
        user("GV004", "Phạm Văn Đức", "gv004@example.edu", Role.LECTURER, UNIT, null, true, false, 388);
        user("TN002", "Vũ Đức Minh", "tn002@example.edu", Role.COURSE_LEADER, UNIT, null, true, false, 387);
        user(FIRST_LOGIN, "Nguyễn Văn Mới", "23110199@example.edu", Role.STUDENT, UNIT, "Khoa học máy tính", true, true, 2);
        for (int i = 0; i < 44; i++) {
            String code = String.valueOf(23110150 + i);
            String name = i == 2 ? "Trần Minh Khôi" : LAST[i % LAST.length] + " " + FIRST[(i * 7 + 3) % FIRST.length];
            boolean active = !"23110158".equals(code);
            user(code, "23110158".equals(code) ? "Lê Hải Yến" : name, code + "@example.edu", Role.STUDENT, UNIT,
                    i % 2 == 0 ? "Kỹ thuật phần mềm" : "Khoa học máy tính", active, false, 380 - i);
        }

        log.info("Demo data loaded: {} accounts, 0 courses (password {})", users.count(), PASSWORD);
    }

    // ---------------------------------------------------------------- builders

    private Instant daysAgo(int days) {
        return now.minus(Duration.ofDays(days));
    }

    private void user(String id, String name, String email, Role role, String unit, String major, boolean active,
            boolean mustChange, int createdDaysAgo) {
        UserAccount u = new UserAccount();
        u.setId(id);
        u.setName(name);
        u.setEmail(email);
        u.setRole(role);
        u.setUnit(unit);
        u.setMajor(major);
        u.setActive(active);
        u.setMustChange(mustChange);
        u.setPasswordHash(passwordHash);
        u.setCreatedAt(daysAgo(createdDaysAgo));
        users.persist(u);
    }
}
