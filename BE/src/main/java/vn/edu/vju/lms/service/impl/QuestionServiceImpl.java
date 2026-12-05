package vn.edu.vju.lms.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.ai.QuestionGenerator;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.service.FileStorageService;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.QuestionRules;
import vn.edu.vju.lms.service.QuestionService;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingSchedule;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;
import vn.edu.vju.lms.wrapper.LessonWrappers.ScheduleRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.AiSuggestRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionGroups;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionView;

@Service
public class QuestionServiceImpl implements QuestionService {

    private static final Logger log = LoggerFactory.getLogger(QuestionServiceImpl.class);

    private final IQuestionDao questionDao;
    private final AccessPolicy access;
    private final FileStorageService storage;
    private final QuestionGenerator generator;
    private final LearningMetrics metrics;
    private final ObjectMapper mapper;

    public QuestionServiceImpl(IQuestionDao questionDao, AccessPolicy access, FileStorageService storage,
            QuestionGenerator generator, LearningMetrics metrics, ObjectMapper mapper) {
        this.questionDao = questionDao;
        this.access = access;
        this.storage = storage;
        this.generator = generator;
        this.metrics = metrics;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionGroups list(String lessonId) {
        Lesson lesson = access.lessonForStaff(lessonId);
        List<QuestionView> pre = new ArrayList<>();
        List<QuestionView> post = new ArrayList<>();
        for (Question q : questionDao.findByLesson(lessonId)) {
            List<QuestionView> group = LearningMetrics.PRE.equals(q.getPhase()) ? pre : post;
            group.add(view(q, group.size() + 1));
        }
        PendingSchedule sched = pendingSchedule(lesson);
        PhaseSettings preSettings = sched.hasPre()
                ? new PhaseSettings(LearningMetrics.PRE, sched.preOpenAt(), sched.preCloseAt(), null, null)
                : new PhaseSettings(LearningMetrics.PRE, lesson.getPreOpenAt(), lesson.getPreCloseAt(), null, null);
        PhaseSettings postSettings = sched.hasPost()
                ? new PhaseSettings(LearningMetrics.POST, sched.postOpenAt(), sched.postCloseAt(), sched.postTitle(),
                        sched.postDurationMinutes())
                : new PhaseSettings(LearningMetrics.POST, lesson.getPostOpenAt(), lesson.getPostCloseAt(),
                        lesson.getPostTitle(), metrics.durationOf(lesson));
        return new QuestionGroups(preSettings, pre, postSettings, post);
    }

    @Override
    @Transactional
    public QuestionView create(String lessonId, QuestionRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        QuestionRules.validate(request);
        Question question = new Question();
        question.setId(UUID.randomUUID().toString());
        question.setLessonId(lessonId);
        question.setCreatedAt(Instant.now());
        question.setPosition((int) questionDao.findByLesson(lessonId).stream()
                .filter(q -> request.phase().equals(q.getPhase())).count() + 1);
        QuestionRules.apply(question, request);
        if (published(lesson)) {
            question.setPendingAction(LearningMetrics.CREATE);
        } else {
            lesson.setUpdatedAt(Instant.now());
        }
        questionDao.persist(question);
        log.info("Question added to lesson {} ({})", lessonId, request.phase());
        return view(question, question.getPosition());
    }

    @Override
    @Transactional
    public List<QuestionView> createAll(String lessonId, List<QuestionRequest> requests) {
        access.lessonForLecturer(lessonId);
        for (int i = 0; i < requests.size(); i++) {
            try {
                QuestionRules.validate(requests.get(i));
            } catch (BusinessRuleException e) {
                throw new BusinessRuleException("Câu " + (i + 1) + ": " + e.getMessage());
            }
        }
        return requests.stream().map(request -> create(lessonId, request)).toList();
    }

    @Override
    @Transactional
    public QuestionView update(String questionId, QuestionRequest request) {
        Question question = require(questionId);
        Lesson lesson = access.lessonForLecturer(question.getLessonId());
        QuestionRules.validate(request);
        if (!request.phase().equals(question.getPhase())) {
            throw new BusinessRuleException("Không chuyển câu hỏi sang nhóm khác. Hãy tạo câu mới trong nhóm kia.");
        }
        if (published(lesson) && !LearningMetrics.CREATE.equals(question.getPendingAction())) {
            // Students keep seeing the current version until the lecturer confirms "Cập nhật" (mục 3.6).
            question.setPendingAction("UPDATE");
            question.setPendingJson(json(request));
        } else {
            QuestionRules.apply(question, request);
            if (!published(lesson)) {
                lesson.setUpdatedAt(Instant.now());
            }
        }
        return view(question, number(question));
    }

    @Override
    @Transactional
    public void delete(String questionId) {
        Question question = require(questionId);
        Lesson lesson = access.lessonForLecturer(question.getLessonId());
        if (published(lesson) && !LearningMetrics.CREATE.equals(question.getPendingAction())) {
            question.setPendingAction("DELETE");
            return;
        }
        questionDao.remove(question);
        int n = 0;
        for (Question q : questionDao.findByLesson(lesson.getId())) {
            if (q.getPhase().equals(question.getPhase())) {
                q.setPosition(++n);
            }
        }
        lesson.setUpdatedAt(Instant.now());
    }

    @Override
    @Transactional
    public PhaseSettings schedule(String lessonId, ScheduleRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        if (request.openAt() != null && request.closeAt() != null && !request.closeAt().isAfter(request.openAt())) {
            throw new BusinessRuleException("Giờ đóng phải sau giờ mở.");
        }
        boolean published = AccessPolicy.PUBLISHED.equals(lesson.getStatus());
        if (LearningMetrics.PRE.equals(request.phase())) {
            if (published) {
                PendingSchedule current = pendingSchedule(lesson);
                savePendingSchedule(lesson, new PendingSchedule(true, request.openAt(), request.closeAt(),
                        current.hasPost(), current.postOpenAt(), current.postCloseAt(), current.postTitle(),
                        current.postDurationMinutes()));
                return new PhaseSettings(LearningMetrics.PRE, request.openAt(), request.closeAt(), null, null);
            }
            lesson.setPreOpenAt(request.openAt());
            lesson.setPreCloseAt(request.closeAt());
        } else if (LearningMetrics.POST.equals(request.phase())) {
            if (request.durationMinutes() != null && (request.durationMinutes() < 1 || request.durationMinutes() > 300)) {
                throw new BusinessRuleException("Thời lượng làm bài từ 1 đến 300 phút.");
            }
            if (published) {
                PendingSchedule current = pendingSchedule(lesson);
                String title = request.title() != null
                        ? (request.title().isBlank() ? null : request.title().trim())
                        : current.postTitle();
                Integer duration = request.durationMinutes() != null ? request.durationMinutes() : current.postDurationMinutes();
                savePendingSchedule(lesson, new PendingSchedule(current.hasPre(), current.preOpenAt(), current.preCloseAt(),
                        true, request.openAt(), request.closeAt(), title, duration));
                return new PhaseSettings(LearningMetrics.POST, request.openAt(), request.closeAt(), title, duration);
            }
            lesson.setPostOpenAt(request.openAt());
            lesson.setPostCloseAt(request.closeAt());
            if (request.title() != null) {
                lesson.setPostTitle(request.title().isBlank() ? null : request.title().trim());
            }
            if (request.durationMinutes() != null) {
                lesson.setPostDurationMinutes(request.durationMinutes());
            }
        } else {
            throw new BusinessRuleException("Nhóm câu hỏi phải là Trước giờ học hoặc Sau giờ học.");
        }
        return LearningMetrics.PRE.equals(request.phase())
                ? new PhaseSettings(LearningMetrics.PRE, lesson.getPreOpenAt(), lesson.getPreCloseAt(), null, null)
                : new PhaseSettings(LearningMetrics.POST, lesson.getPostOpenAt(), lesson.getPostCloseAt(),
                        lesson.getPostTitle(), metrics.durationOf(lesson));
    }

    private PendingSchedule pendingSchedule(Lesson lesson) {
        if (lesson.getPendingScheduleJson() == null) {
            return new PendingSchedule(false, null, null, false, null, null, null, null);
        }
        try {
            return mapper.readValue(lesson.getPendingScheduleJson(), PendingSchedule.class);
        } catch (Exception e) {
            return new PendingSchedule(false, null, null, false, null, null, null, null);
        }
    }

    private void savePendingSchedule(Lesson lesson, PendingSchedule schedule) {
        try {
            lesson.setPendingScheduleJson(mapper.writeValueAsString(schedule));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionView> suggest(String lessonId, AiSuggestRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        if (!List.of("MCQ", "FILL", "ESSAY").contains(request.type())) {
            throw new BusinessRuleException("Loại câu hỏi không hợp lệ.");
        }
        List<String> pages = storage.pageTexts(lesson.getSlidePath());
        List<QuestionView> views = new ArrayList<>();
        int n = 0;
        for (QuestionGenerator.Suggestion s : generator.suggest(lesson.getTitle(), pages, request.type(), request.count())) {
            views.add(new QuestionView(null, request.phase(), ++n, s.type(), s.content(), s.options(), s.correctIndex(),
                    s.blanks(), s.sampleAnswer(), s.explanation(), "ESSAY".equals(s.type()) ? 4 : 3, null, true));
        }
        return views;
    }

    private Question require(String id) {
        return questionDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi."));
    }

    private static boolean published(Lesson lesson) {
        return AccessPolicy.PUBLISHED.equals(lesson.getStatus());
    }

    private int number(Question question) {
        int n = 0;
        for (Question q : questionDao.findByLesson(question.getLessonId())) {
            if (q.getPhase().equals(question.getPhase())) {
                n++;
                if (q.getId().equals(question.getId())) {
                    return n;
                }
            }
        }
        return n;
    }

    /** The lecturer sees the edited version (nhãn "Đã sửa") while students still see the published one. */
    private QuestionView view(Question q, int number) {
        QuestionRequest shown = QuestionRules.toRequest(q);
        if ("UPDATE".equals(q.getPendingAction()) && q.getPendingJson() != null) {
            try {
                shown = mapper.readValue(q.getPendingJson(), QuestionRequest.class);
            } catch (JsonProcessingException e) {
                log.warn("Unreadable pending edit on question {}", q.getId());
            }
        }
        return new QuestionView(q.getId(), q.getPhase(), number, shown.type(), shown.content(), shown.options(),
                shown.correctIndex(), shown.blanks(), shown.sampleAnswer(), shown.explanation(), shown.points(),
                q.getPendingAction(), false);
    }

    private String json(QuestionRequest request) {
        try {
            return mapper.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
