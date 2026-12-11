package vn.edu.vju.lms.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.GradeItem;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.service.AssessmentGrader;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.service.TeachingAssistService;
import vn.edu.vju.lms.wrapper.AssistWrappers.CourseInsights;
import vn.edu.vju.lms.wrapper.AssistWrappers.EssayDraft;
import vn.edu.vju.lms.wrapper.AssistWrappers.InsightRow;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReviewRequest;

@Service
public class TeachingAssistServiceImpl implements TeachingAssistService {

    private static final Logger log = LoggerFactory.getLogger(TeachingAssistServiceImpl.class);
    /** A question is worth revisiting when this share of answers is not fully correct. */
    static final double WEAK_SHARE = 0.4;
    /** A student needs support when their official scores average below this share of the maximum. */
    static final double SUPPORT_SHARE = 0.5;
    private static final int MAX_ROWS = 8;

    private final AccessPolicy access;
    private final ILessonDao lessonDao;
    private final IQuestionDao questionDao;
    private final IAttemptDao attemptDao;
    private final IUserAccountDao userDao;
    private final NotificationService notifications;

    public TeachingAssistServiceImpl(AccessPolicy access, ILessonDao lessonDao, IQuestionDao questionDao, IAttemptDao attemptDao,
            IUserAccountDao userDao, NotificationService notifications) {
        this.access = access;
        this.lessonDao = lessonDao;
        this.questionDao = questionDao;
        this.attemptDao = attemptDao;
        this.userDao = userDao;
        this.notifications = notifications;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EssayDraft> drafts(String courseId) {
        access.requireLecturer(courseId);
        Map<String, Lesson> lessons = lessonDao.findByCourse(courseId).stream().collect(Collectors.toMap(Lesson::getId, Function.identity()));
        Map<String, Question> questions = new HashMap<>();
        lessons.keySet().forEach(id -> questionDao.findByLesson(id).forEach(q -> questions.put(q.getId(), q)));
        List<Attempt> attempts = attemptDao.findByCourse(courseId).stream().filter(a -> a.getSubmittedAt() != null).toList();
        Map<String, String> names = userDao.findByIds(attempts.stream().map(Attempt::getStudentId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(UserAccount::getId, UserAccount::getName));
        List<EssayDraft> result = new ArrayList<>();
        for (Attempt attempt : attempts) {
            attempt.getResults().forEach((questionId, item) -> {
                Question question = questions.get(questionId);
                if (question != null && isDraft(item)) {
                    result.add(draft(attempt, question, item, lessons.get(attempt.getLessonId()), names.get(attempt.getStudentId())));
                }
            });
        }
        result.sort(Comparator.comparing(EssayDraft::submittedAt).reversed());
        return result;
    }

    /** An essay the AI graded (it has AI points) that the lecturer has not set by hand yet. */
    static boolean isDraft(GradeItem item) {
        return item.getAiPoints() != null && !item.isManual();
    }

    private static EssayDraft draft(Attempt attempt, Question question, GradeItem item, Lesson lesson, String studentName) {
        List<String> given = attempt.getAnswers().get(question.getId());
        return new EssayDraft(attempt.getId(), question.getId(), attempt.getStudentId(), studentName == null ? attempt.getStudentId() : studentName,
                attempt.getLessonId(), lesson == null ? "" : lesson.getTitle(), question.getContent(),
                given == null || given.isEmpty() ? "" : given.get(0), item.getAiPoints(), item.getAiComment(), item.getMax(),
                attempt.getSubmittedAt());
    }

    @Override
    @Transactional
    public EssayDraft approve(String attemptId, String questionId, ReviewRequest request) {
        Attempt attempt = attemptDao.findById(attemptId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        access.requireLecturer(attempt.getCourseId());
        GradeItem item = attempt.getResults().get(questionId);
        if (item == null || item.getAiPoints() == null) {
            throw new BusinessRuleException("Câu này không có điểm nháp AI để duyệt.");
        }
        if (request.points() > item.getMax()) {
            throw new BusinessRuleException("Điểm duyệt phải từ 0 đến " + LearningMetrics.number(item.getMax()) + ".");
        }
        Question question = questionDao.findById(questionId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi."));
        GradeItem approved = new GradeItem(request.points(), item.getMax(), AssessmentGrader.statusFor(request.points(), item.getMax()),
                item.getAiPoints(), item.getAiComment(), true);
        approved.setLecturerComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim());
        Map<String, GradeItem> results = new LinkedHashMap<>(attempt.getResults());
        results.put(questionId, approved);
        attempt.setResults(results);
        AssessmentGrader.total(attempt);
        attemptDao.merge(attempt);
        Lesson lesson = lessonDao.findById(attempt.getLessonId()).orElse(null);
        notifications.notify(attempt.getStudentId(), NotificationService.COURSE,
                "Giảng viên đã duyệt điểm câu tự luận" + (lesson == null ? "" : " bài " + lesson.getTitle()) + ": "
                        + LearningMetrics.number(request.points()) + "/" + LearningMetrics.number(item.getMax()) + ".",
                "/sinh-vien/khoa-hoc/" + attempt.getCourseId() + "?bai=" + attempt.getLessonId() + "&muc=" + attempt.getPhase());
        log.info("Essay draft approved: attempt {} question {} -> {}", attemptId, questionId, request.points());
        String name = userDao.findById(attempt.getStudentId()).map(UserAccount::getName).orElse(null);
        return draft(attempt, question, approved, lesson, name);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseInsights insights(String courseId) {
        Course course = access.requireLecturer(courseId);
        List<Attempt> attempts = attemptDao.findByCourse(courseId).stream().filter(a -> a.getSubmittedAt() != null).toList();
        List<InsightRow> rows = new ArrayList<>();
        for (Lesson lesson : lessonDao.findByCourse(courseId)) {
            List<Attempt> mine = attempts.stream().filter(a -> lesson.getId().equals(a.getLessonId())).toList();
            for (Question question : questionDao.findByLesson(lesson.getId())) {
                int total = 0;
                int wrong = 0;
                for (Attempt attempt : mine) {
                    GradeItem item = attempt.getResults().get(question.getId());
                    if (item != null) {
                        total++;
                        if (!AssessmentGrader.CORRECT.equals(item.getStatus())) {
                            wrong++;
                        }
                    }
                }
                if (total > 0 && (double) wrong / total >= WEAK_SHARE) {
                    String phase = LearningMetrics.PRE.equals(question.getPhase()) ? "trước giờ học" : "sau giờ học";
                    rows.add(new InsightRow(lesson.getTitle() + " · Câu " + question.getPosition(),
                            wrong + "/" + total + " lượt chưa đúng (" + phase + ")",
                            question.getExplanation() != null && !question.getExplanation().isBlank()
                                    ? "Ôn lại: " + question.getExplanation()
                                    : "Giải thích lại nội dung câu này trên lớp và cho sinh viên làm lại",
                            lesson.getId(), wrong, total));
                }
            }
        }
        rows.sort(Comparator.comparingDouble((InsightRow r) -> -(double) r.wrong() / r.total()).thenComparingInt(r -> -r.total()));
        Map<String, double[]> perStudent = new HashMap<>();
        attempts.stream().filter(a -> a.getNumber() <= 1 && a.getMaxScore() != null && a.getMaxScore() > 0).forEach(a -> {
            double[] sum = perStudent.computeIfAbsent(a.getStudentId(), k -> new double[2]);
            sum[0] += a.getScore() == null ? 0 : a.getScore();
            sum[1] += a.getMaxScore();
        });
        int support = (int) perStudent.values().stream().filter(s -> s[0] / s[1] < SUPPORT_SHARE).count();
        return new CourseInsights(courseId, course.getCode(), course.getName(), rows.stream().limit(MAX_ROWS).toList(), support,
                attempts.size());
    }
}
