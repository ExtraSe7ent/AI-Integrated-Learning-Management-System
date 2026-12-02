package vn.edu.vju.lms.service.impl;

import java.time.Instant;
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
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.entity.Appeal;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.GradeItem;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AppealService;
import vn.edu.vju.lms.service.AssessmentGrader;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealResponseRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealView;

@Service
public class AppealServiceImpl implements AppealService {

    private static final Logger log = LoggerFactory.getLogger(AppealServiceImpl.class);
    public static final String PENDING = "PENDING";
    public static final String RESPONDED = "RESPONDED";

    private final IAppealDao appealDao;
    private final IAttemptDao attemptDao;
    private final IQuestionDao questionDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final LearningMetrics metrics;
    private final NotificationService notifications;

    public AppealServiceImpl(IAppealDao appealDao, IAttemptDao attemptDao, IQuestionDao questionDao,
            AccessPolicy access, CourseCards cards, LearningMetrics metrics, NotificationService notifications) {
        this.appealDao = appealDao;
        this.attemptDao = attemptDao;
        this.questionDao = questionDao;
        this.access = access;
        this.cards = cards;
        this.metrics = metrics;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public AppealView create(String attemptId, AppealRequest request) {
        Attempt attempt = attemptDao.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        String me = UserPrincipal.current().id();
        if (!attempt.getStudentId().equals(me)) {
            throw new ForbiddenOperationException("Bạn chỉ phúc khảo được bài làm của mình.");
        }
        Lesson lesson = access.lessonForStudent(attempt.getLessonId());
        if (attempt.getNumber() != 1 || !LearningMetrics.POST.equals(attempt.getPhase())) {
            throw new BusinessRuleException("Chỉ phúc khảo được lượt 1 (điểm chính thức).");
        }
        if (attempt.getSubmittedAt() == null) {
            throw new BusinessRuleException("Bài làm chưa nộp.");
        }
        GradeItem item = attempt.getResults().get(request.questionId());
        if (item == null) {
            throw new BusinessRuleException("Câu cần phúc khảo không có trong bài làm.");
        }
        boolean waiting = appealDao.findByAttempt(attemptId).stream()
                .anyMatch(a -> a.getQuestionId().equals(request.questionId()) && PENDING.equals(a.getStatus()));
        if (waiting) {
            throw new BusinessRuleException("Câu này đang chờ giảng viên phản hồi phúc khảo.");
        }
        Course course = access.course(lesson.getCourseId());
        Appeal appeal = new Appeal();
        appeal.setId(UUID.randomUUID().toString());
        appeal.setAttemptId(attemptId);
        appeal.setLessonId(lesson.getId());
        appeal.setCourseId(course.getId());
        appeal.setStudentId(me);
        appeal.setLecturerId(course.getLecturerId());
        appeal.setQuestionId(request.questionId());
        appeal.setQuestionNumber(number(lesson.getId(), request.questionId()));
        appeal.setReason(request.reason().trim());
        appeal.setStatus(PENDING);
        appeal.setOldPoints(item.getPoints());
        appeal.setMaxPoints(item.getMax());
        appeal.setOldTotal(attempt.getScore());
        appeal.setCreatedAt(Instant.now());
        appealDao.persist(appeal);
        notifications.notify(course.getLecturerId(), NotificationService.APPEAL,
                "Có yêu cầu phúc khảo mới: " + cards.name(me) + " · " + lesson.getTitle() + " · Câu " + appeal.getQuestionNumber() + ".",
                "/giang-vien/phuc-khao/" + appeal.getId());
        log.info("Appeal {} created on attempt {}", appeal.getId(), attemptId);
        return view(appeal);
    }

    @Override
    @Transactional(readOnly = true)
    public AppealView get(String appealId) {
        Appeal appeal = require(appealId);
        String me = UserPrincipal.current().id();
        if (!appeal.getStudentId().equals(me) && !me.equals(appeal.getLecturerId())) {
            throw new ForbiddenOperationException("Bạn không xem được yêu cầu phúc khảo này.");
        }
        return view(appeal);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppealView> lecturerAppeals(String status) {
        return appealDao.findByLecturer(UserPrincipal.current().id()).stream()
                .filter(a -> !StringUtils.hasText(status) || "ALL".equals(status) || status.equals(a.getStatus()))
                .map(this::view).toList();
    }

    @Override
    @Transactional
    public AppealView respond(String appealId, AppealResponseRequest request) {
        Appeal appeal = require(appealId);
        if (!UserPrincipal.current().id().equals(appeal.getLecturerId())) {
            throw new ForbiddenOperationException("Bạn không phụ trách yêu cầu phúc khảo này.");
        }
        if (!PENDING.equals(appeal.getStatus())) {
            throw new BusinessRuleException("Yêu cầu phúc khảo đã được phản hồi.");
        }
        Attempt attempt = attemptDao.findById(appeal.getAttemptId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài làm."));
        GradeItem item = attempt.getResults().get(appeal.getQuestionId());
        double max = item == null ? appeal.getMaxPoints() : item.getMax();
        if (request.newPoints() < 0 || request.newPoints() > max) {
            throw new BusinessRuleException("Điểm mới phải từ 0 đến " + LearningMetrics.number(max) + ".");
        }
        Map<String, GradeItem> results = new LinkedHashMap<>(attempt.getResults());
        results.put(appeal.getQuestionId(), new GradeItem(request.newPoints(), max,
                AssessmentGrader.statusFor(request.newPoints(), max), item == null ? null : item.getAiPoints(),
                item == null ? null : item.getAiComment(), true));
        attempt.setResults(results);
        AssessmentGrader.total(attempt);
        appeal.setNewPoints(request.newPoints());
        appeal.setNewTotal(attempt.getScore());
        appeal.setResponse(request.response().trim());
        appeal.setStatus(RESPONDED);
        appeal.setRespondedAt(Instant.now());
        appeal.setRespondedBy(UserPrincipal.current().id());
        notifications.notify(appeal.getStudentId(), NotificationService.APPEAL,
                "Giảng viên đã phản hồi yêu cầu phúc khảo Câu " + appeal.getQuestionNumber() + ". Điểm Lượt 1 đã được cập nhật.",
                "/sinh-vien/khoa-hoc/" + appeal.getCourseId() + "?bai=" + appeal.getLessonId() + "&muc=POST");
        log.info("Appeal {} answered: {} -> {}", appealId, appeal.getOldTotal(), appeal.getNewTotal());
        return view(appeal);
    }

    @Override
    @Transactional(readOnly = true)
    public int pendingCount() {
        return (int) appealDao.findByLecturer(UserPrincipal.current().id()).stream()
                .filter(a -> PENDING.equals(a.getStatus())).count();
    }

    private Appeal require(String id) {
        return appealDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu phúc khảo."));
    }

    private int number(String lessonId, String questionId) {
        List<Question> questions = metrics.liveQuestions(lessonId, LearningMetrics.POST);
        for (int i = 0; i < questions.size(); i++) {
            if (questions.get(i).getId().equals(questionId)) {
                return i + 1;
            }
        }
        return 0;
    }

    private AppealView view(Appeal a) {
        Course course = access.course(a.getCourseId());
        Lesson lesson = access.lesson(a.getLessonId());
        Question q = questionDao.findById(a.getQuestionId()).orElse(null);
        Attempt attempt = attemptDao.findById(a.getAttemptId()).orElse(null);
        List<String> answer = attempt == null ? List.of() : attempt.getAnswers().getOrDefault(a.getQuestionId(), List.of());
        GradeItem aiItem = attempt == null ? null : attempt.getResults().get(a.getQuestionId());
        return new AppealView(a.getId(), a.getAttemptId(), attempt == null ? 1 : attempt.getNumber(), lesson.getId(),
                lesson.getTitle(), course.getId(), course.getCode(), course.getName(), a.getStudentId(),
                cards.name(a.getStudentId()), a.getQuestionId(), a.getQuestionNumber(), q == null ? null : q.getType(),
                q == null ? null : q.getContent(), q == null ? List.of() : q.getOptions(), answer,
                q == null ? List.of() : AssessmentGrader.correctAnswer(q), a.getReason(), a.getStatus(), a.getOldPoints(),
                a.getNewPoints(), a.getMaxPoints(), a.getOldTotal(), a.getNewTotal(), a.getResponse(), a.getCreatedAt(),
                a.getRespondedAt(), cards.name(a.getRespondedBy()), aiItem == null ? null : aiItem.getAiComment(),
                aiItem == null ? null : aiItem.getAiPoints());
    }
}
