package vn.edu.vju.lms.service;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.ILessonProgressDao;
import vn.edu.vju.lms.dao.IQuestionDao;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonProgress;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.wrapper.StudyWrappers.Activity;

/**
 * The learning rules several screens share: which activities a lesson has for a student, whether each is done,
 * and the course progress built from them (Tiến độ khóa học, Điểm tự học, Hoàn thành tự học).
 * A {@link Snapshot} loads one course's learning data once so whole-class numbers do not query per student.
 */
@Component
public class LearningMetrics {

    public static final String PRE = "PRE";
    public static final String POST = "POST";
    public static final String CREATE = "CREATE";
    public static final int DEFAULT_DURATION = 30;

    private final ILessonDao lessonDao;
    private final IQuestionDao questionDao;
    private final IReferenceItemDao referenceDao;
    private final ILessonProgressDao progressDao;
    private final IAttemptDao attemptDao;
    private final ZoneId zone;

    public LearningMetrics(ILessonDao lessonDao, IQuestionDao questionDao, IReferenceItemDao referenceDao,
            ILessonProgressDao progressDao, IAttemptDao attemptDao, LmsProperties properties) {
        this.lessonDao = lessonDao;
        this.questionDao = questionDao;
        this.referenceDao = referenceDao;
        this.progressDao = progressDao;
        this.attemptDao = attemptDao;
        this.zone = properties.zone();
    }

    /** Everything about one course's published lessons that progress and scores are computed from. */
    public final class Snapshot {
        private final List<Lesson> published;
        private final Map<String, List<Question>> questions = new HashMap<>();
        private final Map<String, List<ReferenceItem>> references = new HashMap<>();
        private final Map<String, LessonProgress> progress = new HashMap<>();
        private final Map<String, List<Attempt>> attempts = new HashMap<>();

        private Snapshot(String courseId) {
            published = publishedLessons(courseId);
            progressDao.findByCourse(courseId).forEach(p -> progress.put(key(p.getLessonId(), p.getStudentId()), p));
            attempts.putAll(attemptDao.findByCourse(courseId).stream()
                    .sorted(Comparator.comparingInt(Attempt::getNumber))
                    .collect(Collectors.groupingBy(a -> key(a.getLessonId(), a.getStudentId()))));
        }

        public List<Lesson> lessons() {
            return published;
        }

        public List<Question> questions(String lessonId, String phase) {
            return questions.computeIfAbsent(lessonId, id -> questionDao.findByLesson(id).stream()
                    .filter(q -> !CREATE.equals(q.getPendingAction()))
                    .sorted(Comparator.comparingInt(Question::getPosition)).toList())
                    .stream().filter(q -> phase.equals(q.getPhase())).toList();
        }

        public List<ReferenceItem> references(String lessonId) {
            return references.computeIfAbsent(lessonId, LearningMetrics.this::liveReferences);
        }

        public Optional<LessonProgress> progress(String lessonId, String studentId) {
            return Optional.ofNullable(progress.get(key(lessonId, studentId)));
        }

        public List<Attempt> attempts(String lessonId, String studentId, String phase) {
            return attempts.getOrDefault(key(lessonId, studentId), List.of()).stream()
                    .filter(a -> phase.equals(a.getPhase())).toList();
        }

        public Optional<Attempt> official(String lessonId, String studentId) {
            return attempts(lessonId, studentId, POST).stream().filter(a -> a.getNumber() == 1).findFirst();
        }

        public boolean preDone(String lessonId, String studentId) {
            return attempts(lessonId, studentId, PRE).stream().anyMatch(a -> a.getSubmittedAt() != null);
        }

        public List<Activity> activities(Lesson lesson, String studentId) {
            return LearningMetrics.this.activities(this, lesson, studentId);
        }

        public int courseProgress(String studentId) {
            int done = 0;
            int total = 0;
            for (Lesson lesson : published) {
                for (Activity activity : activities(lesson, studentId)) {
                    total++;
                    done += activity.done() ? 1 : 0;
                }
            }
            return total == 0 ? 0 : Math.round(done * 100f / total);
        }

        public Instant lastAccess(String studentId) {
            return progress.values().stream().filter(p -> p.getStudentId().equals(studentId))
                    .map(LessonProgress::getLastAccessAt).filter(Objects::nonNull)
                    .max(Comparator.naturalOrder()).orElse(null);
        }

        /** Average of the official (lượt 1) scores on a 10-point scale, null when nothing was graded yet. */
        public Double averageScore(String studentId) {
            List<Double> scores = new ArrayList<>();
            for (Lesson lesson : published) {
                score10(lesson.getId(), studentId).ifPresent(scores::add);
            }
            return scores.isEmpty() ? null : round1(scores.stream().mapToDouble(Double::doubleValue).average().orElse(0));
        }

        public Optional<Double> score10(String lessonId, String studentId) {
            return official(lessonId, studentId)
                    .filter(a -> a.getSubmittedAt() != null && a.getMaxScore() != null && a.getMaxScore() > 0)
                    .map(a -> round1(a.getScore() * 10 / a.getMaxScore()));
        }

        private static String key(String lessonId, String studentId) {
            return lessonId + "|" + studentId;
        }
    }

    public Snapshot snapshot(String courseId) {
        return new Snapshot(courseId);
    }

    public ZoneId zone() {
        return zone;
    }

    public List<Lesson> publishedLessons(String courseId) {
        return lessonDao.findByCourse(courseId).stream()
                .filter(l -> AccessPolicy.PUBLISHED.equals(l.getStatus())).toList();
    }

    /** Questions students currently see: new ones waiting for "Cập nhật" are hidden until then. */
    public List<Question> liveQuestions(String lessonId, String phase) {
        return questionDao.findByLesson(lessonId).stream()
                .filter(q -> phase.equals(q.getPhase()) && !CREATE.equals(q.getPendingAction()))
                .sorted(Comparator.comparingInt(Question::getPosition)).toList();
    }

    public List<ReferenceItem> liveReferences(String lessonId) {
        return referenceDao.findByLesson(lessonId).stream().filter(r -> !CREATE.equals(r.getPendingAction()))
                .filter(ReferenceViews::playable).toList();
    }

    public Optional<LessonProgress> progress(String lessonId, String studentId) {
        return progressDao.findByLesson(lessonId).stream().filter(p -> p.getStudentId().equals(studentId)).findFirst();
    }

    public LessonProgress progressOrCreate(Lesson lesson, String studentId) {
        return progress(lesson.getId(), studentId).orElseGet(() -> {
            LessonProgress progress = new LessonProgress();
            progress.setId(UUID.randomUUID().toString());
            progress.setLessonId(lesson.getId());
            progress.setCourseId(lesson.getCourseId());
            progress.setStudentId(studentId);
            progress.setLastAccessAt(Instant.now());
            return progressDao.persist(progress);
        });
    }

    public void touch(Lesson lesson, String studentId) {
        progressOrCreate(lesson, studentId).setLastAccessAt(Instant.now());
    }

    public List<Attempt> attempts(String lessonId, String studentId, String phase) {
        return attemptDao.findByLesson(lessonId).stream()
                .filter(a -> a.getStudentId().equals(studentId) && phase.equals(a.getPhase()))
                .sorted(Comparator.comparingInt(Attempt::getNumber)).toList();
    }

    public Optional<Attempt> official(String lessonId, String studentId) {
        return attempts(lessonId, studentId, POST).stream().filter(a -> a.getNumber() == 1).findFirst();
    }

    public boolean hasSlide(Lesson lesson) {
        return lesson.getSlidePath() != null;
    }

    public int durationOf(Lesson lesson) {
        return lesson.getPostDurationMinutes() == null ? DEFAULT_DURATION : lesson.getPostDurationMinutes();
    }

    public boolean postOpen(Lesson lesson, Instant now) {
        return lesson.getPostOpenAt() != null && !now.isBefore(lesson.getPostOpenAt());
    }

    public boolean postClosed(Lesson lesson, Instant now) {
        return lesson.getPostCloseAt() != null && now.isAfter(lesson.getPostCloseAt());
    }

    public List<Activity> activities(Lesson lesson, String studentId) {
        return snapshot(lesson.getCourseId()).activities(lesson, studentId);
    }

    public int courseProgress(String courseId, String studentId) {
        return snapshot(courseId).courseProgress(studentId);
    }

    /** Activities of one lesson as the "Nội dung bài học" panel shows them (Hình 11). */
    private List<Activity> activities(Snapshot data, Lesson lesson, String studentId) {
        Instant now = Instant.now();
        List<Activity> activities = new ArrayList<>();
        Optional<LessonProgress> progress = data.progress(lesson.getId(), studentId);
        boolean slide = hasSlide(lesson);
        int pages = lesson.getSlidePages() == null ? 0 : lesson.getSlidePages();
        activities.add(new Activity("SLIDE", "Slide bài học",
                slide ? pages + " trang · " + minutes(pages) + " phút" : "Chưa có slide",
                progress.map(LessonProgress::isSlideDone).orElse(false), false));

        List<ReferenceItem> refs = data.references(lesson.getId());
        List<ReferenceItem> videos = refs.stream().filter(ReferenceViews::isVideo).toList();
        List<ReferenceItem> nonVideoRefs = refs.stream().filter(r -> !ReferenceViews.isVideo(r)).toList();

        if (!videos.isEmpty()) {
            boolean allWatched = progress.map(p -> videos.stream().allMatch(r -> p.getOpenedRefs().contains(r.getId())))
                    .orElse(false);
            activities.add(new Activity("VIDEO", "Video bài học", videos.size() + " video",
                    allWatched, false));
        }

        if (!nonVideoRefs.isEmpty()) {
            boolean allOpened = progress.map(p -> nonVideoRefs.stream().allMatch(r -> p.getOpenedRefs().contains(r.getId())))
                    .orElse(false);
            String kinds = String.join(", ", nonVideoRefs.stream().sorted(ReferenceViews.ORDER)
                    .map(r -> "LINK".equals(r.getKind()) ? "Link" : kindOf(r))
                    .distinct().toList());
            activities.add(new Activity("REFERENCES", "Tài liệu tham khảo", nonVideoRefs.size() + " tài liệu · " + kinds,
                    allOpened, false));
        }

        List<Question> pre = data.questions(lesson.getId(), PRE);
        if (!pre.isEmpty()) {
            boolean done = data.preDone(lesson.getId(), studentId);
            boolean notOpen = lesson.getPreOpenAt() != null && now.isBefore(lesson.getPreOpenAt());
            String subtitle;
            boolean locked = false;
            if (done) {
                subtitle = pre.size() + " câu hỏi · Đã hoàn thành";
            } else if (!slide) {
                subtitle = "Mở khi có slide";
                locked = true;
            } else if (notOpen) {
                subtitle = "Mở lúc " + dateTime(lesson.getPreOpenAt());
                locked = true;
            } else {
                subtitle = pre.size() + " câu hỏi" + (lesson.getPreCloseAt() == null ? "" : " · Hạn " + dayMonth(lesson.getPreCloseAt()));
            }
            activities.add(new Activity("PRE", "Bài tập trước lớp", subtitle, done, locked));
        }

        List<Question> post = data.questions(lesson.getId(), POST);
        if (!post.isEmpty()) {
            Optional<Attempt> official = data.official(lesson.getId(), studentId);
            boolean done = official.map(a -> a.getSubmittedAt() != null).orElse(false);
            String subtitle;
            boolean locked = false;
            if (done) {
                Attempt attempt = official.get();
                subtitle = "Đã nộp · " + number(attempt.getScore()) + "/" + number(attempt.getMaxScore());
            } else if (!postOpen(lesson, now)) {
                subtitle = "Mở sau buổi học · " + durationOf(lesson) + " phút";
                locked = true;
            } else if (postClosed(lesson, now)) {
                subtitle = "Đã hết hạn";
            } else {
                subtitle = post.size() + " câu · " + durationOf(lesson) + " phút"
                        + (lesson.getPostCloseAt() == null ? "" : " · Hạn " + dayMonth(lesson.getPostCloseAt()));
            }
            activities.add(new Activity("POST", "Bài tập sau lớp", subtitle, done, locked));
        }
        return activities;
    }

    public static int minutes(int pages) {
        return pages * 3;
    }

    public static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    /** Vietnamese number format used on every screen: 4,5 and 10 (no trailing ",0"). */
    public static String number(Double value) {
        if (value == null) {
            return "–";
        }
        DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));
        return format.format(value);
    }

    public String dayMonth(Instant instant) {
        return DateTimeFormatter.ofPattern("d/M").withZone(zone).format(instant);
    }

    public String dateTime(Instant instant) {
        return DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(zone).format(instant);
    }

    private static String kindOf(ReferenceItem ref) {
        String ext = FileStorageService.extension(ref.getFileName());
        return ext.isEmpty() ? "Tệp" : ext.toUpperCase(Locale.ROOT);
    }
}
