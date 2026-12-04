package vn.edu.vju.lms.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.ILessonReviewDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Enrollment;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonProgress;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;

/** Builds the course card each role sees (Hình 10, 29, 49, 55). */
@Component
public class CourseCards {

    public static final String CURRENT_SEMESTER = "Học kỳ I · 2026–2027";

    private final IUserAccountDao userDao;
    private final IEnrollmentDao enrollmentDao;
    private final ILessonDao lessonDao;
    private final IMaterialFeedbackDao feedbackDao;
    private final ILessonReviewDao reviewDao;
    private final LearningMetrics metrics;

    public CourseCards(IUserAccountDao userDao, IEnrollmentDao enrollmentDao, ILessonDao lessonDao,
            IMaterialFeedbackDao feedbackDao, ILessonReviewDao reviewDao, LearningMetrics metrics) {
        this.userDao = userDao;
        this.enrollmentDao = enrollmentDao;
        this.lessonDao = lessonDao;
        this.feedbackDao = feedbackDao;
        this.reviewDao = reviewDao;
        this.metrics = metrics;
    }

    public String name(String userId) {
        return userId == null ? null : userDao.findById(userId).map(UserAccount::getName).orElse(userId);
    }

    public Map<String, String> names(java.util.Collection<String> ids) {
        return userDao.findByIds(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(UserAccount::getId, UserAccount::getName));
    }

    public List<String> studentIds(String courseId) {
        return enrollmentDao.findByCourse(courseId).stream().map(Enrollment::getStudentId).toList();
    }

    private CourseCard base(Course c, Integer progress, Integer openFeedback, Integer newResponses, Integer reviewed,
            String continueId, String continueLabel, Integer completion) {
        List<Lesson> lessons = lessonDao.findByCourse(c.getId());
        boolean recent = c.getCreatedAt() != null && Duration.between(c.getCreatedAt(), Instant.now()).toHours() < 24
                && enrollmentDao.findByCourse(c.getId()).isEmpty();
        return new CourseCard(c.getId(), c.getCode(), c.getName(), c.getCredits(), c.getSemester(), c.getStatus(),
                c.getLecturerId(), name(c.getLecturerId()), c.getLeaderId(), name(c.getLeaderId()),
                enrollmentDao.findByCourse(c.getId()).size(), lessons.size(), progress, recent, openFeedback,
                newResponses, reviewed, continueId, continueLabel, completion);
    }

    /** Student: own progress and the lesson to continue ("Tiếp tục · Bài 1"). */
    public CourseCard forStudent(Course course, String studentId) {
        LearningMetrics.Snapshot data = metrics.snapshot(course.getId());
        Lesson next = continueLesson(data, studentId).orElse(null);
        return base(course, data.courseProgress(studentId), null, null, null,
                next == null ? null : next.getId(), next == null ? null : "Tiếp tục · Bài " + next.getPosition(), null);
    }

    /** The lesson last opened, else the first published lesson the student has not finished. */
    public Optional<Lesson> continueLesson(LearningMetrics.Snapshot data, String studentId) {
        Map<String, Lesson> byId = data.lessons().stream().collect(Collectors.toMap(Lesson::getId, Function.identity()));
        Optional<Lesson> last = data.lessons().stream()
                .map(l -> data.progress(l.getId(), studentId).orElse(null))
                .filter(p -> p != null && p.getLastAccessAt() != null)
                .max(Comparator.comparing(LessonProgress::getLastAccessAt))
                .map(p -> byId.get(p.getLessonId()));
        if (last.isPresent()) {
            return last;
        }
        return data.lessons().stream()
                .filter(l -> data.activities(l, studentId).stream().anyMatch(a -> !a.done()))
                .findFirst().or(() -> data.lessons().stream().findFirst());
    }

    /** Lecturer: share of lessons already published, and feedback waiting for them ("3 góp ý cần xử lý"). */
    public CourseCard forLecturer(Course course) {
        List<Lesson> lessons = lessonDao.findByCourse(course.getId());
        int published = (int) lessons.stream().filter(l -> AccessPolicy.PUBLISHED.equals(l.getStatus())).count();
        int open = (int) feedbackDao.findByCourse(course.getId()).stream().filter(f -> "OPEN".equals(f.getStatus())).count();
        return base(course, lessons.isEmpty() ? 0 : Math.round(published * 100f / lessons.size()), open, null, null,
                null, null, null);
    }

    /** Course leader: open feedback, new lecturer replies and how many lessons were reviewed ("Đã rà soát 8/12 bài"). */
    public CourseCard forLeader(Course course, String leaderId) {
        var feedback = feedbackDao.findByCourse(course.getId()).stream()
                .filter(f -> leaderId.equals(f.getLeaderId())).toList();
        int open = (int) feedback.stream().filter(f -> !"CLOSED".equals(f.getStatus())).count();
        int responses = (int) feedback.stream().filter(f -> f.isLeaderUnread()).count();
        var lessonIds = lessonDao.findByCourse(course.getId()).stream().map(Lesson::getId).toList();
        int reviewed = (int) reviewDao.findByLeader(leaderId).stream()
                .filter(r -> lessonIds.contains(r.getLessonId())).map(r -> r.getLessonId()).distinct().count();
        return base(course, lessonIds.isEmpty() ? 0 : Math.round(reviewed * 100f / lessonIds.size()), open, responses,
                reviewed, null, null, null);
    }

    /** Dean: average self-study completion of the students in the course, null when it has no students. */
    public CourseCard forDean(Course course) {
        return base(course, null, null, null, null, null, null, completion(course.getId()));
    }

    public Integer completion(String courseId) {
        List<String> students = studentIds(courseId);
        if (students.isEmpty()) {
            return null;
        }
        LearningMetrics.Snapshot data = metrics.snapshot(courseId);
        return (int) Math.round(students.stream().mapToInt(data::courseProgress).average().orElse(0));
    }
}
