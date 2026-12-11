package vn.edu.vju.lms.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.ILessonProgressDao;
import vn.edu.vju.lms.dao.ILessonReviewDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.dao.ISlidePageDescriptionDao;
import vn.edu.vju.lms.dao.IVideoChapterDao;
import vn.edu.vju.lms.dao.IVideoWatchDao;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonProgress;
import vn.edu.vju.lms.entity.LessonReview;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.entity.SlidePageDescription;
import vn.edu.vju.lms.entity.VideoChapter;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AssessmentGrader;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.FileStorageService;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.LessonService;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.service.QuestionRules;
import vn.edu.vju.lms.service.ReferenceViews;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonDetail;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonItem;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonStudentRow;
import vn.edu.vju.lms.wrapper.LessonWrappers.LinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingChange;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingChanges;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideInfo;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlidePageDescView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionView;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;

@Service
public class LessonServiceImpl implements LessonService {

    private static final Logger log = LoggerFactory.getLogger(LessonServiceImpl.class);
    private static final String DRAFT = "DRAFT";
    private static final String UPDATE = "UPDATE";
    private static final String DELETE = "DELETE";

    private final ILessonDao lessonDao;
    private final IReferenceItemDao referenceDao;
    private final IQuestionDao questionDao;
    private final ILessonProgressDao progressDao;
    private final IAttemptDao attemptDao;
    private final IMaterialFeedbackDao feedbackDao;
    private final ILessonReviewDao reviewDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final FileStorageService storage;
    private final LearningMetrics metrics;
    private final AssessmentGrader grader;
    private final NotificationService notifications;
    private final ObjectMapper mapper;
    private final ReferenceViews views;
    private final IVideoWatchDao watchDao;
    private final ISlidePageDescriptionDao slideDescDao;
    private final IVideoChapterDao videoChapterDao;
    private final vn.edu.vju.lms.ai.DescriptionGenerator descriptionGenerator;

    public LessonServiceImpl(ILessonDao lessonDao, IReferenceItemDao referenceDao, IQuestionDao questionDao,
            ILessonProgressDao progressDao, IAttemptDao attemptDao, IMaterialFeedbackDao feedbackDao,
            ILessonReviewDao reviewDao, AccessPolicy access, CourseCards cards, FileStorageService storage,
            LearningMetrics metrics, AssessmentGrader grader, NotificationService notifications, ObjectMapper mapper,
            ReferenceViews views, IVideoWatchDao watchDao, ISlidePageDescriptionDao slideDescDao,
            IVideoChapterDao videoChapterDao, vn.edu.vju.lms.ai.DescriptionGenerator descriptionGenerator) {
        this.views = views;
        this.watchDao = watchDao;
        this.slideDescDao = slideDescDao;
        this.videoChapterDao = videoChapterDao;
        this.descriptionGenerator = descriptionGenerator;
        this.lessonDao = lessonDao;
        this.referenceDao = referenceDao;
        this.questionDao = questionDao;
        this.progressDao = progressDao;
        this.attemptDao = attemptDao;
        this.feedbackDao = feedbackDao;
        this.reviewDao = reviewDao;
        this.access = access;
        this.cards = cards;
        this.storage = storage;
        this.metrics = metrics;
        this.grader = grader;
        this.notifications = notifications;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonItem> lessons(String courseId) {
        access.requireStaff(courseId);
        return lessonDao.findByCourse(courseId).stream().map(this::item).toList();
    }

    @Override
    @Transactional
    public LessonItem create(String courseId, String title) {
        access.requireLecturer(courseId);
        int position = lessonDao.findByCourse(courseId).stream().mapToInt(Lesson::getPosition).max().orElse(0) + 1;
        Lesson lesson = new Lesson();
        lesson.setId(UUID.randomUUID().toString());
        lesson.setCourseId(courseId);
        lesson.setTitle(title.trim());
        lesson.setPosition(position);
        lesson.setStatus(DRAFT);
        lesson.setCreatedAt(Instant.now());
        lesson.setUpdatedAt(Instant.now());
        lesson.setPostDurationMinutes(LearningMetrics.DEFAULT_DURATION);
        lessonDao.persist(lesson);
        log.info("Lesson '{}' created in {}", lesson.getTitle(), courseId);
        return item(lesson);
    }

    @Override
    @Transactional
    public LessonItem rename(String lessonId, String title) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        lesson.setTitle(title.trim());
        lesson.setUpdatedAt(Instant.now());
        return item(lesson);
    }

    @Override
    @Transactional
    public List<LessonItem> reorder(String courseId, List<String> lessonIds) {
        access.requireLecturer(courseId);
        Map<String, Lesson> lessons = lessonDao.findByCourse(courseId).stream()
                .collect(Collectors.toMap(Lesson::getId, l -> l));
        if (!lessons.keySet().equals(Set.copyOf(lessonIds))) {
            throw new BusinessRuleException("Danh sách bài học không khớp với khóa học.");
        }
        for (int i = 0; i < lessonIds.size(); i++) {
            lessons.get(lessonIds.get(i)).setPosition(i + 1);
        }
        return lessonIds.stream().map(lessons::get).map(this::item).toList();
    }

    @Override
    @Transactional
    public LessonDetail detail(String lessonId) {
        Lesson lesson = access.lessonForStaff(lessonId);
        Course course = access.course(lesson.getCourseId());
        UserPrincipal user = UserPrincipal.current();
        if (user.id().equals(course.getLeaderId()) && !user.id().equals(course.getLecturerId())) {
            markReviewed(lesson.getId(), user.id());
        }
        return detail(lesson, course);
    }

    /** Opening a lesson in "Chuẩn hoá học liệu" counts as reviewing it (Đã rà soát 8/12 bài). */
    private void markReviewed(String lessonId, String leaderId) {
        LessonReview review = reviewDao.findByLeader(leaderId).stream()
                .filter(r -> r.getLessonId().equals(lessonId)).findFirst().orElseGet(() -> {
                    LessonReview created = new LessonReview();
                    created.setId(UUID.randomUUID().toString());
                    created.setLessonId(lessonId);
                    created.setLeaderId(leaderId);
                    return reviewDao.persist(created);
                });
        review.setReviewedAt(Instant.now());
    }

    @Override
    @Transactional
    public LessonDetail uploadSlide(String lessonId, MultipartFile file) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        String ext = FileStorageService.extension(file.getOriginalFilename());
        if (!List.of("pdf", "pptx").contains(ext)) {
            throw new BusinessRuleException("Chỉ nhận tệp PDF hoặc PPTX (tối đa 50 MB).");
        }
        FileStorageService.Stored stored = storage.store(file, "lessons/" + lessonId + "/slides");
        int pages = storage.countPages(stored.path());
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus())) {
            storage.delete(lesson.getPendingSlidePath());
            lesson.setPendingSlideFileName(stored.fileName());
            lesson.setPendingSlidePath(stored.path());
            lesson.setPendingSlidePages(pages);
            lesson.setPendingSlideSize(stored.size());
        } else {
            storage.delete(lesson.getSlidePath());
            lesson.setSlideFileName(stored.fileName());
            lesson.setSlidePath(stored.path());
            lesson.setSlidePages(pages);
            lesson.setSlideSize(stored.size());
            lesson.setUpdatedAt(Instant.now());
        }
        log.info("Slide {} ({} pages) uploaded to lesson {}", stored.fileName(), pages, lessonId);
        return detail(lesson, access.course(lesson.getCourseId()));
    }

    @Override
    @Transactional
    public ReferenceView addFile(String lessonId, MultipartFile file) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        FileStorageService.Stored stored = storage.store(file, "lessons/" + lessonId + "/references");
        ReferenceItem ref = newReference(lesson, "FILE", stored.fileName());
        ref.setFileName(stored.fileName());
        ref.setFilePath(stored.path());
        ref.setFileSize(stored.size());
        ref.setMime(stored.mime());
        referenceDao.persist(ref);
        return views.forStaff(ref);
    }

    @Override
    @Transactional
    public ReferenceView addLink(String lessonId, LinkRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        String url = request.url().trim();
        if (!url.toLowerCase(Locale.ROOT).matches("^https?://.+")) {
            throw new BusinessRuleException("Liên kết phải bắt đầu bằng http:// hoặc https://");
        }
        ReferenceItem ref = newReference(lesson, "LINK", request.title().trim());
        ref.setUrl(url);
        referenceDao.persist(ref);
        return views.forStaff(ref);
    }

    /** A new reference of the lesson; on a published lesson it waits for "Cập nhật" (pending CREATE). */
    public static ReferenceItem newReference(Lesson lesson, String kind, String title) {
        ReferenceItem ref = new ReferenceItem();
        ref.setCreatedBy(UserPrincipal.current().id());
        ref.setId(UUID.randomUUID().toString());
        ref.setLessonId(lesson.getId());
        ref.setKind(kind);
        ref.setTitle(title);
        ref.setCreatedAt(Instant.now());
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus())) {
            ref.setPendingAction(LearningMetrics.CREATE);
        } else {
            lesson.setUpdatedAt(Instant.now());
        }
        return ref;
    }

    @Override
    @Transactional
    public void deleteReference(String referenceId) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        Lesson lesson = access.lessonForLecturer(ref.getLessonId());
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus()) && !LearningMetrics.CREATE.equals(ref.getPendingAction())) {
            ref.setPendingAction(DELETE);
            return;
        }
        removeReference(ref);
    }

    /** Deletes the reference with its file and, for a video, every student's watch position. */
    private void removeReference(ReferenceItem ref) {
        storage.delete(ref.getFilePath());
        if (ReferenceViews.isVideo(ref)) {
            watchDao.deleteByReference(ref.getId());
        }
        referenceDao.remove(ref);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonStudentRow> students(String lessonId) {
        Lesson lesson = access.lessonForStaff(lessonId);
        int pages = lesson.getSlidePages() == null ? 0 : lesson.getSlidePages();
        List<Question> pre = metrics.liveQuestions(lessonId, LearningMetrics.PRE);
        Map<String, LessonProgress> progress = progressDao.findByLesson(lessonId).stream()
                .collect(Collectors.toMap(LessonProgress::getStudentId, p -> p, (a, b) -> a));
        Map<String, Attempt> preAttempts = attemptDao.findByLesson(lessonId).stream()
                .filter(a -> LearningMetrics.PRE.equals(a.getPhase()))
                .collect(Collectors.toMap(Attempt::getStudentId, a -> a, (a, b) -> a));
        List<String> students = cards.studentIds(lesson.getCourseId());
        Map<String, String> names = cards.names(students);
        return students.stream().map(id -> {
            LessonProgress p = progress.get(id);
            Attempt attempt = preAttempts.get(id);
            int answered = attempt == null ? 0 : (int) pre.stream()
                    .filter(q -> attempt.getAnswers().getOrDefault(q.getId(), List.of()).stream().anyMatch(s -> !s.isBlank()))
                    .count();
            return new LessonStudentRow(id, names.getOrDefault(id, id), p == null ? 0 : Math.min(p.getSlidePage(), pages),
                    pages, answered, pre.size(), attempt != null && attempt.getSubmittedAt() != null,
                    p == null ? null : p.getLastAccessAt());
        }).sorted(Comparator.comparing(LessonStudentRow::lastAccessAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    @Transactional
    public LessonDetail publish(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus())) {
            throw new BusinessRuleException("Bài học đã được công bố.");
        }
        if (!metrics.hasSlide(lesson)) {
            throw new BusinessRuleException("Cần có slide trước khi công bố bài.");
        }
        Course course = access.course(lesson.getCourseId());
        lesson.setStatus(AccessPolicy.PUBLISHED);
        lesson.setPublishedAt(Instant.now());
        lesson.setUpdatedAt(Instant.now());
        notifications.notifyAll(cards.studentIds(course.getId()), NotificationService.COURSE,
                "Bài học mới \"" + lesson.getTitle() + "\" đã được công bố trong khóa học " + course.getCode() + ".",
                "/sinh-vien/khoa-hoc/" + course.getId() + "?bai=" + lesson.getId());
        log.info("Lesson {} published", lessonId);
        return detail(lesson, course);
    }

    @Override
    @Transactional(readOnly = true)
    public PendingChanges pendingChanges(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        List<PendingChange> changes = new ArrayList<>();
        if (lesson.getPendingSlidePath() != null) {
            changes.add(new PendingChange("SLIDE", UPDATE, "Slide · Đã thay",
                    "Thay bằng " + lesson.getPendingSlideFileName() + " (" + lesson.getPendingSlidePages() + " trang)"));
        }
        for (ReferenceItem ref : referenceDao.findByLesson(lessonId)) {
            if (ref.getPendingAction() != null) {
                changes.add(new PendingChange("REFERENCE", ref.getPendingAction(),
                        (ReferenceViews.isVideo(ref) ? "Video · " : "Tài liệu · ")
                                + (DELETE.equals(ref.getPendingAction()) ? "Sẽ xóa" : "Mới"), ref.getTitle()));
            }
        }
        List<Attempt> submitted = attemptDao.findByLesson(lessonId).stream().filter(a -> a.getSubmittedAt() != null).toList();
        Set<String> regrade = new java.util.HashSet<>();
        Map<String, Integer> numbers = numbers(lessonId);
        for (Question q : questionDao.findByLesson(lessonId)) {
            if (q.getPendingAction() == null) {
                continue;
            }
            String label = "Câu " + numbers.getOrDefault(q.getId(), 0) + " · "
                    + switch (q.getPendingAction()) { case "CREATE" -> "Mới"; case "UPDATE" -> "Đã sửa"; default -> "Sẽ xóa"; };
            String detail = q.getContent();
            if (!LearningMetrics.CREATE.equals(q.getPendingAction())) {
                List<Attempt> touched = submitted.stream().filter(a -> a.getAnswers().containsKey(q.getId())).toList();
                touched.forEach(a -> regrade.add(a.getId()));
                long students = touched.stream().map(Attempt::getStudentId).distinct().count();
                String what = UPDATE.equals(q.getPendingAction()) ? QuestionRules.describe(q, pending(q)) : "xóa câu hỏi";
                detail = what + (students > 0 ? ", " + students + " sinh viên đã làm câu này sẽ được chấm lại" : "");
            }
            changes.add(new PendingChange("QUESTION", q.getPendingAction(), label, detail));
        }
        if (lesson.getPendingSlideDescriptionJson() != null) {
            changes.add(new PendingChange("SLIDE_DESC", UPDATE, "Mô tả slide · Đã sửa",
                    "Tóm tắt và mô tả từng trang slide sẽ được cập nhật cho sinh viên."));
        }
        if (lesson.getPendingScheduleJson() != null) {
            changes.add(new PendingChange("SCHEDULE", UPDATE, "Lịch câu hỏi · Đã sửa",
                    "Thời gian mở/đóng câu hỏi trước và sau giờ học sẽ được áp dụng."));
        }
        int openFeedback = (int) feedbackDao.findByLesson(lessonId).stream().filter(f -> "OPEN".equals(f.getStatus())).count();
        return new PendingChanges(changes, cards.studentIds(lesson.getCourseId()).size(), regrade.size(), openFeedback);
    }

    @Override
    @Transactional
    public LessonDetail applyChanges(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        if (pendingCount(lesson) == 0) {
            throw new BusinessRuleException("Không có thay đổi nào để cập nhật.");
        }
        if (lesson.getPendingSlidePath() != null) {
            storage.delete(lesson.getSlidePath());
            lesson.setSlidePath(lesson.getPendingSlidePath());
            lesson.setSlideFileName(lesson.getPendingSlideFileName());
            lesson.setSlidePages(lesson.getPendingSlidePages());
            lesson.setSlideSize(lesson.getPendingSlideSize());
            clearPendingSlide(lesson);
        }
        for (ReferenceItem ref : referenceDao.findByLesson(lessonId)) {
            if (DELETE.equals(ref.getPendingAction())) {
                removeReference(ref);
            } else {
                ref.setPendingAction(null);
            }
        }
        for (Question q : questionDao.findByLesson(lessonId)) {
            if (DELETE.equals(q.getPendingAction())) {
                questionDao.remove(q);
                continue;
            }
            if (UPDATE.equals(q.getPendingAction())) {
                QuestionRules.apply(q, pending(q));
            }
            q.setPendingAction(null);
            q.setPendingJson(null);
        }
        var pendingDesc = pendingSlideDesc(lesson);
        if (pendingDesc.isPresent()) {
            lesson.setSlideDescription(pendingDesc.get().slideDescription());
            slideDescDao.deleteByLesson(lesson.getId());
            for (var p : pendingDesc.get().pages()) {
                SlidePageDescription desc = new SlidePageDescription();
                desc.setId(UUID.randomUUID().toString());
                desc.setLessonId(lesson.getId());
                desc.setPage(p.page());
                desc.setTitle(p.title());
                desc.setContent(p.content());
                desc.setExample(p.example());
                slideDescDao.persist(desc);
            }
            lesson.setPendingSlideDescriptionJson(null);
        }
        if (lesson.getPendingScheduleJson() != null) {
            try {
                var sched = mapper.readValue(lesson.getPendingScheduleJson(),
                        vn.edu.vju.lms.wrapper.LessonWrappers.PendingSchedule.class);
                if (sched.hasPre()) {
                    lesson.setPreOpenAt(sched.preOpenAt());
                    lesson.setPreCloseAt(sched.preCloseAt());
                }
                if (sched.hasPost()) {
                    lesson.setPostOpenAt(sched.postOpenAt());
                    lesson.setPostCloseAt(sched.postCloseAt());
                    lesson.setPostTitle(sched.postTitle());
                    lesson.setPostDurationMinutes(sched.postDurationMinutes());
                }
            } catch (Exception e) {
                log.warn("Could not apply pending schedule for lesson {}: {}", lessonId, e.getMessage());
            }
            lesson.setPendingScheduleJson(null);
        }
        renumber(lessonId);
        regrade(lessonId);
        lesson.setUpdatedAt(Instant.now());
        Course course = access.course(lesson.getCourseId());
        notifications.notifyAll(cards.studentIds(course.getId()), NotificationService.COURSE,
                "Bài \"" + lesson.getTitle() + "\" trong khóa học " + course.getCode() + " vừa được cập nhật.",
                "/sinh-vien/khoa-hoc/" + course.getId() + "?bai=" + lesson.getId());
        log.info("Pending changes applied to lesson {}", lessonId);
        return detail(lesson, course);
    }

    @Override
    @Transactional
    public LessonDetail discardChanges(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        storage.delete(lesson.getPendingSlidePath());
        clearPendingSlide(lesson);
        for (ReferenceItem ref : referenceDao.findByLesson(lessonId)) {
            if (LearningMetrics.CREATE.equals(ref.getPendingAction())) {
                removeReference(ref);
            } else {
                ref.setPendingAction(null);
            }
        }
        for (Question q : questionDao.findByLesson(lessonId)) {
            if (LearningMetrics.CREATE.equals(q.getPendingAction())) {
                questionDao.remove(q);
            } else {
                q.setPendingAction(null);
                q.setPendingJson(null);
            }
        }
        lesson.setPendingSlideDescriptionJson(null);
        lesson.setPendingScheduleJson(null);
        return detail(lesson, access.course(lesson.getCourseId()));
    }

    @Override
    @Transactional(readOnly = true)
    public FileDownload slideFile(String lessonId, boolean pending) {
        Lesson lesson = readable(lessonId);
        boolean staff = !UserPrincipal.current().is(Role.STUDENT);
        String path = pending && staff && lesson.getPendingSlidePath() != null ? lesson.getPendingSlidePath() : lesson.getSlidePath();
        String name = pending && staff && lesson.getPendingSlidePath() != null ? lesson.getPendingSlideFileName() : lesson.getSlideFileName();
        if (path == null) {
            throw new ResourceNotFoundException("Chưa có slide cho bài này.");
        }
        return new FileDownload(storage.load(path), name, mime(name));
    }

    @Override
    @Transactional(readOnly = true)
    public FileDownload referenceFile(String referenceId) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        readable(ref.getLessonId());
        if (UserPrincipal.current().is(Role.STUDENT) && LearningMetrics.CREATE.equals(ref.getPendingAction())) {
            throw new ResourceNotFoundException("Không tìm thấy tài liệu.");
        }
        if (!"FILE".equals(ref.getKind())) {
            throw new BusinessRuleException(ReferenceViews.isVideo(ref) ? "Video được phát trong trang bài học."
                    : "Tài liệu này là liên kết ngoài.");
        }
        return new FileDownload(storage.load(ref.getFilePath()), ref.getFileName(), ref.getMime());
    }

    private Lesson readable(String lessonId) {
        return UserPrincipal.current().is(Role.STUDENT) ? access.lessonForStudent(lessonId) : access.lessonForStaff(lessonId);
    }

    private static String mime(String name) {
        return "pdf".equals(FileStorageService.extension(name)) ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.presentationml.presentation";
    }

    private void clearPendingSlide(Lesson lesson) {
        lesson.setPendingSlidePath(null);
        lesson.setPendingSlideFileName(null);
        lesson.setPendingSlidePages(null);
        lesson.setPendingSlideSize(null);
    }

    private QuestionRequest pending(Question q) {
        try {
            return mapper.readValue(q.getPendingJson(), QuestionRequest.class);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            return QuestionRules.toRequest(q);
        }
    }

    /** Question numbers per group (Câu 1, Câu 2…) in the order the lecturer sees them. */
    private Map<String, Integer> numbers(String lessonId) {
        Map<String, Integer> numbers = new HashMap<>();
        for (String phase : List.of(LearningMetrics.PRE, LearningMetrics.POST)) {
            int n = 0;
            for (Question q : questionDao.findByLesson(lessonId)) {
                if (phase.equals(q.getPhase())) {
                    numbers.put(q.getId(), ++n);
                }
            }
        }
        return numbers;
    }

    private void renumber(String lessonId) {
        for (String phase : List.of(LearningMetrics.PRE, LearningMetrics.POST)) {
            int n = 0;
            for (Question q : questionDao.findByLesson(lessonId)) {
                if (phase.equals(q.getPhase())) {
                    q.setPosition(++n);
                }
            }
        }
    }

    /** "… sinh viên đã làm câu này sẽ được chấm lại": every submitted attempt is graded again with the new key. */
    private void regrade(String lessonId) {
        for (Attempt attempt : attemptDao.findByLesson(lessonId)) {
            if (attempt.getSubmittedAt() != null) {
                grader.gradeAttempt(attempt, metrics.liveQuestions(lessonId, attempt.getPhase()));
            }
        }
    }

    private int pendingCount(Lesson lesson) {
        int count = lesson.getPendingSlidePath() == null ? 0 : 1;
        count += (int) referenceDao.findByLesson(lesson.getId()).stream().filter(r -> r.getPendingAction() != null).count();
        count += (int) questionDao.findByLesson(lesson.getId()).stream().filter(q -> q.getPendingAction() != null).count();
        count += lesson.getPendingSlideDescriptionJson() == null ? 0 : 1;
        count += lesson.getPendingScheduleJson() == null ? 0 : 1;
        return count;
    }

    private LessonItem item(Lesson lesson) {
        int questions = (int) questionDao.findByLesson(lesson.getId()).stream()
                .filter(q -> !DELETE.equals(q.getPendingAction())).count();
        int refs = (int) referenceDao.findByLesson(lesson.getId()).stream()
                .filter(r -> !DELETE.equals(r.getPendingAction())).count();
        int feedback = (int) feedbackDao.findByLesson(lesson.getId()).stream().filter(f -> "OPEN".equals(f.getStatus())).count();
        return new LessonItem(lesson.getId(), lesson.getTitle(), lesson.getPosition(), lesson.getStatus(),
                metrics.hasSlide(lesson), lesson.getSlidePages(), lesson.getSlideFileName(), lesson.getPublishedAt(),
                lesson.getUpdatedAt(), questions, refs, feedback, pendingCount(lesson));
    }

    private LessonDetail detail(Lesson lesson, Course course) {
        List<String> students = cards.studentIds(course.getId());
        Map<String, Integer> opened = new HashMap<>();
        progressDao.findByLesson(lesson.getId()).forEach(p -> p.getOpenedRefs().forEach(r -> opened.merge(r, 1, Integer::sum)));
        List<ReferenceView> refs = views.forStaff(referenceDao.findByLesson(lesson.getId()), opened, students.size());
        SlideInfo slide = metrics.hasSlide(lesson) ? new SlideInfo(lesson.getSlideFileName(), lesson.getSlidePages(),
                lesson.getSlideSize(), "/api/files/slides/" + lesson.getId(), false,
                LearningMetrics.minutes(lesson.getSlidePages() == null ? 0 : lesson.getSlidePages())) : null;
        SlideInfo pendingSlide = lesson.getPendingSlidePath() == null ? null : new SlideInfo(lesson.getPendingSlideFileName(),
                lesson.getPendingSlidePages(), lesson.getPendingSlideSize(), "/api/files/slides/" + lesson.getId() + "?pending=true",
                true, LearningMetrics.minutes(lesson.getPendingSlidePages() == null ? 0 : lesson.getPendingSlidePages()));
        return new LessonDetail(item(lesson), course.getId(), course.getCode(), course.getName(),
                cards.name(course.getLecturerId()), slide, pendingSlide, refs,
                new PhaseSettings(LearningMetrics.PRE, lesson.getPreOpenAt(), lesson.getPreCloseAt(), null, null),
                new PhaseSettings(LearningMetrics.POST, lesson.getPostOpenAt(), lesson.getPostCloseAt(), lesson.getPostTitle(),
                        metrics.durationOf(lesson)),
                students.size());
    }

    @Override
    @Transactional(readOnly = true)
    public SlideDescriptionView getSlideDescription(String lessonId) {
        Lesson lesson = access.lessonForStaff(lessonId);
        var pending = pendingSlideDesc(lesson);
        if (pending.isPresent()) {
            return new SlideDescriptionView(pending.get().slideDescription(), pending.get().pages());
        }
        List<SlidePageDescView> pages = slideDescDao.findByLesson(lesson.getId()).stream()
                .map(d -> new SlidePageDescView(d.getPage(), d.getTitle(), d.getContent(), d.getExample())).toList();
        return new SlideDescriptionView(lesson.getSlideDescription(), pages);
    }

    @Override
    @Transactional
    public SlideDescriptionView updateSlideDescription(String lessonId, SlideDescriptionRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        List<SlidePageDescView> pages = request.pages() == null ? List.of() : request.pages().stream()
                .map(p -> new SlidePageDescView(p.page(), p.title(), p.content(), p.example())).toList();
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus())) {
            // Published lesson: stage the edit; students keep the live version until "Cập nhật".
            try {
                lesson.setPendingSlideDescriptionJson(
                        mapper.writeValueAsString(new PendingSlideDesc(request.slideDescription(), pages)));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
            return new SlideDescriptionView(request.slideDescription(), pages);
        }
        lesson.setSlideDescription(request.slideDescription());
        slideDescDao.deleteByLesson(lesson.getId());
        for (var p : pages) {
            SlidePageDescription desc = new SlidePageDescription();
            desc.setId(UUID.randomUUID().toString());
            desc.setLessonId(lesson.getId());
            desc.setPage(p.page());
            desc.setTitle(p.title());
            desc.setContent(p.content());
            desc.setExample(p.example());
            slideDescDao.persist(desc);
        }
        return getSlideDescription(lessonId);
    }

    /** A staged (not-yet-applied) slide description for a published lesson. */
    private record PendingSlideDesc(String slideDescription, List<SlidePageDescView> pages) {
    }

    private java.util.Optional<PendingSlideDesc> pendingSlideDesc(Lesson lesson) {
        if (lesson.getPendingSlideDescriptionJson() == null) {
            return java.util.Optional.empty();
        }
        try {
            return java.util.Optional.of(mapper.readValue(lesson.getPendingSlideDescriptionJson(), PendingSlideDesc.class));
        } catch (Exception e) {
            return java.util.Optional.empty();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SlideDescriptionView generateSlideDescription(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        List<String> pageTexts = storage.pageTexts(lesson.getSlidePath());
        if (pageTexts.isEmpty()) {
            throw new BusinessRuleException("Bài chưa có slide PDF để tạo mô tả.");
        }
        var generated = descriptionGenerator.generate(lesson.getTitle(), pageTexts)
                .orElseThrow(() -> new BusinessRuleException("Không thể tạo mô tả bằng AI. Hãy kiểm tra cấu hình AI hoặc thử lại sau."));
        List<SlidePageDescView> pages = generated.pages().stream()
                .map(p -> new SlidePageDescView(p.page(), p.title(), p.content(), p.example()))
                .toList();
        return new SlideDescriptionView(generated.summary(), pages);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VideoChapterView> getVideoChapters(String referenceId) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        access.lessonForStaff(ref.getLessonId());
        return videoChapterDao.findByReference(referenceId).stream()
                .map(c -> new VideoChapterView(c.getId(), c.getStartSeconds(), c.getTitle(), c.getContent(), c.getExample())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VideoDescriptionView getVideoDescription(String referenceId) {
        ReferenceItem ref = videoRef(referenceId);
        access.lessonForStaff(ref.getLessonId());
        return new VideoDescriptionView(ref.getDescription(), ref.getDurationSeconds(), getVideoChapters(referenceId));
    }

    @Override
    @Transactional
    public VideoDescriptionView updateVideoDescription(String referenceId, VideoDescriptionRequest request) {
        ReferenceItem ref = videoRef(referenceId);
        access.lessonForLecturer(ref.getLessonId());
        ref.setDescription(request.summary() == null || request.summary().isBlank() ? null : request.summary().trim());
        referenceDao.merge(ref);
        updateVideoChapters(referenceId, request.chapters());
        return getVideoDescription(referenceId);
    }

    @Override
    @Transactional(readOnly = true)
    public VideoDescriptionView generateVideoDescription(String referenceId) {
        ReferenceItem ref = videoRef(referenceId);
        Lesson lesson = access.lessonForLecturer(ref.getLessonId());
        int duration = ref.getDurationSeconds() == null ? 0 : ref.getDurationSeconds();
        if (duration <= 0) {
            throw new BusinessRuleException("Video chưa có thời lượng, chưa thể chia phần để tạo mô tả.");
        }
        List<String> pageTexts = lesson.getSlidePath() == null ? List.of() : storage.pageTexts(lesson.getSlidePath());
        int parts = Math.max(1, Math.min(6, Math.min(pageTexts.isEmpty() ? 4 : pageTexts.size(), duration / 60)));
        var generated = descriptionGenerator.generateVideo(lesson.getTitle(), ref.getTitle(), ref.getDescription(), duration, pageTexts, parts)
                .orElseThrow(() -> new BusinessRuleException("Không thể tạo mô tả bằng AI. Hãy kiểm tra cấu hình AI hoặc thử lại sau."));
        List<VideoChapterView> chapters = generated.parts().stream()
                .map(p -> new VideoChapterView(null, Math.max(0, Math.min(duration - 1, p.startSeconds())), p.title(), p.content(), p.example()))
                .toList();
        return new VideoDescriptionView(generated.summary(), duration, chapters);
    }

    private ReferenceItem videoRef(String referenceId) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        if (!"VIDEO".equals(ref.getKind())) {
            throw new BusinessRuleException("Tài liệu này không phải video.");
        }
        return ref;
    }

    @Override
    @Transactional
    public List<VideoChapterView> updateVideoChapters(String referenceId, List<VideoChapterRequest> chapters) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        access.lessonForLecturer(ref.getLessonId());
        videoChapterDao.deleteByReference(referenceId);
        if (chapters != null) {
            for (var ch : chapters) {
                VideoChapter vc = new VideoChapter();
                vc.setId(UUID.randomUUID().toString());
                vc.setReferenceId(referenceId);
                vc.setStartSeconds(ch.startSeconds());
                vc.setTitle(ch.title());
                vc.setContent(ch.content());
                vc.setExample(ch.example());
                videoChapterDao.persist(vc);
            }
        }
        return getVideoChapters(referenceId);
    }
}
