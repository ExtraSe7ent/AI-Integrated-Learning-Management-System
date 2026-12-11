package vn.edu.vju.lms.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.IReminderLogDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Enrollment;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.ReminderLog;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.MailService;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.service.ReminderService;
import vn.edu.vju.lms.wrapper.AssistWrappers.DueReminder;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderEntry;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderScan;

@Service
public class ReminderServiceImpl implements ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderServiceImpl.class);
    static final Duration WINDOW = Duration.ofHours(24);
    static final String SYSTEM = "SYSTEM";
    static final String EMAIL = "EMAIL";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final ILessonDao lessonDao;
    private final ICourseDao courseDao;
    private final IEnrollmentDao enrollmentDao;
    private final IAttemptDao attemptDao;
    private final IUserAccountDao userDao;
    private final IReminderLogDao reminderDao;
    private final NotificationService notifications;
    private final MailService mail;

    public ReminderServiceImpl(ILessonDao lessonDao, ICourseDao courseDao, IEnrollmentDao enrollmentDao, IAttemptDao attemptDao,
            IUserAccountDao userDao, IReminderLogDao reminderDao, NotificationService notifications, MailService mail) {
        this.lessonDao = lessonDao;
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.attemptDao = attemptDao;
        this.userDao = userDao;
        this.reminderDao = reminderDao;
        this.notifications = notifications;
        this.mail = mail;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DueReminder> due() {
        return compute(Instant.now());
    }

    List<DueReminder> compute(Instant now) {
        Instant until = now.plus(WINDOW);
        List<DueReminder> result = new ArrayList<>();
        for (Lesson lesson : lessonDao.findAll()) {
            if (!"PUBLISHED".equals(lesson.getStatus())) {
                continue;
            }
            for (String phase : List.of(LearningMetrics.PRE, LearningMetrics.POST)) {
                Instant deadline = LearningMetrics.PRE.equals(phase) ? lesson.getPreCloseAt() : lesson.getPostCloseAt();
                if (deadline == null || deadline.isBefore(now) || deadline.isAfter(until)) {
                    continue;
                }
                result.addAll(dueFor(lesson, phase, deadline));
            }
        }
        result.sort(Comparator.comparing(DueReminder::deadline).thenComparing(DueReminder::studentName));
        return result;
    }

    private List<DueReminder> dueFor(Lesson lesson, String phase, Instant deadline) {
        Course course = courseDao.findById(lesson.getCourseId()).orElse(null);
        if (course == null) {
            return List.of();
        }
        List<Attempt> attempts = attemptDao.findByLesson(lesson.getId()).stream().filter(a -> phase.equals(a.getPhase())).toList();
        Set<String> submitted = attempts.stream().filter(a -> a.getSubmittedAt() != null).map(Attempt::getStudentId)
                .collect(Collectors.toSet());
        Set<String> started = attempts.stream().map(Attempt::getStudentId).collect(Collectors.toSet());
        Set<String> reminded = reminderDao.findByLesson(lesson.getId()).stream().filter(r -> phase.equals(r.getPhase()))
                .map(ReminderLog::getStudentId).collect(Collectors.toSet());
        List<String> pending = enrollmentDao.findByCourse(course.getId()).stream().map(Enrollment::getStudentId)
                .filter(id -> !submitted.contains(id)).toList();
        Map<String, UserAccount> students = userDao.findByIds(pending).stream()
                .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        String title = LearningMetrics.PRE.equals(phase) ? "Tự học · " + lesson.getTitle()
                : lesson.getPostTitle() != null && !lesson.getPostTitle().isBlank() ? lesson.getPostTitle() : "Bài tập · " + lesson.getTitle();
        List<DueReminder> result = new ArrayList<>();
        for (String id : pending) {
            UserAccount student = students.get(id);
            if (student == null || !student.isActive()) {
                continue;
            }
            String subject = "Nhắc hạn " + (LearningMetrics.PRE.equals(phase) ? "tự học" : "bài tập") + " · " + course.getCode();
            String body = "Chào " + student.getName() + ",\n\n" + title + " của khóa " + course.getCode() + " · " + course.getName()
                    + " sẽ đóng lúc " + TIME.format(deadline) + ".\nBạn chưa nộp bài. Hãy vào VJU Learning để hoàn thành trước hạn.\n\nVJU Learning";
            result.add(new DueReminder(id, student.getName(), student.getEmail(), course.getId(), course.getCode(), lesson.getId(),
                    title, phase, deadline, started.contains(id) ? "Đang làm" : "Chưa nộp", reminded.contains(id), subject, body));
        }
        return result;
    }

    @Override
    @Transactional
    public ReminderScan send() {
        Instant now = Instant.now();
        List<DueReminder> due = compute(now);
        Set<String> existing = new HashSet<>();
        due.stream().map(DueReminder::lessonId).distinct().forEach(lessonId -> reminderDao.findByLesson(lessonId)
                .forEach(r -> existing.add(key(r.getStudentId(), r.getLessonId(), r.getPhase(), r.getChannel()))));
        int recorded = 0;
        int emailed = 0;
        Set<String> students = new HashSet<>();
        for (DueReminder d : due) {
            if (existing.add(key(d.studentId(), d.lessonId(), d.phase(), SYSTEM))) {
                notifications.notify(d.studentId(), NotificationService.COURSE,
                        d.title() + " (" + d.courseCode() + ") sẽ đóng lúc " + TIME.format(d.deadline()) + ". Bạn chưa nộp bài.",
                        "/sinh-vien/khoa-hoc/" + d.courseId() + "?bai=" + d.lessonId() + "&muc=" + d.phase());
                reminderDao.persist(entry(d, SYSTEM, "RECORDED", now));
                recorded++;
                students.add(d.studentId());
            }
            if (existing.add(key(d.studentId(), d.lessonId(), d.phase(), EMAIL))) {
                boolean sent = mail.configured() && d.studentEmail() != null && mail.send(d.studentEmail(), d.emailSubject(), d.emailBody());
                reminderDao.persist(entry(d, EMAIL, sent ? "SENT" : "SIMULATED", now));
                if (sent) {
                    emailed++;
                }
                students.add(d.studentId());
            }
        }
        log.info("Deadline reminders: {} students, {} in-app, {} e-mailed", students.size(), recorded, emailed);
        return new ReminderScan(students.size(), recorded, emailed, mail.configured(), compute(now));
    }

    private static String key(String student, String lesson, String phase, String channel) {
        return student + "|" + lesson + "|" + phase + "|" + channel;
    }

    private static ReminderLog entry(DueReminder d, String channel, String status, Instant now) {
        ReminderLog r = new ReminderLog();
        r.setId(UUID.randomUUID().toString());
        r.setStudentId(d.studentId());
        r.setCourseId(d.courseId());
        r.setLessonId(d.lessonId());
        r.setPhase(d.phase());
        r.setChannel(channel);
        r.setStatus(status);
        r.setDeadlineAt(d.deadline());
        r.setCreatedAt(now);
        return r;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReminderEntry> log() {
        List<ReminderLog> logs = reminderDao.findRecent();
        Map<String, String> names = userDao.findByIds(logs.stream().map(ReminderLog::getStudentId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(UserAccount::getId, UserAccount::getName));
        Map<String, String> codes = courseDao.findByIds(logs.stream().map(ReminderLog::getCourseId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Course::getId, Course::getCode));
        Map<String, String> lessons = lessonDao.findByCourses(codes.keySet()).stream()
                .collect(Collectors.toMap(Lesson::getId, Lesson::getTitle));
        return logs.stream().map(r -> new ReminderEntry(r.getId(), r.getCreatedAt(), r.getStudentId(),
                names.getOrDefault(r.getStudentId(), r.getStudentId()), codes.getOrDefault(r.getCourseId(), ""),
                lessons.getOrDefault(r.getLessonId(), ""), r.getChannel(), r.getStatus())).toList();
    }
}
