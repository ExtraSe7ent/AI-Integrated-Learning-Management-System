package vn.edu.vju.lms.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAppealDao;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.ILiveParticipantDao;
import vn.edu.vju.lms.dao.ILiveSessionDao;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.dao.ISlidePageDescriptionDao;
import vn.edu.vju.lms.dao.IVideoChapterDao;
import vn.edu.vju.lms.dao.IVideoWatchDao;
import vn.edu.vju.lms.entity.Appeal;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Enrollment;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonProgress;
import vn.edu.vju.lms.entity.LiveParticipant;
import vn.edu.vju.lms.entity.LiveSession;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.entity.SlidePageDescription;
import vn.edu.vju.lms.entity.VideoChapter;
import vn.edu.vju.lms.entity.VideoWatch;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.ReferenceViews;
import vn.edu.vju.lms.service.StudyService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideInfo;
import vn.edu.vju.lms.wrapper.LessonWrappers.WatchInfo;
import vn.edu.vju.lms.wrapper.StudyWrappers.Activity;
import vn.edu.vju.lms.wrapper.StudyWrappers.AppealItem;
import vn.edu.vju.lms.wrapper.StudyWrappers.AssignmentRow;
import vn.edu.vju.lms.wrapper.StudyWrappers.ContinueCard;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOption;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOutline;
import vn.edu.vju.lms.wrapper.StudyWrappers.OutlineLesson;
import vn.edu.vju.lms.wrapper.StudyWrappers.ProgressResult;
import vn.edu.vju.lms.wrapper.StudyWrappers.ResultsView;
import vn.edu.vju.lms.wrapper.StudyWrappers.SelfStudyRow;
import vn.edu.vju.lms.wrapper.StudyWrappers.TrendPoint;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentLesson;
import vn.edu.vju.lms.wrapper.StudyWrappers.SlidePageDesc;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentOverview;
import vn.edu.vju.lms.wrapper.StudyWrappers.TaskItem;
import vn.edu.vju.lms.wrapper.StudyWrappers.VideoChapterDesc;
import vn.edu.vju.lms.wrapper.StudyWrappers.VideoProgressRequest;

@Service
public class StudyServiceImpl implements StudyService {

    private static final String PREVIEW_STUDENT = "__preview__";

    private final ICourseDao courseDao;
    private final IEnrollmentDao enrollmentDao;
    private final IReferenceItemDao referenceDao;
    private final ILiveSessionDao liveSessionDao;
    private final ILiveParticipantDao participantDao;
    private final IAppealDao appealDao;
    private final IQuestionDao questionDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final LearningMetrics metrics;
    private final ReferenceViews views;
    private final IVideoWatchDao watchDao;
    private final ISlidePageDescriptionDao slideDescDao;
    private final IVideoChapterDao videoChapterDao;

    public StudyServiceImpl(ICourseDao courseDao, IEnrollmentDao enrollmentDao,
            IReferenceItemDao referenceDao, ILiveSessionDao liveSessionDao, ILiveParticipantDao participantDao,
            IAppealDao appealDao, IQuestionDao questionDao,
            AccessPolicy access, CourseCards cards, LearningMetrics metrics, ReferenceViews views, IVideoWatchDao watchDao,
            ISlidePageDescriptionDao slideDescDao, IVideoChapterDao videoChapterDao) {
        this.views = views;
        this.watchDao = watchDao;
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.referenceDao = referenceDao;
        this.liveSessionDao = liveSessionDao;
        this.participantDao = participantDao;
        this.appealDao = appealDao;
        this.questionDao = questionDao;
        this.access = access;
        this.cards = cards;
        this.metrics = metrics;
        this.slideDescDao = slideDescDao;
        this.videoChapterDao = videoChapterDao;
    }

    private List<Course> myCourses(String studentId) {
        return courseDao.findByIds(enrollmentDao.findByStudent(studentId).stream().map(Enrollment::getCourseId).toList())
                .stream().sorted(Comparator.comparing(Course::getCode)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentOverview overview() {
        String me = UserPrincipal.current().id();
        Instant now = Instant.now();
        List<TaskItem> tasks = new ArrayList<>();
        ContinueCard best = null;
        Instant bestAccess = null;
        for (Course course : myCourses(me)) {
            LearningMetrics.Snapshot data = metrics.snapshot(course.getId());
            Lesson next = cards.continueLesson(data, me).orElse(null);
            if (next != null) {
                Instant access = data.progress(next.getId(), me).map(LessonProgress::getLastAccessAt).orElse(null);
                if (best == null || (access != null && (bestAccess == null || access.isAfter(bestAccess)))) {
                    best = new ContinueCard(course.getId(), course.getCode(), course.getName(), next.getId(),
                            next.getTitle(), data.courseProgress(me));
                    bestAccess = access;
                }
            }
            for (Lesson lesson : data.lessons()) {
                String topic = lesson.getTitle().replaceFirst("^Bài\\s*\\d+\\s*:\\s*", "");
                boolean preOpen = metrics.hasSlide(lesson) && (lesson.getPreOpenAt() == null || !now.isBefore(lesson.getPreOpenAt()))
                        && (lesson.getPreCloseAt() == null || now.isBefore(lesson.getPreCloseAt()));
                if (!data.questions(lesson.getId(), LearningMetrics.PRE).isEmpty() && preOpen && !data.preDone(lesson.getId(), me)) {
                    tasks.add(task(course, lesson, "Bài tập trước lớp: " + topic, LearningMetrics.PRE, lesson.getPreCloseAt(), now));
                }
                boolean postDone = data.official(lesson.getId(), me).map(a -> a.getSubmittedAt() != null).orElse(false);
                if (!data.questions(lesson.getId(), LearningMetrics.POST).isEmpty() && metrics.postOpen(lesson, now)
                        && !metrics.postClosed(lesson, now) && !postDone) {
                    String title = StringUtils.hasText(lesson.getPostTitle()) ? lesson.getPostTitle() : "Bài tập sau lớp: " + topic;
                    tasks.add(task(course, lesson, title, LearningMetrics.POST, lesson.getPostCloseAt(), now));
                }
            }
        }
        tasks.sort(Comparator.comparing(TaskItem::dueAt, Comparator.nullsLast(Comparator.naturalOrder())));

        List<AppealItem> appeals = appealDao.findByStudent(me).stream()
                .sorted(Comparator.comparing(Appeal::getCreatedAt).reversed())
                .map(a -> {
                    String questionLabel = "Câu " + a.getQuestionNumber();
                    Question q = questionDao.findById(a.getQuestionId()).orElse(null);
                    if (q != null && q.getContent() != null) {
                        String content = q.getContent().length() > 60 ? q.getContent().substring(0, 57) + "..." : q.getContent();
                        questionLabel += ": " + content;
                    }
                    Course c2 = courseDao.findById(a.getCourseId()).orElse(null);
                    String courseName = c2 != null ? c2.getName() : "";
                    return new AppealItem(a.getId(), a.getCourseId(), questionLabel, courseName, a.getCreatedAt(), a.getStatus());
                }).toList();

        return new StudentOverview(best, tasks, appeals);
    }

    private static TaskItem task(Course course, Lesson lesson, String title, String phase, Instant due, Instant now) {
        String urgency = "NORMAL";
        if (due != null) {
            Duration left = Duration.between(now, due);
            urgency = left.toHours() < 24 ? "URGENT" : left.toDays() < 3 ? "SOON" : "NORMAL";
        }
        return new TaskItem(lesson.getId(), course.getId(), course.getCode(), course.getName(), title, phase, due, urgency);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseCard> courses(String q, String status, String semester) {
        String me = UserPrincipal.current().id();
        return myCourses(me).stream()
                .filter(c -> TextNormalizer.matches(q, c.getCode(), c.getName()))
                .filter(c -> !StringUtils.hasText(semester) || semester.equals(c.getSemester()))
                .filter(c -> !StringUtils.hasText(status) || "ALL".equals(status) || status.equals(c.getStatus()))
                .map(c -> cards.forStudent(c, me))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CourseOutline outline(String courseId) {
        Course course = access.requireStudent(courseId);
        String me = UserPrincipal.current().id();
        LearningMetrics.Snapshot data = metrics.snapshot(courseId);
        return new CourseOutline(cards.forStudent(course, me), data.courseProgress(me),
                data.lessons().stream().map(l -> outlineLesson(data, l, me)).toList());
    }

    private static OutlineLesson outlineLesson(LearningMetrics.Snapshot data, Lesson lesson, String studentId) {
        List<Activity> activities = data.activities(lesson, studentId);
        return new OutlineLesson(lesson.getId(), lesson.getTitle(), lesson.getPosition(),
                (int) activities.stream().filter(Activity::done).count(), activities.size(), activities);
    }

    @Override
    @Transactional
    public StudentLesson lesson(String lessonId) {
        Lesson lesson = access.lessonForStudent(lessonId);
        String me = UserPrincipal.current().id();
        LessonProgress progress = metrics.progressOrCreate(lesson, me);
        progress.setLastAccessAt(Instant.now());
        return studentLesson(lesson, me, progress, false);
    }

    private StudentLesson studentLesson(Lesson lesson, String studentId, LessonProgress progress, boolean preview) {
        Course course = access.course(lesson.getCourseId());
        List<ReferenceItem> refs = preview ? referenceDao.findByLesson(lesson.getId()).stream()
                .filter(r -> !"DELETE".equals(r.getPendingAction())).toList() : metrics.liveReferences(lesson.getId());
        List<String> opened = progress == null ? List.of() : progress.getOpenedRefs();
        Map<String, VideoWatch> watches = preview ? Map.of() : watchDao.findByLessonAndStudent(lesson.getId(), studentId).stream()
                .collect(Collectors.toMap(VideoWatch::getReferenceId, w -> w, (a, b) -> a));
        List<ReferenceView> allRefs = views.forStudent(refs, opened, watches);
        List<ReferenceView> videos = allRefs.stream().filter(r -> "VIDEO".equals(r.kind())).toList();
        List<ReferenceView> references = allRefs.stream().filter(r -> !"VIDEO".equals(r.kind())).toList();
        boolean pendingSlide = preview && lesson.getPendingSlidePath() != null;
        Integer pages = pendingSlide ? lesson.getPendingSlidePages() : lesson.getSlidePages();
        boolean hasSlide = pendingSlide || metrics.hasSlide(lesson);
        SlideInfo slide = hasSlide ? new SlideInfo(pendingSlide ? lesson.getPendingSlideFileName() : lesson.getSlideFileName(),
                pages, pendingSlide ? lesson.getPendingSlideSize() : lesson.getSlideSize(),
                "/api/files/slides/" + lesson.getId() + (pendingSlide ? "?pending=true" : ""), false,
                LearningMetrics.minutes(pages == null ? 0 : pages)) : null;
        List<SlidePageDesc> slidePages = slideDescDao.findByLesson(lesson.getId()).stream()
                .map(d -> new SlidePageDesc(d.getPage(), d.getTitle(), d.getContent(), d.getExample())).toList();
        List<String> videoRefIds = videos.stream().map(ReferenceView::id).toList();
        List<VideoChapterDesc> videoChapters = videoChapterDao.findByReferences(videoRefIds).stream()
                .map(c -> new VideoChapterDesc(c.getReferenceId(), c.getStartSeconds(), c.getTitle(), c.getContent())).toList();
        return new StudentLesson(lesson.getId(), course.getId(), course.getCode(), course.getName(), lesson.getTitle(),
                preview ? 0 : metrics.courseProgress(course.getId(), studentId), slide,
                progress == null ? 0 : progress.getSlidePage(), progress != null && progress.isSlideDone(), references, videos, preview,
                lesson.getSlideDescription(), slidePages, videoChapters);
    }

    @Override
    @Transactional
    public ProgressResult slideProgress(String lessonId, int page) {
        Lesson lesson = access.lessonForStudent(lessonId);
        String me = UserPrincipal.current().id();
        LessonProgress progress = metrics.progressOrCreate(lesson, me);
        int pages = lesson.getSlidePages() == null ? 0 : lesson.getSlidePages();
        progress.setSlidePage(Math.max(progress.getSlidePage(), Math.min(page, pages)));
        progress.setLastAccessAt(Instant.now());
        boolean just = false;
        if (!progress.isSlideDone() && pages > 0 && progress.getSlidePage() >= pages) {
            progress.setSlideDone(true);
            just = true;
        }
        return new ProgressResult(progress.isSlideDone(), just, metrics.courseProgress(lesson.getCourseId(), me));
    }

    @Override
    @Transactional
    public void openReference(String referenceId) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        Lesson lesson = access.lessonForStudent(ref.getLessonId());
        if (LearningMetrics.CREATE.equals(ref.getPendingAction())) {
            throw new ResourceNotFoundException("Không tìm thấy tài liệu.");
        }
        markOpened(lesson, referenceId);
    }

    private void markOpened(Lesson lesson, String referenceId) {
        LessonProgress progress = metrics.progressOrCreate(lesson, UserPrincipal.current().id());
        if (!progress.getOpenedRefs().contains(referenceId)) {
            List<String> opened = new ArrayList<>(progress.getOpenedRefs());
            opened.add(referenceId);
            progress.setOpenedRefs(opened);
        }
        progress.setLastAccessAt(Instant.now());
    }

    /** Longest duration a player may report for a video that has none yet (24 hours). */
    private static final int MAX_DURATION = 24 * 3600;

    @Override
    @Transactional
    public WatchInfo videoProgress(String referenceId, VideoProgressRequest request) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy video."));
        Lesson lesson = access.lessonForStudent(ref.getLessonId());
        if (!ReferenceViews.isVideo(ref) || !ReferenceViews.playable(ref) || LearningMetrics.CREATE.equals(ref.getPendingAction())) {
            throw new ResourceNotFoundException("Không tìm thấy video.");
        }
        String me = UserPrincipal.current().id();
        Integer duration = ref.getDurationSeconds();
        if (duration == null && request.durationSeconds() != null && request.durationSeconds() > 0
                && request.durationSeconds() <= MAX_DURATION) {
            duration = request.durationSeconds();
            ref.setDurationSeconds(duration);
        }
        VideoWatch watch = watchDao.find(referenceId, me).orElseGet(() -> {
            VideoWatch created = new VideoWatch();
            created.setId(UUID.randomUUID().toString());
            created.setReferenceId(referenceId);
            created.setLessonId(lesson.getId());
            created.setStudentId(me);
            return watchDao.persist(created);
        });
        int position = duration == null ? request.positionSeconds() : Math.min(request.positionSeconds(), duration);
        watch.setPositionSeconds(position);
        watch.setFurthestSeconds(Math.max(watch.getFurthestSeconds(), position));
        if (request.ended() || duration != null && duration > 0 && watch.getFurthestSeconds() >= duration - 1) {
            watch.setCompleted(true);
        }
        watch.setUpdatedAt(Instant.now());
        markOpened(lesson, referenceId);
        return ReferenceViews.watch(ref, watch);
    }

    @Override
    @Transactional(readOnly = true)
    public ResultsView results(String courseId) {
        String me = UserPrincipal.current().id();
        List<Course> courses = myCourses(me);
        if (courses.isEmpty()) {
            return new ResultsView(List.of(), null, null, null, 0, null, null, List.of(), List.of(), List.of());
        }
        String selected = StringUtils.hasText(courseId) ? courseId : courses.get(0).getId();
        access.requireStudent(selected);
        return build(courses, selected, me);
    }

    @Override
    @Transactional(readOnly = true)
    public ResultsView resultsFor(String courseId, String studentId) {
        access.requireStaff(courseId);
        if (!access.enrolled(courseId, studentId)) {
            throw new ForbiddenOperationException("Sinh viên không thuộc khóa học này.");
        }
        return build(List.of(access.course(courseId)), courseId, studentId);
    }

    private ResultsView build(List<Course> courses, String courseId, String studentId) {
        Course course = access.course(courseId);
        LearningMetrics.Snapshot data = metrics.snapshot(courseId);
        Set<String> sessions = liveSessionDao.findByCourse(courseId).stream().map(LiveSession::getId).collect(Collectors.toSet());
        int live = (int) participantDao.findByStudent(studentId).stream().map(LiveParticipant::getSessionId)
                .filter(sessions::contains).distinct().count();
        Instant now = Instant.now();
        List<AssignmentRow> assignments = new ArrayList<>();
        List<SelfStudyRow> selfStudy = new ArrayList<>();
        List<TrendPoint> trend = new ArrayList<>();
        List<String> classmates = cards.studentIds(courseId);
        for (Lesson lesson : data.lessons()) {
            List<Question> post = data.questions(lesson.getId(), LearningMetrics.POST);
            if (!post.isEmpty()) {
                var official = data.official(lesson.getId(), studentId).filter(a -> a.getSubmittedAt() != null);
                String status = official.map(a -> "Đã chấm")
                        .orElse(!metrics.postOpen(lesson, now) ? "Chưa mở" : metrics.postClosed(lesson, now) ? "Không nộp" : "Chưa làm");
                String title = StringUtils.hasText(lesson.getPostTitle()) ? lesson.getPostTitle() : lesson.getTitle();
                assignments.add(new AssignmentRow(lesson.getId(), title, data.score10(lesson.getId(), studentId).orElse(null), status));
                List<Double> scores = classmates.stream().map(s -> data.score10(lesson.getId(), s)).flatMap(Optional::stream).toList();
                if (!scores.isEmpty()) {
                    trend.add(new TrendPoint(lesson.getId(), "Bài " + lesson.getPosition(), data.score10(lesson.getId(), studentId).orElse(null),
                            LearningMetrics.round1(scores.stream().mapToDouble(Double::doubleValue).average().orElse(0))));
                }
            }
            List<Activity> activities = data.activities(lesson, studentId);
            long done = activities.stream().filter(Activity::done).count();
            boolean touched = data.progress(lesson.getId(), studentId).isPresent();
            selfStudy.add(new SelfStudyRow(lesson.getId(), lesson.getTitle(),
                    done == activities.size() ? "Hoàn thành" : done > 0 || touched ? "Đang học" : "Chưa làm"));
        }
        int progress = data.courseProgress(studentId);
        return new ResultsView(courses.stream().map(c -> new CourseOption(c.getId(), c.getCode(), c.getName())).toList(),
                courseId, course.getCode(), course.getName(), live, data.averageScore(studentId),
                LearningMetrics.round1(progress / 10.0), assignments, selfStudy,
                trend.subList(Math.max(0, trend.size() - 10), trend.size()));
    }

    @Override
    @Transactional(readOnly = true)
    public CourseOutline previewOutline(String lessonId) {
        Lesson current = access.lessonForLecturer(lessonId);
        Course course = access.course(current.getCourseId());
        LearningMetrics.Snapshot data = metrics.snapshot(course.getId());
        List<Lesson> lessons = new ArrayList<>(data.lessons());
        if (lessons.stream().noneMatch(l -> l.getId().equals(lessonId))) {
            lessons.add(current);
            lessons.sort(Comparator.comparingInt(Lesson::getPosition));
        }
        List<OutlineLesson> outline = lessons.stream().map(l -> l.getId().equals(lessonId) && !AccessPolicy.PUBLISHED.equals(l.getStatus())
                ? new OutlineLesson(l.getId(), l.getTitle(), l.getPosition(), 0, metrics.activities(l, PREVIEW_STUDENT).size(),
                        metrics.activities(l, PREVIEW_STUDENT))
                : outlineLesson(data, l, PREVIEW_STUDENT)).toList();
        return new CourseOutline(cards.forLecturer(course), 0, outline);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentLesson previewLesson(String lessonId) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        return studentLesson(lesson, PREVIEW_STUDENT, null, true);
    }
}
