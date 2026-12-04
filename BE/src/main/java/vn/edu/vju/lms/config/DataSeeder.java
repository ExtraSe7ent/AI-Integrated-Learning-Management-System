package vn.edu.vju.lms.config;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.vju.lms.dao.IAppealDao;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.ICourseScheduleDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.IFeedbackMessageDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.ILessonProgressDao;
import vn.edu.vju.lms.dao.ILessonReviewDao;
import vn.edu.vju.lms.dao.ILiveAnswerDao;
import vn.edu.vju.lms.dao.ILiveParticipantDao;
import vn.edu.vju.lms.dao.ILiveQuestionDao;
import vn.edu.vju.lms.dao.ILiveSessionDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.dao.INotificationDao;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.dao.IVideoWatchDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Appeal;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.CourseSchedule;
import vn.edu.vju.lms.entity.Enrollment;
import vn.edu.vju.lms.entity.FeedbackMessage;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonProgress;
import vn.edu.vju.lms.entity.LessonReview;
import vn.edu.vju.lms.entity.LiveAnswer;
import vn.edu.vju.lms.entity.LiveParticipant;
import vn.edu.vju.lms.entity.LiveQuestion;
import vn.edu.vju.lms.entity.LiveSession;
import vn.edu.vju.lms.entity.MaterialFeedback;
import vn.edu.vju.lms.entity.Notification;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.entity.VideoWatch;
import vn.edu.vju.lms.service.VideoLinks;
import vn.edu.vju.lms.service.VideoProcessingService;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.service.AssessmentGrader;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.FileStorageService;

/**
 * Demo data from the storyboard (bản 27/11/2026): the five sample users, course CSE301 with 36 students and six
 * lessons, two more courses of the dean's faculty, a finished and a waiting live session, appeals and feedback in
 * every state. Runs once, on an empty database, when lms.seed.enabled is true. Every demo password is 12345678.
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
    public static final String LIVE_CODE = "518362";
    private static final String UNIT = "Khoa Công nghệ tiên tiến";
    private static final String[] LAST = {"Trần", "Lê", "Phạm", "Nguyễn", "Hoàng", "Vũ", "Đặng", "Bùi", "Đỗ", "Ngô", "Phan", "Lý"};
    private static final String[] FIRST = {"Đức Minh", "Thu Hà", "Quang Huy", "Bảo Ngọc", "Gia Bảo", "Khánh Linh", "Minh Tuấn",
        "Thảo Vy", "Hải Nam", "Phương Anh", "Anh Khoa", "Hoàng Yến", "Minh Khôi", "Ngọc Ánh", "Tuấn Kiệt", "Mai Chi"};

    private final LmsProperties properties;
    private final TransactionTemplate tx;
    private final PasswordEncoder encoder;
    private final FileStorageService storage;
    private final AssessmentGrader grader;
    private final IUserAccountDao users;
    private final ICourseDao courses;
    private final IEnrollmentDao enrollments;
    private final ICourseScheduleDao schedules;
    private final ILessonDao lessons;
    private final IReferenceItemDao references;
    private final IQuestionDao questions;
    private final ILessonProgressDao progress;
    private final IAttemptDao attempts;
    private final IAppealDao appeals;
    private final ILiveSessionDao liveSessions;
    private final ILiveQuestionDao liveQuestions;
    private final ILiveParticipantDao liveParticipants;
    private final ILiveAnswerDao liveAnswers;
    private final IMaterialFeedbackDao feedback;
    private final IFeedbackMessageDao feedbackMessages;
    private final ILessonReviewDao reviews;
    private final INotificationDao notifications;
    private final IVideoWatchDao watches;

    private final Random random = new Random(20261127);
    private Instant now;
    private String passwordHash;

    public DataSeeder(LmsProperties properties, TransactionTemplate tx, PasswordEncoder encoder,
            FileStorageService storage, AssessmentGrader grader, IUserAccountDao users, ICourseDao courses,
            IEnrollmentDao enrollments, ICourseScheduleDao schedules, ILessonDao lessons, IReferenceItemDao references,
            IQuestionDao questions, ILessonProgressDao progress, IAttemptDao attempts, IAppealDao appeals,
            ILiveSessionDao liveSessions, ILiveQuestionDao liveQuestions, ILiveParticipantDao liveParticipants,
            ILiveAnswerDao liveAnswers, IMaterialFeedbackDao feedback, IFeedbackMessageDao feedbackMessages,
            ILessonReviewDao reviews, INotificationDao notifications, IVideoWatchDao watches) {
        this.watches = watches;
        this.properties = properties;
        this.tx = tx;
        this.encoder = encoder;
        this.storage = storage;
        this.grader = grader;
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.schedules = schedules;
        this.lessons = lessons;
        this.references = references;
        this.questions = questions;
        this.progress = progress;
        this.attempts = attempts;
        this.appeals = appeals;
        this.liveSessions = liveSessions;
        this.liveQuestions = liveQuestions;
        this.liveParticipants = liveParticipants;
        this.liveAnswers = liveAnswers;
        this.feedback = feedback;
        this.feedbackMessages = feedbackMessages;
        this.reviews = reviews;
        this.notifications = notifications;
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
        List<String> students = new ArrayList<>();
        students.add(STUDENT);
        for (int i = 0; i < 44; i++) {
            String code = String.valueOf(23110150 + i);
            String name = i == 2 ? "Trần Minh Khôi" : LAST[i % LAST.length] + " " + FIRST[(i * 7 + 3) % FIRST.length];
            boolean active = !"23110158".equals(code);
            user(code, "23110158".equals(code) ? "Lê Hải Yến" : name, code + "@example.edu", Role.STUDENT, UNIT,
                    i % 2 == 0 ? "Kỹ thuật phần mềm" : "Khoa học máy tính", active, false, 380 - i);
            if (active) {
                students.add(code);
            }
        }

        // ------------------------------------------------------------ Khóa học (mục 5.3, 5.4)
        String semester = CourseCards.CURRENT_SEMESTER;
        Course cse301 = course("CSE301", "Phát triển ứng dụng nâng cao", 3, semester, LECTURER, LEADER, "ONGOING", 60);
        Course cse204 = course("CSE204", "Cơ sở dữ liệu", 3, semester, "GV002", "TN002", "ONGOING", 59);
        Course cse302 = course("CSE302", "Thiết kế giao diện người dùng", 3, semester, "GV003", LEADER, "ONGOING", 58);
        Course cse101 = course("CSE101", "Nhập môn lập trình", 3, "Học kỳ II · 2025–2026", LECTURER, LEADER, "FINISHED", 300);
        List<String> cse301Students = students.subList(0, 36);
        cse301Students.forEach(s -> enroll(cse301, s, 50));
        students.subList(0, 30).forEach(s -> enroll(cse204, s, 50));
        students.subList(0, 1).forEach(s -> enroll(cse302, s, 50));
        students.subList(10, 32).forEach(s -> enroll(cse302, s, 50));
        students.subList(0, 20).forEach(s -> enroll(cse101, s, 280));

        // ------------------------------------------------------------ Lịch dạy (mục 3.1)
        ZoneId zone = properties.zone();
        LocalDate today = LocalDate.now(zone);
        schedule(cse301, today, LocalTime.of(13, 0), 120, "P.402 · Mỹ Đình", "Lý thuyết", "Tuần 07 · Thiết kế RESTful API", zone);
        schedule(cse301, today, LocalTime.of(15, 30), 90, "P.305 · Mỹ Đình", "Thực hành", "Tuần 07 · Thực hành Postman", zone);
        schedule(cse101, today.plusDays(1), LocalTime.of(8, 0), 120, "P.201 · Mỹ Đình", "Lý thuyết", "Ôn tập cuối kỳ", zone);
        schedule(cse301, today.plusDays(7), LocalTime.of(13, 0), 120, "P.402 · Mỹ Đình", "Lý thuyết", "Tuần 08 · Mã trạng thái HTTP", zone);

        // ------------------------------------------------------------ Bài học CSE301 (mục 3.3 – 3.6)
        Lesson l1 = lesson(cse301, 1, "Bài 1: RESTful API là gì?", true, 20);
        slide(l1, "RESTful_API_Bai1.pdf");
        l1.setPreOpenAt(daysAgo(14));
        l1.setPreCloseAt(now.plus(Duration.ofDays(10)));
        l1.setPostTitle("Thiết kế API quản lý thư viện");
        l1.setPostOpenAt(daysAgo(2));
        l1.setPostCloseAt(now.plus(Duration.ofDays(7)));
        ReferenceItem guide = fileReference(l1, "Bài giảng RESTful API", "Bai_giang_RESTful_API.pdf");
        ReferenceItem link = linkReference(l1, "HTTP: tổng quan và phương thức", "https://developer.mozilla.org/vi/docs/Web/HTTP/Overview");
        // Video trong tài liệu tham khảo (mục 2.10, 3.11): một video YouTube công khai, một video tải lên đã xử lý xong
        // và một tệp tải lên không đọc được (nhãn "Lỗi xử lý", chỉ giảng viên thấy).
        ReferenceItem youtube = youtubeReference(l1, "REST API là gì? · IBM Technology", "lsMQRaeKNDk", 552,
                "Giới thiệu REST là gì, các nguyên tắc cơ bản và cách một yêu cầu HTTP đi từ trình duyệt đến máy chủ.");
        ReferenceItem demo = uploadedVideo(l1, "Demo Postman bài 1", "Demo_Postman_Bai1.webm", 48,
                "Gọi thử API thư viện bằng Postman: GET, POST, PATCH, DELETE và đọc mã trạng thái trả về.");
        failedVideo(l1, "Huong_dan_Swagger.mov");
        Question p1 = mcq(l1, "PRE", 1, "REST là viết tắt của cụm từ nào?",
                List.of("Representational State Transfer", "Remote Execution Service Tool", "Reliable Static Transfer", "Request State Table"), 0, 1,
                "REST = Representational State Transfer (Roy Fielding, 2000).");
        mcq(l1, "PRE", 2, "Trong REST, mỗi tài nguyên được xác định bằng gì?",
                List.of("Một URI", "Một bảng dữ liệu", "Một phiên đăng nhập", "Một cookie"), 0, 1, "Mỗi tài nguyên có một URI.");
        mcq(l1, "PRE", 3, "Ràng buộc \"Stateless\" có nghĩa là gì?",
                List.of("Máy chủ không lưu trạng thái phiên giữa các request", "Không được dùng cơ sở dữ liệu",
                        "Client không được lưu dữ liệu", "Mọi response đều được cache"), 0, 1, "Mỗi request mang đủ thông tin.");
        Question q1 = mcq(l1, "POST", 1, "Phương thức HTTP nào dùng để lấy danh sách sách trong API thư viện?",
                List.of("GET /books", "POST /books", "DELETE /books", "PUT /books"), 0, 3, "GET dùng để đọc dữ liệu.");
        Question q2 = fill(l1, 2, "Tạo sách mới dùng phương thức ___ và trả về mã trạng thái ___.",
                List.of(List.of("POST"), List.of("201", "201 Created")), 3, "POST tạo tài nguyên, trả về 201 Created.");
        Question q3 = essay(l1, 3, "Thiết kế các endpoint cho chức năng mượn và trả sách. Giải thích lựa chọn phương thức HTTP.",
                "POST /loans để tạo phiếu mượn sách; PATCH /loans/{id} để trả sách và cập nhật trạng thái; GET /loans để xem danh sách phiếu mượn. "
                        + "Dùng danh từ cho tài nguyên, phương thức HTTP thể hiện thao tác.", 4);

        Lesson l2 = lesson(cse301, 2, "Bài 2: Tài nguyên và HTTP methods", true, 12);
        slide(l2, "HTTP_Methods_Bai2.pdf");
        l2.setPreOpenAt(daysAgo(5));
        l2.setPreCloseAt(now.plus(Duration.ofDays(14)));
        l2.setPostTitle("Bài tập: HTTP methods");
        l2.setPostOpenAt(now.plus(Duration.ofDays(3)));
        l2.setPostCloseAt(now.plus(Duration.ofDays(10)));
        mcq(l2, "PRE", 1, "Phương thức nào dùng để cập nhật một phần tài nguyên?",
                List.of("PATCH", "GET", "HEAD", "OPTIONS"), 0, 1, "PATCH cập nhật một phần.");
        mcq(l2, "PRE", 2, "Xóa thành công thường trả về mã nào?", List.of("204 No Content", "301", "500", "100"), 0, 1, null);
        mcq(l2, "POST", 1, "PUT khác PATCH ở điểm nào?",
                List.of("PUT thay thế toàn bộ tài nguyên", "PUT chỉ đọc dữ liệu", "PATCH xóa tài nguyên", "Không khác nhau"), 0, 5, null);
        fill(l2, 2, "Đọc chi tiết sách số 12: GET /books/___", List.of(List.of("12")), 5, null);
        lesson(cse301, 3, "Bài 3: Mã trạng thái HTTP", false, 5);
        lesson(cse301, 4, "Bài 4: Thiết kế API trong thực tế", false, 5);
        lesson(cse301, 5, "Bài 5: Xác thực và phân quyền API", false, 4);
        lesson(cse301, 6, "Bài 6: Kiểm thử và tài liệu hóa API", false, 4);

        // ------------------------------------------------------------ CSE204, CSE302, CSE101
        Lesson db1 = lesson(cse204, 1, "Bài 1: Truy vấn SQL cơ bản", true, 30);
        slide(db1, "SQL_Co_ban_Bai1.pdf");
        db1.setPostTitle("Quiz tuần 6: Chuẩn hóa dữ liệu");
        db1.setPostOpenAt(daysAgo(10));
        db1.setPostCloseAt(daysAgo(3));
        mcq(db1, "POST", 1, "Câu lệnh nào dùng để truy vấn dữ liệu?", List.of("SELECT", "INSERT", "DROP", "GRANT"), 0, 10, null);
        lesson(cse204, 2, "Bài 2: Chuẩn hóa dữ liệu", false, 6);
        Lesson ui1 = lesson(cse302, 1, "Bài 1: Wireframe màn hình đăng nhập", true, 25);
        slide(ui1, "SQL_Co_ban_Bai1.pdf");
        Lesson intro = lesson(cse101, 1, "Bài 1: Biến và kiểu dữ liệu", true, 200);
        slide(intro, "SQL_Co_ban_Bai1.pdf");

        // ------------------------------------------------------------ Tiến độ và bài làm (mục 2.3 – 2.6, 3.8)
        for (int i = 0; i < cse301Students.size(); i++) {
            String s = cse301Students.get(i);
            if (s.equals(STUDENT)) {
                record(l1, s, 2, false, List.of(youtube.getId()), daysAgo(0).minus(Duration.ofHours(3)));
                watch(youtube, s, 221, false);
                continue;
            }
            boolean inactive = i >= 31;
            Instant access = inactive ? daysAgo(6 + i % 3) : now.minus(Duration.ofHours(2 + i * 3L));
            boolean viewed = i < 29;
            List<String> opened = new ArrayList<>(i % 3 == 0 ? List.of(guide.getId(), link.getId()) : List.of(guide.getId()));
            if (i < 21) {
                opened.add(youtube.getId());
                watch(youtube, s, i < 14 ? 552 : 100 + i * 10, i < 14);
            }
            if (i < 9) {
                opened.add(demo.getId());
                watch(demo, s, i < 6 ? 48 : 20, i < 6);
            }
            record(l1, s, viewed ? 4 : 1 + i % 3, viewed, opened, access);
            if (i < 24) {
                record(l2, s, i < 12 ? 6 : 3, i < 12, List.of(), access.minus(Duration.ofHours(1)));
            }
            if (i < 27) {
                Map<String, List<String>> pre = Map.of(p1.getId(), List.of(String.valueOf(i % 4 == 0 ? 1 : 0)));
                attempt(l1, s, "PRE", 1, pre, access.minus(Duration.ofHours(5)), liveQuestions(l1, "PRE"));
            }
            if (i < 27) {
                String essay = i % 2 == 0
                        ? "POST /loans để mượn sách, PATCH /loans/{id} để trả sách, GET /loans xem danh sách phiếu mượn."
                        : "Dùng GET để lấy sách và POST để mượn.";
                Map<String, List<String>> post = Map.of(
                        q1.getId(), List.of(i % 5 == 0 ? "1" : "0"),
                        q2.getId(), List.of("POST", i % 3 == 0 ? "200" : "201"),
                        q3.getId(), List.of(essay));
                Attempt official = attempt(l1, s, "POST", 1, post, access.minus(Duration.ofHours(1)), liveQuestions(l1, "POST"));
                if (i == 1) {
                    appeal(official, l1, cse301, s, q2, 2, "Em ghi \"201 Created\" là đúng theo slide, mong thầy xem lại Câu 2.");
                }
                if (i < 6) {
                    attempt(l1, s, "POST", 2, Map.of(q1.getId(), List.of("0"), q2.getId(), List.of("POST", "201"),
                            q3.getId(), List.of(essay)), access, liveQuestions(l1, "POST"));
                }
            }
        }
        for (int i = 0; i < 30; i++) {
            String s = students.get(i);
            if (i < 22) {
                record(db1, s, 3, true, List.of(), daysAgo(1 + i % 4));
                attempt(db1, s, "POST", 1, Map.of(questions.findByLesson(db1.getId()).get(0).getId(), List.of(i % 6 == 0 ? "2" : "0")),
                        daysAgo(4), liveQuestions(db1, "POST"));
            }
        }
        for (int i = 10; i < 32; i++) {
            record(ui1, students.get(i), i < 26 ? 3 : 1, i < 26, List.of(), daysAgo(i % 5));
        }

        // ------------------------------------------------------------ Hỏi trên lớp (mục 2.8, 3.7)
        LiveSession ended = live(cse301, l1, "Ôn tập chương 1: RESTful API", "804215", "ENDED", daysAgo(7));
        List<LiveQuestion> endedQuestions = List.of(
                liveQuestion(ended, 1, "MCQ", "Giao thức nào thường dùng để truyền tải dữ liệu REST?", List.of("HTTP", "FTP", "SMTP", "SSH"), List.of("0"), 20),
                liveQuestion(ended, 2, "MCQ", "Mã trạng thái nào báo tạo thành công tài nguyên mới?", List.of("200 OK", "201 Created", "204 No Content", "404 Not Found"), List.of("1"), 20),
                liveQuestion(ended, 3, "MULTI", "Những phương thức nào là idempotent?", List.of("GET", "POST", "PUT", "DELETE"), List.of("0", "2", "3"), 30),
                liveQuestion(ended, 4, "FILL", "Mã trạng thái ______ cho biết không tìm thấy tài nguyên.", List.of(), List.of("404", "404 Not Found"), 30));
        for (int i = 1; i < 35 && i < cse301Students.size(); i++) {
            String s = cse301Students.get(i);
            participant(ended, s);
            for (LiveQuestion q : endedQuestions) {
                boolean right = (i + q.getPosition()) % 4 != 0;
                List<String> answer = right ? q.getCorrect() : List.of("FILL".equals(q.getType()) ? "400" : "3");
                liveAnswer(ended, q, s, answer.subList(0, "FILL".equals(q.getType()) ? 1 : answer.size()), right, 3000L + (i * 731L % 15000));
            }
        }
        LiveSession waiting = live(cse301, l2, "Ôn tập chương 3: RESTful API", LIVE_CODE, "WAITING", now);
        liveQuestion(waiting, 1, "MCQ", "Giao thức nào thường dùng để truyền tải dữ liệu REST?", List.of("HTTP", "FTP", "SMTP", "SSH"), List.of("0"), 20);
        liveQuestion(waiting, 2, "MCQ", "Mã trạng thái nào báo tạo thành công tài nguyên mới?", List.of("200 OK", "201 Created", "204 No Content", "302 Found"), List.of("1"), 20);
        liveQuestion(waiting, 3, "MCQ", "Phương thức HTTP nào dùng để tạo mới một tài nguyên?", List.of("GET", "POST", "PUT", "DELETE"), List.of("1"), 30);
        liveQuestion(waiting, 4, "FILL", "Mã trạng thái ______ cho biết không tìm thấy tài nguyên.", List.of(), List.of("404", "404 Not Found"), 30);

        // ------------------------------------------------------------ Góp ý học liệu (mục 3.10, 4.3, 4.4)
        MaterialFeedback unseen = feedback(cse301, l1, "SLIDE", null, "Slide · Trang 1",
                "Trang 1 nên thêm ví dụ request/response cụ thể để sinh viên dễ hình dung.", "OPEN", null, daysAgo(2));
        unseen.setSeenByLecturerAt(null);
        MaterialFeedback kept = feedback(cse301, l1, "QUESTION", q2.getId(), "Câu hỏi · Câu 2 (Sau giờ học)",
                "Câu 2 nên chấp nhận thêm đáp án \"Created\" vì nhiều sinh viên ghi như vậy.", "KEPT", null, daysAgo(3));
        message(kept, LECTURER, "KEEP", "Đề yêu cầu mã trạng thái nên giữ đáp án là số 201, đã chấp nhận cả \"201 Created\".", daysAgo(1));
        kept.setLeaderUnread(true);
        MaterialFeedback fixed = feedback(cse301, l1, "REFERENCE", guide.getId(), "Tài liệu · Bài giảng RESTful API",
                "Tài liệu thiếu phần ví dụ về mã lỗi 401 khi gọi API không có token.", "FIXED", null, daysAgo(4));
        fixed.setRevisedFileName("Bai_giang_RESTful_API_v2.pdf");
        message(fixed, LECTURER, "FIXED", "Đã bổ sung ví dụ mã lỗi 401 ở trang 2.", daysAgo(1));
        fixed.setLeaderUnread(true);
        MaterialFeedback reopened = feedback(cse301, l2, "SLIDE", null, "Slide · Trang 3",
                "Ví dụ POST nên có cả header Location trong response.", "OPEN", "REOPENED", daysAgo(6));
        message(reopened, LECTURER, "FIXED", "Đã thêm header Location.", daysAgo(5));
        message(reopened, LEADER, "REPLY", "Trang 3 vẫn chưa thấy header Location, nhờ thầy kiểm tra lại.", daysAgo(1));
        MaterialFeedback closed = feedback(cse301, l1, "QUESTION", p1.getId(), "Câu hỏi · Câu 1 (Trước giờ học)",
                "Nên ghi rõ năm REST được đề xuất trong phần giải thích.", "CLOSED", null, daysAgo(9));
        message(closed, LECTURER, "FIXED", "Đã bổ sung trong phần giải thích.", daysAgo(8));
        message(closed, LEADER, "CONFIRM", "Trưởng nhóm đã xác nhận ổn và đóng góp ý.", daysAgo(8));
        review(l1, LEADER, daysAgo(25));
        review(l2, LEADER, daysAgo(1));

        // ------------------------------------------------------------ Thông báo (mục 1.4)
        notify(STUDENT, "Bài tập Thiết kế API quản lý thư viện đang chờ bạn hoàn thành.", "/sinh-vien/khoa-hoc/" + cse301.getId(), 1);
        notify(STUDENT, "Khóa học CSE301 có lịch học lúc 13:00 hôm nay.", "/sinh-vien/khoa-hoc/" + cse301.getId(), 3);
        notify(LECTURER, "Có bài nộp mới trong khóa học CSE301.", "/giang-vien/theo-doi?khoa=" + cse301.getId(), 2);
        notify(LECTURER, "Khóa học CSE301 có lịch học lúc 13:00 hôm nay.", "/giang-vien/tong-quan", 4);
        notify(LEADER, "Giảng viên đã sửa tài liệu tham khảo.", "/truong-nhom-hp/chuan-hoa/" + cse301.getId(), 2);
        notify(LEADER, "Giảng viên đã giữ nguyên Câu hỏi · Câu 2 (Sau giờ học) và gửi lý do.", "/truong-nhom-hp/chuan-hoa/" + cse301.getId(), 3);
        notify(DEAN, "CSE301 có tỉ lệ hoàn thành tự học thấp hơn mức chung của khoa.", "/truong-khoa/hoc-phan/" + cse301.getId(), 5);
        log.info("Demo data loaded: {} accounts, {} courses (password {})", users.count(), courses.count(), PASSWORD);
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

    private Course course(String code, String name, int credits, String semester, String lecturer, String leader,
            String status, int createdDaysAgo) {
        Course c = new Course();
        c.setId(UUID.randomUUID().toString());
        c.setCode(code);
        c.setName(name);
        c.setCredits(credits);
        c.setSemester(semester);
        c.setLecturerId(lecturer);
        c.setLeaderId(leader);
        c.setStatus(status);
        c.setCreatedAt(daysAgo(createdDaysAgo));
        return courses.persist(c);
    }

    private void enroll(Course course, String student, int daysAgo) {
        Enrollment e = new Enrollment();
        e.setId(UUID.randomUUID().toString());
        e.setCourseId(course.getId());
        e.setStudentId(student);
        e.setAddedAt(daysAgo(daysAgo));
        enrollments.persist(e);
    }

    private void schedule(Course course, LocalDate day, LocalTime start, int minutes, String room, String kind, String topic, ZoneId zone) {
        CourseSchedule s = new CourseSchedule();
        s.setId(UUID.randomUUID().toString());
        s.setCourseId(course.getId());
        s.setStartAt(day.atTime(start).atZone(zone).toInstant());
        s.setEndAt(s.getStartAt().plus(Duration.ofMinutes(minutes)));
        s.setRoom(room);
        s.setKind(kind);
        s.setTopic(topic);
        schedules.persist(s);
    }

    private Lesson lesson(Course course, int position, String title, boolean published, int daysAgo) {
        Lesson l = new Lesson();
        l.setId(UUID.randomUUID().toString());
        l.setCourseId(course.getId());
        l.setTitle(title);
        l.setPosition(position);
        l.setStatus(published ? "PUBLISHED" : "DRAFT");
        l.setCreatedAt(daysAgo(daysAgo + 2));
        l.setUpdatedAt(daysAgo(Math.max(daysAgo - 1, 0)));
        l.setPublishedAt(published ? daysAgo(daysAgo) : null);
        l.setPostDurationMinutes(30);
        return lessons.persist(l);
    }

    private void slide(Lesson lesson, String resource) {
        FileStorageService.Stored stored = store(resource, "lessons/" + lesson.getId() + "/slides");
        lesson.setSlideFileName(resource);
        lesson.setSlidePath(stored.path());
        lesson.setSlideSize(stored.size());
        lesson.setSlidePages(storage.countPages(stored.path()));
    }

    private FileStorageService.Stored store(String resource, String folder) {
        try (InputStream in = new ClassPathResource("seed/" + resource).getInputStream()) {
            long size = new ClassPathResource("seed/" + resource).contentLength();
            return storage.save(in, folder, resource, size, "application/pdf");
        } catch (Exception e) {
            throw new IllegalStateException("Không nạp được tệp mẫu " + resource, e);
        }
    }

    private ReferenceItem fileReference(Lesson lesson, String title, String resource) {
        FileStorageService.Stored stored = store(resource, "lessons/" + lesson.getId() + "/references");
        ReferenceItem r = reference(lesson, "FILE", title);
        r.setFileName(resource);
        r.setFilePath(stored.path());
        r.setFileSize(stored.size());
        r.setMime("application/pdf");
        return references.persist(r);
    }

    private ReferenceItem linkReference(Lesson lesson, String title, String url) {
        ReferenceItem r = reference(lesson, "LINK", title);
        r.setUrl(url);
        return references.persist(r);
    }

    private ReferenceItem youtubeReference(Lesson lesson, String title, String videoId, int seconds, String description) {
        ReferenceItem r = video(lesson, title, VideoProcessingService.READY, description);
        r.setVideoSource(VideoLinks.YOUTUBE);
        r.setVideoId(videoId);
        r.setUrl("https://www.youtube.com/watch?v=" + videoId);
        r.setThumbnailUrl(VideoLinks.youtubeThumbnail(videoId));
        r.setDurationSeconds(seconds);
        return references.persist(r);
    }

    private ReferenceItem uploadedVideo(Lesson lesson, String title, String resource, int seconds, String description) {
        ReferenceItem r = video(lesson, title, VideoProcessingService.READY, description);
        try (InputStream in = new ClassPathResource("seed/" + resource).getInputStream()) {
            FileStorageService.Stored stored = storage.save(in, "lessons/" + lesson.getId() + "/videos", resource,
                    new ClassPathResource("seed/" + resource).contentLength(), "video/webm");
            r.setFilePath(stored.path());
            r.setFileSize(stored.size());
        } catch (Exception e) {
            throw new IllegalStateException("Không nạp được video mẫu " + resource, e);
        }
        r.setVideoSource(VideoLinks.UPLOAD);
        r.setFileName(resource);
        r.setMime("video/webm");
        r.setDurationSeconds(seconds);
        return references.persist(r);
    }

    /** A .mov whose content is not a video: processing failed with "Không đọc được định dạng video". */
    private void failedVideo(Lesson lesson, String fileName) {
        ReferenceItem r = video(lesson, fileName.substring(0, fileName.lastIndexOf('.')), VideoProcessingService.FAILED, null);
        byte[] junk = "Không phải video".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try {
            FileStorageService.Stored stored = storage.save(new java.io.ByteArrayInputStream(junk),
                    "lessons/" + lesson.getId() + "/videos", fileName, junk.length, "video/quicktime");
            r.setFilePath(stored.path());
            r.setFileSize(stored.size());
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        r.setVideoSource(VideoLinks.UPLOAD);
        r.setFileName(fileName);
        r.setMime("video/quicktime");
        r.setStatusMessage(VideoProcessingService.UNREADABLE);
        references.persist(r);
    }

    private ReferenceItem video(Lesson lesson, String title, String status, String description) {
        ReferenceItem r = reference(lesson, "VIDEO", title);
        r.setVideoStatus(status);
        r.setDescription(description);
        r.setCreatedBy(LECTURER);
        r.setCreatedAt(daysAgo(1));
        return r;
    }

    private void watch(ReferenceItem video, String student, int seconds, boolean completed) {
        VideoWatch w = new VideoWatch();
        w.setId(UUID.randomUUID().toString());
        w.setReferenceId(video.getId());
        w.setLessonId(video.getLessonId());
        w.setStudentId(student);
        w.setPositionSeconds(completed ? 0 : seconds);
        w.setFurthestSeconds(seconds);
        w.setCompleted(completed);
        w.setUpdatedAt(now);
        watches.persist(w);
    }

    private ReferenceItem reference(Lesson lesson, String kind, String title) {
        ReferenceItem r = new ReferenceItem();
        r.setId(UUID.randomUUID().toString());
        r.setLessonId(lesson.getId());
        r.setKind(kind);
        r.setTitle(title);
        r.setCreatedAt(daysAgo(18));
        return r;
    }

    private Question base(Lesson lesson, String phase, int position, String type, String content, double points, String explanation) {
        Question q = new Question();
        q.setId(UUID.randomUUID().toString());
        q.setLessonId(lesson.getId());
        q.setPhase(phase);
        q.setPosition(position);
        q.setType(type);
        q.setContent(content);
        q.setPoints(points);
        q.setExplanation(explanation);
        q.setCreatedAt(daysAgo(18));
        return q;
    }

    private Question mcq(Lesson lesson, String phase, int position, String content, List<String> options, int correct,
            double points, String explanation) {
        Question q = base(lesson, phase, position, "MCQ", content, points, explanation);
        q.setOptions(new ArrayList<>(options));
        q.setCorrectIndex(correct);
        return questions.persist(q);
    }

    private Question fill(Lesson lesson, int position, String content, List<List<String>> blanks, double points, String explanation) {
        Question q = base(lesson, "POST", position, "FILL", content, points, explanation);
        q.setBlanks(new ArrayList<>(blanks.stream().map(ArrayList::new).toList()));
        return questions.persist(q);
    }

    private Question essay(Lesson lesson, int position, String content, String sample, double points) {
        Question q = base(lesson, "POST", position, "ESSAY", content, points, null);
        q.setSampleAnswer(sample);
        return questions.persist(q);
    }

    private List<Question> liveQuestions(Lesson lesson, String phase) {
        return questions.findByLesson(lesson.getId()).stream().filter(q -> phase.equals(q.getPhase())).toList();
    }

    private void record(Lesson lesson, String student, int page, boolean done, List<String> refs, Instant access) {
        LessonProgress p = new LessonProgress();
        p.setId(UUID.randomUUID().toString());
        p.setLessonId(lesson.getId());
        p.setCourseId(lesson.getCourseId());
        p.setStudentId(student);
        p.setSlidePage(page);
        p.setSlideDone(done);
        p.setOpenedRefs(new ArrayList<>(refs));
        p.setLastAccessAt(access);
        progress.persist(p);
    }

    private Attempt attempt(Lesson lesson, String student, String phase, int number, Map<String, List<String>> answers,
            Instant submitted, List<Question> lessonQuestions) {
        Attempt a = new Attempt();
        a.setId(UUID.randomUUID().toString());
        a.setLessonId(lesson.getId());
        a.setCourseId(lesson.getCourseId());
        a.setStudentId(student);
        a.setPhase(phase);
        a.setNumber(number);
        a.setStartedAt(submitted.minus(Duration.ofMinutes(18 + random.nextInt(10))));
        a.setDeadlineAt("POST".equals(phase) ? a.getStartedAt().plus(Duration.ofMinutes(30)) : null);
        a.setSubmittedAt(submitted);
        a.setAnswers(new java.util.LinkedHashMap<>(answers));
        grader.gradeAttempt(a, lessonQuestions);
        return attempts.persist(a);
    }


    private void appeal(Attempt attempt, Lesson lesson, Course course, String student, Question question, int number, String reason) {
        Appeal a = new Appeal();
        a.setId(UUID.randomUUID().toString());
        a.setAttemptId(attempt.getId());
        a.setLessonId(lesson.getId());
        a.setCourseId(course.getId());
        a.setStudentId(student);
        a.setLecturerId(course.getLecturerId());
        a.setQuestionId(question.getId());
        a.setQuestionNumber(number);
        a.setReason(reason);
        a.setStatus("PENDING");
        var item = attempt.getResults().get(question.getId());
        a.setOldPoints(item.getPoints());
        a.setMaxPoints(item.getMax());
        a.setOldTotal(attempt.getScore());
        a.setCreatedAt(daysAgo(1));
        appeals.persist(a);
    }

    private LiveSession live(Course course, Lesson lesson, String title, String code, String status, Instant when) {
        LiveSession s = new LiveSession();
        s.setId(UUID.randomUUID().toString());
        s.setCode(code);
        s.setCourseId(course.getId());
        s.setLessonId(lesson.getId());
        s.setTitle(title);
        s.setStatus(status);
        s.setCreatedBy(course.getLecturerId());
        s.setCreatedAt(when.minus(Duration.ofHours(1)));
        s.setScheduledAt(when);
        if ("ENDED".equals(status)) {
            s.setStartedAt(when);
            s.setEndedAt(when.plus(Duration.ofMinutes(12)));
        }
        return liveSessions.persist(s);
    }

    private LiveQuestion liveQuestion(LiveSession session, int position, String type, String content, List<String> options,
            List<String> correct, int seconds) {
        LiveQuestion q = new LiveQuestion();
        q.setId(UUID.randomUUID().toString());
        q.setSessionId(session.getId());
        q.setPosition(position);
        q.setType(type);
        q.setContent(content);
        q.setOptions(new ArrayList<>(options));
        q.setCorrect(new ArrayList<>(correct));
        q.setExplanation("FILL".equals(type) ? "404 Not Found: máy chủ không tìm thấy tài nguyên theo URI." : "Xem lại slide Bài 1 và Bài 2.");
        q.setSeconds(seconds);
        return liveQuestions.persist(q);
    }

    private void participant(LiveSession session, String student) {
        LiveParticipant p = new LiveParticipant();
        p.setId(UUID.randomUUID().toString());
        p.setSessionId(session.getId());
        p.setStudentId(student);
        p.setJoinedAt(session.getStartedAt().minus(Duration.ofMinutes(2)));
        liveParticipants.persist(p);
    }

    private void liveAnswer(LiveSession session, LiveQuestion q, String student, List<String> answer, boolean correct, long ms) {
        LiveAnswer a = new LiveAnswer();
        a.setId(UUID.randomUUID().toString());
        a.setSessionId(session.getId());
        a.setQuestionId(q.getId());
        a.setStudentId(student);
        a.setAnswer(new ArrayList<>(answer));
        a.setCorrect(correct);
        a.setResponseMs(Math.min(ms, q.getSeconds() * 1000L - 500));
        a.setPoints(correct ? (int) Math.round(500 + 500 * (1 - a.getResponseMs() / (q.getSeconds() * 1000.0))) : 0);
        a.setAnsweredAt(session.getStartedAt().plus(Duration.ofSeconds(q.getPosition() * 30L)));
        liveAnswers.persist(a);
    }

    private MaterialFeedback feedback(Course course, Lesson lesson, String type, String targetId, String label, String content,
            String status, String flag, Instant created) {
        MaterialFeedback f = new MaterialFeedback();
        f.setId(UUID.randomUUID().toString());
        f.setCourseId(course.getId());
        f.setLessonId(lesson.getId());
        f.setTargetType(type);
        f.setTargetId(targetId);
        f.setTargetLabel(label);
        f.setLeaderId(course.getLeaderId());
        f.setLecturerId(course.getLecturerId());
        f.setContent(content);
        f.setStatus(status);
        f.setFlag(flag);
        f.setCreatedAt(created);
        f.setUpdatedAt(created);
        if (!"OPEN".equals(status) || flag != null) {
            f.setSeenByLecturerAt(created.plus(Duration.ofHours(3)));
        }
        feedback.persist(f);
        message(f, course.getLeaderId(), "COMMENT", content, created);
        return f;
    }

    private void message(MaterialFeedback f, String author, String kind, String content, Instant at) {
        FeedbackMessage m = new FeedbackMessage();
        m.setId(UUID.randomUUID().toString());
        m.setFeedbackId(f.getId());
        m.setAuthorId(author);
        m.setKind(kind);
        m.setContent(content);
        m.setCreatedAt(at);
        feedbackMessages.persist(m);
        f.setUpdatedAt(at);
    }

    private void review(Lesson lesson, String leader, Instant at) {
        LessonReview r = new LessonReview();
        r.setId(UUID.randomUUID().toString());
        r.setLessonId(lesson.getId());
        r.setLeaderId(leader);
        r.setReviewedAt(at);
        reviews.persist(r);
    }

    private void notify(String user, String message, String link, int hoursAgo) {
        Notification n = new Notification();
        n.setId(UUID.randomUUID().toString());
        n.setUserId(user);
        n.setCategory("Cập nhật từ khóa học");
        n.setMessage(message);
        n.setLink(link);
        n.setCreatedAt(now.minus(Duration.ofHours(hoursAgo)));
        notifications.persist(n);
    }
}
