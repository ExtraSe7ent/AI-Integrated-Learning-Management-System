package vn.edu.vju.lms.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAppealDao;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.entity.Appeal;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.GradeItem;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AssessmentGrader;
import vn.edu.vju.lms.service.AssessmentService;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AttemptSummary;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AttemptView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.EssayReviewItem;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PostClassView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PreClassView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.QuestionReview;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.StudentQuestion;

@Service
public class AssessmentServiceImpl implements AssessmentService {

    private static final Logger log = LoggerFactory.getLogger(AssessmentServiceImpl.class);
    /** Answers that reach the server a few seconds after the clock hit zero still count (network delay). */
    private static final Duration GRACE = Duration.ofSeconds(5);

    private final IAttemptDao attemptDao;
    private final IAppealDao appealDao;
    private final AccessPolicy access;
    private final LearningMetrics metrics;
    private final AssessmentGrader grader;
    private final CourseCards cards;
    private final NotificationService notifications;

    public AssessmentServiceImpl(IAttemptDao attemptDao, IAppealDao appealDao, AccessPolicy access,
            LearningMetrics metrics, AssessmentGrader grader, CourseCards cards, NotificationService notifications) {
        this.attemptDao = attemptDao;
        this.appealDao = appealDao;
        this.access = access;
        this.metrics = metrics;
        this.grader = grader;
        this.cards = cards;
        this.notifications = notifications;
    }

    // ---------------------------------------------------------------- Trước lớp

    @Override
    @Transactional
    public PreClassView preClass(String lessonId) {
        Lesson lesson = access.lessonForStudent(lessonId);
        metrics.touch(lesson, me());
        return preView(lesson);
    }

    @Override
    @Transactional
    public PreClassView savePre(String lessonId, Map<String, List<String>> answers) {
        Lesson lesson = access.lessonForStudent(lessonId);
        Attempt attempt = editablePre(lesson);
        attempt.setAnswers(clean(answers, metrics.liveQuestions(lessonId, LearningMetrics.PRE)));
        return preView(lesson);
    }

    @Override
    @Transactional
    public PreClassView submitPre(String lessonId) {
        Lesson lesson = access.lessonForStudent(lessonId);
        Attempt attempt = editablePre(lesson);
        grader.gradeAttempt(attempt, metrics.liveQuestions(lessonId, LearningMetrics.PRE));
        attempt.setSubmittedAt(Instant.now());
        log.info("Pre-class work of lesson {} submitted by {}", lessonId, me());
        return preView(lesson);
    }

    private String preLock(Lesson lesson, boolean submitted) {
        Instant now = Instant.now();
        if (!metrics.hasSlide(lesson)) {
            return "Mở khi có slide";
        }
        if (lesson.getPreOpenAt() != null && now.isBefore(lesson.getPreOpenAt())) {
            return "Mở lúc " + metrics.dateTime(lesson.getPreOpenAt());
        }
        if (!submitted && lesson.getPreCloseAt() != null && now.isAfter(lesson.getPreCloseAt())) {
            return "Đã hết hạn nộp bài.";
        }
        return null;
    }

    private Attempt editablePre(Lesson lesson) {
        Attempt attempt = metrics.attempts(lesson.getId(), me(), LearningMetrics.PRE).stream().findFirst()
                .orElse(null);
        if (attempt != null && attempt.getSubmittedAt() != null) {
            throw new BusinessRuleException("Bài tập trước lớp đã nộp.");
        }
        String lock = preLock(lesson, false);
        if (lock != null) {
            throw new BusinessRuleException(lock);
        }
        if (metrics.liveQuestions(lesson.getId(), LearningMetrics.PRE).isEmpty()) {
            throw new BusinessRuleException("Bài học chưa có câu hỏi trước giờ học.");
        }
        return attempt != null ? attempt : attemptDao.persist(newAttempt(lesson, LearningMetrics.PRE, 1, null));
    }

    private PreClassView preView(Lesson lesson) {
        Attempt attempt = metrics.attempts(lesson.getId(), me(), LearningMetrics.PRE).stream().findFirst().orElse(null);
        boolean submitted = attempt != null && attempt.getSubmittedAt() != null;
        String lock = preLock(lesson, submitted);
        List<Question> questions = metrics.liveQuestions(lesson.getId(), LearningMetrics.PRE);
        return new PreClassView(lesson.getId(), lesson.getTitle(), lesson.getPreOpenAt(), lesson.getPreCloseAt(),
                lock == null && !submitted, lock, submitted, attempt == null ? null : attempt.getSubmittedAt(),
                lock != null && !submitted ? List.of() : studentQuestions(questions),
                attempt == null ? Map.of() : attempt.getAnswers(),
                submitted ? attempt.getScore() : null, submitted ? attempt.getMaxScore() : null);
    }

    // ---------------------------------------------------------------- Sau lớp

    @Override
    @Transactional
    public PostClassView postClass(String lessonId) {
        Lesson lesson = access.lessonForStudent(lessonId);
        metrics.touch(lesson, me());
        List<Attempt> attempts = metrics.attempts(lessonId, me(), LearningMetrics.POST);
        attempts.forEach(this::closeIfExpired);
        List<Question> questions = metrics.liveQuestions(lessonId, LearningMetrics.POST);
        Instant now = Instant.now();
        boolean open = metrics.postOpen(lesson, now);
        boolean closed = metrics.postClosed(lesson, now);
        String lock = questions.isEmpty() ? "Bài học chưa có bài tập sau giờ học."
                : !open ? "Mở sau buổi học · " + metrics.durationOf(lesson) + " phút"
                : closed ? "Bài tập đã đóng lúc " + metrics.dateTime(lesson.getPostCloseAt()) + "." : null;
        AttemptSummary inProgress = attempts.stream().filter(a -> a.getSubmittedAt() == null).findFirst()
                .map(this::summary).orElse(null);
        return new PostClassView(lessonId, lesson.getTitle(),
                StringUtils.hasText(lesson.getPostTitle()) ? lesson.getPostTitle() : "Bài tập sau lớp",
                metrics.durationOf(lesson), questions.size(), questions.stream().mapToDouble(Question::getPoints).sum(),
                lesson.getPostOpenAt(), lesson.getPostCloseAt(), open && !closed, closed, lock, inProgress,
                attempts.stream().filter(a -> a.getSubmittedAt() != null).map(this::summary).toList());
    }

    @Override
    @Transactional
    public AttemptView startPost(String lessonId) {
        Lesson lesson = access.lessonForStudent(lessonId);
        List<Attempt> attempts = metrics.attempts(lessonId, me(), LearningMetrics.POST);
        attempts.forEach(this::closeIfExpired);
        var running = attempts.stream().filter(a -> a.getSubmittedAt() == null).findFirst();
        if (running.isPresent()) {
            return view(running.get());
        }
        Instant now = Instant.now();
        if (metrics.liveQuestions(lessonId, LearningMetrics.POST).isEmpty()) {
            throw new BusinessRuleException("Bài học chưa có bài tập sau giờ học.");
        }
        if (!metrics.postOpen(lesson, now)) {
            throw new BusinessRuleException("Bài tập chưa mở. Bài tập mở sau buổi học.");
        }
        if (metrics.postClosed(lesson, now)) {
            throw new BusinessRuleException("Bài tập đã hết hạn.");
        }
        Attempt attempt = newAttempt(lesson, LearningMetrics.POST, attempts.size() + 1,
                now.plus(Duration.ofMinutes(metrics.durationOf(lesson))));
        attemptDao.persist(attempt);
        log.info("Attempt {} of lesson {} started by {}", attempt.getNumber(), lessonId, me());
        return view(attempt);
    }

    @Override
    @Transactional
    public AttemptView attempt(String attemptId) {
        Attempt attempt = readable(attemptId);
        closeIfExpired(attempt);
        return view(attempt);
    }

    @Override
    @Transactional
    public AttemptView saveAnswers(String attemptId, Map<String, List<String>> answers) {
        Attempt attempt = own(attemptId);
        if (attempt.getSubmittedAt() != null) {
            throw new BusinessRuleException("Bài đã nộp, không sửa được bài ở lượt này.");
        }
        if (!closeIfExpired(attempt)) {
            attempt.setAnswers(clean(answers, metrics.liveQuestions(attempt.getLessonId(), attempt.getPhase())));
        }
        return view(attempt);
    }

    @Override
    @Transactional
    public AttemptView submit(String attemptId) {
        Attempt attempt = own(attemptId);
        if (attempt.getSubmittedAt() != null) {
            throw new BusinessRuleException("Bài đã nộp, không sửa được bài ở lượt này.");
        }
        finish(attempt, false);
        return view(attempt);
    }

    /** "Hết giờ tự nộp; câu chưa trả lời tính 0 điểm" — applied whenever the attempt is touched after its deadline. */
    private boolean closeIfExpired(Attempt attempt) {
        if (attempt.getSubmittedAt() == null && attempt.getDeadlineAt() != null
                && Instant.now().isAfter(attempt.getDeadlineAt().plus(GRACE))) {
            finish(attempt, true);
            return true;
        }
        return false;
    }

    private void finish(Attempt attempt, boolean auto) {
        grader.gradeAttempt(attempt, metrics.liveQuestions(attempt.getLessonId(), attempt.getPhase()));
        Instant now = Instant.now();
        attempt.setSubmittedAt(auto && attempt.getDeadlineAt() != null && attempt.getDeadlineAt().isBefore(now)
                ? attempt.getDeadlineAt() : now);
        attempt.setAutoSubmitted(auto);
        if (LearningMetrics.POST.equals(attempt.getPhase()) && attempt.getNumber() == 1) {
            Course course = access.course(attempt.getCourseId());
            notifications.notify(course.getLecturerId(), NotificationService.COURSE,
                    "Có bài nộp mới trong khóa học " + course.getCode() + ".", "/giang-vien/theo-doi?khoa=" + course.getId());
        }
        log.info("Attempt {} of {} submitted{} with {}/{}", attempt.getNumber(), attempt.getStudentId(),
                auto ? " automatically" : "", attempt.getScore(), attempt.getMaxScore());
    }

    // ---------------------------------------------------------------- Duyệt tự luận (giảng viên)

    @Override
    @Transactional(readOnly = true)
    public List<EssayReviewItem> essayReviews(String courseId) {
        access.requireLecturer(courseId);
        List<EssayReviewItem> items = new ArrayList<>();
        Map<String, String> names = cards.names(cards.studentIds(courseId));
        for (Attempt attempt : attemptDao.findByCourse(courseId)) {
            if (attempt.getSubmittedAt() == null || attempt.getNumber() != 1 || !LearningMetrics.POST.equals(attempt.getPhase())) {
                continue;
            }
            Lesson lesson = access.lesson(attempt.getLessonId());
            List<Question> questions = metrics.liveQuestions(lesson.getId(), LearningMetrics.POST);
            for (int i = 0; i < questions.size(); i++) {
                Question q = questions.get(i);
                GradeItem item = attempt.getResults().get(q.getId());
                if ("ESSAY".equals(q.getType()) && item != null && !item.isApproved()) {
                    List<String> answer = attempt.getAnswers().getOrDefault(q.getId(), List.of());
                    items.add(new EssayReviewItem(attempt.getId(), attempt.getStudentId(),
                            names.getOrDefault(attempt.getStudentId(), attempt.getStudentId()), lesson.getId(),
                            lesson.getTitle(), q.getId(), i + 1, q.getContent(), answer.isEmpty() ? "" : answer.get(0),
                            q.getSampleAnswer(), item.getAiDraft(), item.getAiComment(), item.getMax()));
                }
            }
        }
        items.sort(Comparator.comparing(EssayReviewItem::lessonTitle).thenComparing(EssayReviewItem::studentId));
        return items;
    }

    @Override
    @Transactional
    public void approveEssay(String attemptId, String questionId, double points) {
        Attempt attempt = attemptDao.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        Course course = access.requireLecturer(attempt.getCourseId());
        GradeItem item = attempt.getResults().get(questionId);
        if (item == null) {
            throw new ResourceNotFoundException("Không tìm thấy câu hỏi trong bài làm.");
        }
        if (points < 0 || points > item.getMax()) {
            throw new BusinessRuleException("Điểm phải từ 0 đến " + LearningMetrics.number(item.getMax()) + ".");
        }
        Map<String, GradeItem> results = new LinkedHashMap<>(attempt.getResults());
        results.put(questionId, new GradeItem(points, item.getMax(), AssessmentGrader.statusFor(points, item.getMax()),
                item.getAiDraft() == null ? points : item.getAiDraft(), item.getAiComment(), true));
        attempt.setResults(results);
        AssessmentGrader.total(attempt);
        if (!attempt.isPendingReview()) {
            Lesson lesson = access.lesson(attempt.getLessonId());
            notifications.notify(attempt.getStudentId(), NotificationService.COURSE,
                    "Bài tập sau lớp của \"" + lesson.getTitle() + "\" (" + course.getCode() + ") đã có điểm chính thức: "
                            + LearningMetrics.number(attempt.getScore()) + "/" + LearningMetrics.number(attempt.getMaxScore()) + ".",
                    "/sinh-vien/khoa-hoc/" + course.getId() + "?bai=" + lesson.getId());
        }
    }

    // ---------------------------------------------------------------- Helpers

    private Attempt newAttempt(Lesson lesson, String phase, int number, Instant deadline) {
        Attempt attempt = new Attempt();
        attempt.setId(UUID.randomUUID().toString());
        attempt.setLessonId(lesson.getId());
        attempt.setCourseId(lesson.getCourseId());
        attempt.setStudentId(me());
        attempt.setPhase(phase);
        attempt.setNumber(number);
        attempt.setStartedAt(Instant.now());
        attempt.setDeadlineAt(deadline);
        return attempt;
    }

    /** Keeps only answers to the lesson's questions; a choice must be one of the options. */
    private static Map<String, List<String>> clean(Map<String, List<String>> answers, List<Question> questions) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (Question q : questions) {
            List<String> value = answers.get(q.getId());
            if (value == null) {
                continue;
            }
            if ("MCQ".equals(q.getType())) {
                if (!value.isEmpty() && value.get(0) != null && value.get(0).matches("\\d+")
                        && Integer.parseInt(value.get(0)) < q.getOptions().size()) {
                    result.put(q.getId(), List.of(value.get(0)));
                }
            } else {
                result.put(q.getId(), value.stream().map(v -> v == null ? "" : v).limit(QuestionLimits.MAX_PARTS).toList());
            }
        }
        return result;
    }

    private static final class QuestionLimits {
        static final int MAX_PARTS = 5;
    }

    private Attempt own(String attemptId) {
        Attempt attempt = attemptDao.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        if (!attempt.getStudentId().equals(me())) {
            throw new ForbiddenOperationException("Bạn chỉ thao tác được trên bài làm của mình.");
        }
        access.lessonForStudent(attempt.getLessonId());
        return attempt;
    }

    /** The student who owns it, or the lecturer/leader of the course (chi tiết bài làm khi phúc khảo). */
    private Attempt readable(String attemptId) {
        Attempt attempt = attemptDao.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        if (!attempt.getStudentId().equals(me())) {
            access.requireStaff(attempt.getCourseId());
        }
        return attempt;
    }

    static List<StudentQuestion> studentQuestions(List<Question> questions) {
        List<StudentQuestion> result = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            result.add(new StudentQuestion(q.getId(), i + 1, q.getType(), q.getContent(), q.getOptions(),
                    "FILL".equals(q.getType()) ? q.getBlanks().size() : 0, q.getPoints()));
        }
        return result;
    }

    private AttemptView view(Attempt attempt) {
        List<Question> questions = metrics.liveQuestions(attempt.getLessonId(), attempt.getPhase());
        boolean submitted = attempt.getSubmittedAt() != null;
        List<QuestionReview> review = null;
        if (submitted) {
            review = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                Question q = questions.get(i);
                GradeItem item = attempt.getResults().get(q.getId());
                review.add(new QuestionReview(q.getId(), i + 1, q.getType(), q.getContent(), q.getOptions(),
                        attempt.getAnswers().getOrDefault(q.getId(), List.of()), AssessmentGrader.correctAnswer(q),
                        item == null ? 0 : item.getPoints(), item == null ? q.getPoints() : item.getMax(),
                        item == null ? AssessmentGrader.WRONG : item.getStatus(), q.getExplanation(),
                        item == null ? null : item.getAiComment()));
            }
        }
        return new AttemptView(attempt.getId(), attempt.getLessonId(), attempt.getPhase(), attempt.getNumber(),
                attempt.getNumber() == 1, attempt.getStartedAt(), attempt.getDeadlineAt(), attempt.getSubmittedAt(),
                studentQuestions(questions), attempt.getAnswers(), submitted ? attempt.getScore() : null,
                submitted ? attempt.getMaxScore() : null, attempt.isPendingReview(), review);
    }

    private AttemptSummary summary(Attempt attempt) {
        List<Appeal> appeals = appealDao.findByAttempt(attempt.getId());
        Appeal latest = appeals.isEmpty() ? null : appeals.get(appeals.size() - 1);
        Double previous = appeals.stream().filter(a -> "RESPONDED".equals(a.getStatus()) && a.getOldTotal() != null
                && !a.getOldTotal().equals(a.getNewTotal())).map(Appeal::getOldTotal).findFirst().orElse(null);
        return new AttemptSummary(attempt.getId(), attempt.getNumber(), attempt.getNumber() == 1, attempt.getStartedAt(),
                attempt.getSubmittedAt(), attempt.getScore(), attempt.getMaxScore(), attempt.isPendingReview(), previous,
                latest == null ? null : latest.getStatus(), latest == null ? null : latest.getId());
    }

    private static String me() {
        return UserPrincipal.current().id();
    }
}
