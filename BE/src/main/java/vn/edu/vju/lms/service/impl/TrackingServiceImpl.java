package vn.edu.vju.lms.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAppealDao;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.ICourseScheduleDao;
import vn.edu.vju.lms.dao.ILiveAnswerDao;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.wrapper.TrackingWrappers.SessionRow;
import vn.edu.vju.lms.wrapper.TrackingWrappers.AssignmentRow;
import vn.edu.vju.lms.wrapper.TrackingWrappers.PrepRow;
import vn.edu.vju.lms.dao.ILiveParticipantDao;
import vn.edu.vju.lms.dao.ILiveQuestionDao;
import vn.edu.vju.lms.dao.ILiveSessionDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.CourseSchedule;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LiveAnswer;
import vn.edu.vju.lms.entity.LiveParticipant;
import vn.edu.vju.lms.entity.LiveSession;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AuthService;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.service.StudyService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.service.TrackingService;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.TrackingWrappers.AttentionRow;
import vn.edu.vju.lms.wrapper.TrackingWrappers.FeedbackCount;
import vn.edu.vju.lms.wrapper.TrackingWrappers.GradeColumn;
import vn.edu.vju.lms.wrapper.TrackingWrappers.GradeRow;
import vn.edu.vju.lms.wrapper.TrackingWrappers.GradebookView;
import vn.edu.vju.lms.wrapper.TrackingWrappers.LecturerOverview;
import vn.edu.vju.lms.wrapper.TrackingWrappers.Metric;
import vn.edu.vju.lms.wrapper.TrackingWrappers.ScheduleRow;
import vn.edu.vju.lms.wrapper.TrackingWrappers.StudentDetail;
import vn.edu.vju.lms.wrapper.TrackingWrappers.TrackingView;

@Service
public class TrackingServiceImpl implements TrackingService {

    /** A student who has not opened the course for this many days is listed under "Cần chú ý". */
    static final int INACTIVE_DAYS = 5;

    private final ICourseDao courseDao;
    private final ICourseScheduleDao scheduleDao;
    private final IAppealDao appealDao;
    private final IMaterialFeedbackDao feedbackDao;
    private final ILiveSessionDao liveSessionDao;
    private final ILiveParticipantDao participantDao;
    private final ILiveAnswerDao liveAnswerDao;
    private final ILiveQuestionDao liveQuestionDao;
    private final IUserAccountDao userDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final LearningMetrics metrics;
    private final NotificationService notifications;
    private final StudyService studyService;

    public TrackingServiceImpl(ICourseDao courseDao, ICourseScheduleDao scheduleDao, IAppealDao appealDao,
            IMaterialFeedbackDao feedbackDao, ILiveSessionDao liveSessionDao, ILiveParticipantDao participantDao,
            ILiveAnswerDao liveAnswerDao, ILiveQuestionDao liveQuestionDao, IUserAccountDao userDao, AccessPolicy access,
            CourseCards cards, LearningMetrics metrics, NotificationService notifications, StudyService studyService) {
        this.courseDao = courseDao;
        this.scheduleDao = scheduleDao;
        this.appealDao = appealDao;
        this.feedbackDao = feedbackDao;
        this.liveSessionDao = liveSessionDao;
        this.participantDao = participantDao;
        this.liveAnswerDao = liveAnswerDao;
        this.liveQuestionDao = liveQuestionDao;
        this.userDao = userDao;
        this.access = access;
        this.cards = cards;
        this.metrics = metrics;
        this.notifications = notifications;
        this.studyService = studyService;
    }

    private List<Course> myCourses() {
        return courseDao.findByLecturer(UserPrincipal.current().id());
    }

    @Override
    @Transactional(readOnly = true)
    public LecturerOverview overview() {
        String me = UserPrincipal.current().id();
        List<Course> courses = myCourses();
        Map<String, Course> byId = courses.stream().collect(Collectors.toMap(Course::getId, c -> c));
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(metrics.zone());
        List<CourseSchedule> schedules = scheduleDao.findByCourses(byId.keySet()).stream()
                .sorted(Comparator.comparing(CourseSchedule::getStartAt)).toList();
        ScheduleRow upcoming = schedules.stream().filter(s -> s.getEndAt() == null || s.getEndAt().isAfter(now))
                .findFirst().map(s -> schedule(s, byId.get(s.getCourseId()))).orElse(null);
        List<ScheduleRow> todayRows = schedules.stream()
                .filter(s -> s.getStartAt().atZone(metrics.zone()).toLocalDate().equals(today))
                .map(s -> schedule(s, byId.get(s.getCourseId()))).toList();
        int appeals = (int) appealDao.findByLecturer(me).stream().filter(a -> "PENDING".equals(a.getStatus())).count();
        List<FeedbackCount> feedback = new ArrayList<>();
        for (Course course : courses) {
            int open = (int) feedbackDao.findByCourse(course.getId()).stream().filter(f -> "OPEN".equals(f.getStatus())).count();
            if (open > 0) {
                feedback.add(new FeedbackCount(course.getId(), course.getCode(), open));
            }
        }
        return new LecturerOverview(upcoming, todayRows, appeals, feedback.stream().mapToInt(FeedbackCount::count).sum(), feedback);
    }

    private ScheduleRow schedule(CourseSchedule s, Course course) {
        return new ScheduleRow(course.getId(), course.getCode(), course.getName(), s.getStartAt(), s.getEndAt(), s.getRoom(),
                s.getKind(), s.getTopic(), cards.studentIds(course.getId()).size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseCard> courses(String q, String status, String semester) {
        return myCourses().stream()
                .filter(c -> TextNormalizer.matches(q, c.getCode(), c.getName()))
                .filter(c -> !StringUtils.hasText(semester) || semester.equals(c.getSemester()))
                .filter(c -> !StringUtils.hasText(status) || "ALL".equals(status) || status.equals(c.getStatus()))
                .sorted(Comparator.comparing(Course::getCode))
                .map(cards::forLecturer).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TrackingView tracking(String courseId) {
        Course course = access.requireLecturer(courseId);
        List<String> students = cards.studentIds(courseId);
        int total = students.size();
        LearningMetrics.Snapshot data = metrics.snapshot(courseId);
        Instant now = Instant.now();

        Lesson prepLesson = data.lessons().stream().filter(metrics::hasSlide).reduce((a, b) -> b).orElse(null);
        Metric preparation = prepLesson == null ? new Metric(0, 0, total, "Chưa có bài học được công bố")
                : metric((int) students.stream().filter(s -> data.progress(prepLesson.getId(), s)
                        .map(p -> p.isSlideDone()).orElse(false)).count(), total,
                        "đã xem tài liệu Bài " + prepLesson.getPosition());

        LiveSession lastLive = liveSessionDao.findByCourse(courseId).stream()
                .filter(s -> "ENDED".equals(s.getStatus())).findFirst().orElse(null);
        Metric live = lastLive == null ? new Metric(0, 0, total, "Chưa có phiên nào kết thúc")
                : metric(participantDao.findBySession(lastLive.getId()).size(), total, "tham gia phiên "
                        + DateTimeFormatter.ofPattern("dd/MM").withZone(metrics.zone()).format(lastLive.getStartedAt()));

        Lesson postLesson = data.lessons().stream()
                .filter(l -> !data.questions(l.getId(), LearningMetrics.POST).isEmpty() && metrics.postOpen(l, now))
                .reduce((a, b) -> b).orElse(null);
        Metric post = postLesson == null ? new Metric(0, 0, total, "Chưa có bài tập sau giờ học được mở")
                : metric((int) students.stream().filter(s -> data.official(postLesson.getId(), s)
                        .map(a -> a.getSubmittedAt() != null).orElse(false)).count(), total,
                        "đã nộp bài tập Bài " + postLesson.getPosition());

        Map<String, String> names = cards.names(students);
        List<AttentionRow> attention = new ArrayList<>();
        for (String id : students) {
            Instant last = data.lastAccess(id);
            long late = data.lessons().stream().filter(l -> !data.questions(l.getId(), LearningMetrics.POST).isEmpty()
                    && metrics.postClosed(l, now)
                    && data.official(l.getId(), id).map(a -> a.getSubmittedAt() == null).orElse(true)).count();
            List<String> reasons = new ArrayList<>();
            if (last == null) {
                reasons.add("Chưa truy cập khóa học");
            } else {
                long days = Duration.between(last, now).toDays();
                if (days >= INACTIVE_DAYS) {
                    reasons.add("Chưa truy cập " + days + " ngày");
                }
            }
            if (late > 0) {
                reasons.add("Trễ " + late + " bài tập");
            }
            if (!reasons.isEmpty()) {
                attention.add(new AttentionRow(id, names.getOrDefault(id, id), String.join(" · ", reasons), data.courseProgress(id)));
            }
        }
        attention.sort(Comparator.comparingInt(AttentionRow::progress));

        List<PrepRow> prep = new ArrayList<>();
        List<AssignmentRow> assignments = new ArrayList<>();
        for (Lesson lesson : data.lessons()) {
            boolean hasPre = !data.questions(lesson.getId(), LearningMetrics.PRE).isEmpty();
            if (metrics.hasSlide(lesson) || hasPre) {
                int slideDone = (int) students.stream()
                        .filter(s -> data.progress(lesson.getId(), s).map(p -> p.isSlideDone()).orElse(false)).count();
                int preDone = hasPre ? (int) students.stream().filter(s -> data.preDone(lesson.getId(), s)).count() : 0;
                prep.add(new PrepRow(lesson.getId(), lesson.getTitle(),
                        lesson.getPreCloseAt() != null ? lesson.getPreCloseAt() : lesson.getPublishedAt(), slideDone, preDone, hasPre, total));
            }
            if (!data.questions(lesson.getId(), LearningMetrics.POST).isEmpty()) {
                List<Attempt> official = students.stream().map(s -> data.official(lesson.getId(), s))
                        .flatMap(Optional::stream).filter(at -> at.getSubmittedAt() != null).toList();
                Double average = official.isEmpty() ? null
                        : LearningMetrics.round1(official.stream().mapToDouble(at -> at.getScore() == null ? 0 : at.getScore()).average().orElse(0));
                Double max = official.stream().map(Attempt::getMaxScore).filter(Objects::nonNull).findFirst().orElse(null);
                String title = lesson.getPostTitle() != null && !lesson.getPostTitle().isBlank() ? lesson.getPostTitle() : "Bài tập sau giờ học";
                assignments.add(new AssignmentRow(lesson.getId(), title, lesson.getTitle(),
                        lesson.getPostCloseAt(), official.size(), total, average, max, !metrics.postClosed(lesson, now)));
            }
        }
        Collections.reverse(prep);
        Collections.reverse(assignments);
        List<SessionRow> sessions = liveSessionDao.findByCourse(courseId).stream()
                .filter(s -> !"WAITING".equals(s.getStatus())).limit(6).map(s -> {
                    var answers = liveAnswerDao.findBySession(s.getId());
                    Integer accuracy = answers.isEmpty() ? null
                            : Math.round(answers.stream().filter(LiveAnswer::isCorrect).count() * 100f / answers.size());
                    return new SessionRow(s.getId(), s.getCode(),
                            s.getStartedAt() != null ? s.getStartedAt() : s.getCreatedAt(), participantDao.findBySession(s.getId()).size(),
                            total, accuracy, s.getStatus());
                }).toList();
        return new TrackingView(courseId, course.getCode(), course.getName(), preparation, live, post, attention, prep, sessions,
                assignments);
    }

    private static Metric metric(int done, int total, String label) {
        return new Metric(total == 0 ? 0 : Math.round(done * 100f / total), done, total, label);
    }

    @Override
    @Transactional
    public CountResult remind(String courseId, List<String> studentIds) {
        Course course = access.requireLecturer(courseId);
        Set<String> enrolled = Set.copyOf(cards.studentIds(courseId));
        List<String> targets = studentIds.stream().filter(enrolled::contains).distinct().toList();
        if (targets.isEmpty()) {
            throw new BusinessRuleException("Chọn ít nhất một sinh viên của khóa học để nhắc.");
        }
        notifications.notifyAll(targets, NotificationService.COURSE,
                "Giảng viên nhắc bạn hoàn thành việc học trong khóa học " + course.getCode() + " · " + course.getName() + ".",
                "/sinh-vien/khoa-hoc/" + courseId);
        return new CountResult(targets.size(), "Đã gửi nhắc học tới " + targets.size() + " sinh viên");
    }

    @Override
    @Transactional(readOnly = true)
    public GradebookView gradebook(String courseId) {
        Course course = access.requireLecturer(courseId);
        LearningMetrics.Snapshot data = metrics.snapshot(courseId);
        List<Lesson> assignments = data.lessons().stream()
                .filter(l -> !data.questions(l.getId(), LearningMetrics.POST).isEmpty()).toList();
        List<GradeColumn> columns = new ArrayList<>();
        for (int i = 0; i < assignments.size(); i++) {
            columns.add(new GradeColumn(assignments.get(i).getId(), "BT " + (i + 1)));
        }
        Set<String> sessions = liveSessionDao.findByCourse(courseId).stream()
                .filter(s -> "ENDED".equals(s.getStatus())).map(LiveSession::getId).collect(Collectors.toSet());
        Map<String, Integer> sessionQuestions = sessions.stream()
                .collect(Collectors.toMap(id -> id, id -> liveQuestionDao.findBySession(id).size()));
        List<LiveAnswer> liveAnswers = sessions.stream().flatMap(id -> liveAnswerDao.findBySession(id).stream()).toList();
        List<LiveParticipant> participants = sessions.stream()
                .flatMap(id -> participantDao.findBySession(id).stream()).toList();
        List<String> students = cards.studentIds(courseId);
        Map<String, UserAccount> users = userDao.findByIds(students).stream()
                .collect(Collectors.toMap(UserAccount::getId, u -> u));
        List<GradeRow> rows = new ArrayList<>();
        for (String id : students) {
            int asked = participants.stream().filter(p -> p.getStudentId().equals(id))
                    .mapToInt(p -> sessionQuestions.getOrDefault(p.getSessionId(), 0)).sum();
            long right = liveAnswers.stream().filter(a -> a.getStudentId().equals(id) && a.isCorrect()).count();
            UserAccount user = users.get(id);
            rows.add(new GradeRow(id, user == null ? id : user.getName(), user == null ? null : user.getEmail(),
                    LearningMetrics.round1(data.courseProgress(id) / 10.0), data.averageScore(id),
                    asked == 0 ? null : (int) Math.round(right * 100.0 / asked), data.lastAccess(id),
                    assignments.stream().map(l -> data.score10(l.getId(), id).orElse(null)).toList()));
        }
        rows.sort(Comparator.comparing(GradeRow::studentId));
        return new GradebookView(courseId, course.getCode(), course.getName(), columns, rows);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDetail student(String courseId, String studentId) {
        access.requireLecturer(courseId);
        UserAccount user = userDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
        return new StudentDetail(AuthService.toWrapper(user), studyService.resultsFor(courseId, studentId));
    }
}
