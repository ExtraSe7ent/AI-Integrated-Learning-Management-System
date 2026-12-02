package vn.edu.vju.lms.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Enrollment;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.CourseService;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.AccountWrappers.RowIssue;
import vn.edu.vju.lms.wrapper.CourseWrappers.CodesRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseDetail;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseResponse;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollCheck;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollRow;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrolledStudent;
import vn.edu.vju.lms.wrapper.CourseWrappers.PersonOption;

@Service
public class CourseServiceImpl implements CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseServiceImpl.class);
    /** Mã sinh viên gồm 8 chữ số, ví dụ 23110149 ("2311O204" có chữ O là sai định dạng). */
    private static final Pattern STUDENT_CODE = Pattern.compile("^\\d{8}$");

    private final ICourseDao courseDao;
    private final IEnrollmentDao enrollmentDao;
    private final IUserAccountDao userDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final NotificationService notifications;

    public CourseServiceImpl(ICourseDao courseDao, IEnrollmentDao enrollmentDao, IUserAccountDao userDao,
            AccessPolicy access, CourseCards cards, NotificationService notifications) {
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.userDao = userDao;
        this.access = access;
        this.cards = cards;
        this.notifications = notifications;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseCard> deanCourses(String semester, String q) {
        return courseDao.findAll().stream()
                .filter(c -> !StringUtils.hasText(semester) || semester.equals(c.getSemester()))
                .filter(c -> TextNormalizer.matches(q, c.getCode(), c.getName()))
                .sorted(Comparator.comparing(Course::getCreatedAt, Comparator.nullsFirst(Comparator.reverseOrder())))
                .map(cards::forDean)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> semesters() {
        List<String> semesters = new ArrayList<>(courseDao.findAll().stream().map(Course::getSemester).distinct().toList());
        if (!semesters.contains(CourseCards.CURRENT_SEMESTER)) {
            semesters.add(0, CourseCards.CURRENT_SEMESTER);
        }
        semesters.sort(Comparator.reverseOrder());
        return semesters;
    }

    @Override
    @Transactional
    public CreateCourseResponse create(CreateCourseRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        boolean duplicate = courseDao.findBySemester(request.semester()).stream()
                .anyMatch(c -> c.getCode().equalsIgnoreCase(code));
        if (duplicate) {
            throw new BusinessRuleException("Mã học phần " + code + " đã có trong " + request.semester() + ".");
        }
        UserAccount lecturer = person(request.lecturerId(), Role.LECTURER, "Giảng viên");
        UserAccount leader = person(request.leaderId(), Role.COURSE_LEADER, "Trưởng nhóm học phần");
        Course course = new Course();
        course.setId(UUID.randomUUID().toString());
        course.setCode(code);
        course.setName(request.name().trim());
        course.setCredits(request.credits());
        course.setSemester(request.semester());
        course.setLecturerId(lecturer.getId());
        course.setLeaderId(leader.getId());
        course.setStatus("ONGOING");
        course.setCreatedAt(Instant.now());
        courseDao.persist(course);
        String label = code + " · " + course.getName();
        notifications.notify(lecturer.getId(), NotificationService.COURSE,
                "Bạn được phân công giảng dạy khóa học " + label + ".", "/giang-vien/khoa-hoc/" + course.getId());
        notifications.notify(leader.getId(), NotificationService.COURSE,
                "Bạn được phân công phụ trách chuẩn hoá khóa học " + label + ".", "/truong-nhom-hp/chuan-hoa/" + course.getId());
        log.info("Course {} created by {}", label, vn.edu.vju.lms.security.UserPrincipal.current().id());
        return new CreateCourseResponse(cards.forDean(course),
                "Đã tạo khóa học " + code + " · đã thông báo giảng viên và trưởng nhóm HP");
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDetail detail(String courseId) {
        Course course = access.course(courseId);
        List<Enrollment> enrollments = enrollmentDao.findByCourse(courseId);
        var users = userDao.findByIds(enrollments.stream().map(Enrollment::getStudentId).toList()).stream()
                .collect(java.util.stream.Collectors.toMap(UserAccount::getId, u -> u));
        List<EnrolledStudent> students = enrollments.stream()
                .filter(e -> users.containsKey(e.getStudentId()))
                .sorted(Comparator.comparing(Enrollment::getStudentId))
                .map(e -> new EnrolledStudent(e.getStudentId(), users.get(e.getStudentId()).getName(),
                        users.get(e.getStudentId()).getEmail(), e.getAddedAt()))
                .toList();
        return new CourseDetail(cards.forDean(course), students);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonOption> lecturers(String q) {
        return userDao.findByRole(Role.LECTURER).stream()
                .filter(UserAccount::isActive)
                .filter(u -> TextNormalizer.matches(q, u.getId(), u.getName(), u.getEmail()))
                .map(u -> new PersonOption(u.getId(), u.getName(), u.getEmail(), u.getUnit(), null,
                        (int) courseDao.findByLecturer(u.getId()).stream()
                                .filter(c -> CourseCards.CURRENT_SEMESTER.equals(c.getSemester())).count(), false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonOption> leaders() {
        return userDao.findByRole(Role.COURSE_LEADER).stream()
                .filter(UserAccount::isActive)
                .map(u -> new PersonOption(u.getId(), u.getName(), u.getEmail(), u.getUnit(), null,
                        courseDao.findByLeader(u.getId()).size(), false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonOption> students(String courseId, String q) {
        Set<String> enrolled = new HashSet<>(cards.studentIds(courseId));
        return userDao.findByRole(Role.STUDENT).stream()
                .filter(UserAccount::isActive)
                .filter(u -> TextNormalizer.matches(q, u.getId(), u.getName(), u.getEmail()))
                .sorted(Comparator.comparing(UserAccount::getId))
                .map(u -> new PersonOption(u.getId(), u.getName(), u.getEmail(), u.getUnit(), cohort(u.getId()), 0,
                        enrolled.contains(u.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollCheck checkStudents(String courseId, EnrollRequest request) {
        access.course(courseId);
        List<RowIssue> issues = new ArrayList<>();
        List<String> valid = validate(courseId, request.rows(), issues);
        return new EnrollCheck(request.rows().size(), valid.size(), issues, valid);
    }

    @Override
    @Transactional
    public CountResult addStudents(String courseId, EnrollRequest request) {
        Course course = access.course(courseId);
        List<String> valid = validate(courseId, request.rows(), new ArrayList<>());
        if (valid.isEmpty()) {
            throw new BusinessRuleException("Không có sinh viên hợp lệ để thêm.");
        }
        Instant now = Instant.now();
        for (String code : valid) {
            Enrollment enrollment = new Enrollment();
            enrollment.setId(UUID.randomUUID().toString());
            enrollment.setCourseId(courseId);
            enrollment.setStudentId(code);
            enrollment.setAddedAt(now);
            enrollmentDao.persist(enrollment);
        }
        notifications.notifyAll(valid, NotificationService.COURSE,
                "Bạn đã được thêm vào khóa học " + course.getCode() + " · " + course.getName() + ".",
                "/sinh-vien/khoa-hoc/" + courseId);
        log.info("Added {} students to {}", valid.size(), course.getCode());
        return new CountResult(valid.size(),
                "Đã thêm " + valid.size() + " sinh viên vào khóa học " + course.getCode());
    }

    @Override
    @Transactional
    public CountResult removeStudents(String courseId, CodesRequest request) {
        Course course = access.course(courseId);
        Set<String> codes = new HashSet<>(request.codes());
        int removed = 0;
        for (Enrollment enrollment : enrollmentDao.findByCourse(courseId)) {
            if (codes.contains(enrollment.getStudentId())) {
                enrollmentDao.remove(enrollment);
                removed++;
            }
        }
        log.info("Removed {} students from {}", removed, course.getCode());
        return new CountResult(removed, "Đã gỡ " + removed + " sinh viên khỏi khóa học " + course.getCode());
    }

    /** Valid codes in input order; every other row gets the reason shown under "Cần kiểm tra lại". */
    private List<String> validate(String courseId, List<EnrollRow> rows, List<RowIssue> issues) {
        Set<String> enrolled = new HashSet<>(cards.studentIds(courseId));
        Set<String> seen = new HashSet<>();
        List<String> valid = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            EnrollRow row = rows.get(i);
            int line = row.row() == null ? i + 1 : row.row();
            String code = row.code() == null ? "" : row.code().trim();
            if (!STUDENT_CODE.matcher(code).matches()) {
                issues.add(new RowIssue(line, code, "Sai định dạng mã"));
                continue;
            }
            var user = userDao.findById(code);
            if (user.isEmpty()) {
                issues.add(new RowIssue(line, code, "Không tìm thấy trong hệ thống"));
            } else if (user.get().getRole() != Role.STUDENT) {
                issues.add(new RowIssue(line, code, "Không phải tài khoản sinh viên"));
            } else if (!user.get().isActive()) {
                issues.add(new RowIssue(line, code, "Tài khoản đang bị vô hiệu hóa"));
            } else if (enrolled.contains(code)) {
                issues.add(new RowIssue(line, code, "Đã có trong khóa học"));
            } else if (!seen.add(code)) {
                issues.add(new RowIssue(line, code, "Trùng lặp trong danh sách"));
            } else {
                valid.add(code);
            }
        }
        return valid;
    }

    private UserAccount person(String id, Role role, String label) {
        UserAccount user = userDao.findById(id)
                .orElseThrow(() -> new BusinessRuleException(label + " không tồn tại."));
        if (user.getRole() != role || !user.isActive()) {
            throw new BusinessRuleException("Tài khoản " + id + " không phải " + label.toLowerCase(Locale.ROOT) + " đang hoạt động.");
        }
        return user;
    }

    /** "Khóa 23" from a code like 23110149. */
    private static String cohort(String code) {
        return code != null && code.length() >= 2 && Character.isDigit(code.charAt(0)) ? "K" + code.substring(0, 2) : null;
    }
}
