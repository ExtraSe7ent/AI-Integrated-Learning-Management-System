package vn.edu.vju.lms.service.impl;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.ai.QuestionGenerator;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.ILiveAnswerDao;
import vn.edu.vju.lms.dao.ILiveParticipantDao;
import vn.edu.vju.lms.dao.ILiveQuestionDao;
import vn.edu.vju.lms.dao.ILiveSessionDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LiveAnswer;
import vn.edu.vju.lms.entity.LiveParticipant;
import vn.edu.vju.lms.entity.LiveQuestion;
import vn.edu.vju.lms.entity.LiveSession;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.FileStorageService;
import vn.edu.vju.lms.service.LiveService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.LiveWrappers.CreateLiveRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.JoinResponse;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAiRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAnswerRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveHostView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveQuestionRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveQuestionView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveResultView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveReviewItem;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveSessionRow;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveState;
import vn.edu.vju.lms.wrapper.LiveWrappers.MyLiveResult;
import vn.edu.vju.lms.wrapper.LiveWrappers.QuestionResultRow;
import vn.edu.vju.lms.wrapper.LiveWrappers.QuestionStats;
import vn.edu.vju.lms.wrapper.LiveWrappers.RankRow;
import vn.edu.vju.lms.wrapper.LiveWrappers.StudentLiveQuestion;
import vn.edu.vju.lms.wrapper.LiveWrappers.StudentLiveView;

@Service
public class LiveServiceImpl implements LiveService {

    private static final Logger log = LoggerFactory.getLogger(LiveServiceImpl.class);
    public static final long COUNTDOWN_MS = 3000;
    public static final long REVEAL_MS = 5000;
    public static final String WAITING = "WAITING";
    public static final String RUNNING = "RUNNING";
    public static final String ENDED = "ENDED";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ILiveSessionDao sessionDao;
    private final ILiveQuestionDao questionDao;
    private final ILiveParticipantDao participantDao;
    private final ILiveAnswerDao answerDao;
    private final ICourseDao courseDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final FileStorageService storage;
    private final QuestionGenerator generator;

    public LiveServiceImpl(ILiveSessionDao sessionDao, ILiveQuestionDao questionDao, ILiveParticipantDao participantDao,
            ILiveAnswerDao answerDao, ICourseDao courseDao, AccessPolicy access, CourseCards cards,
            FileStorageService storage, QuestionGenerator generator) {
        this.sessionDao = sessionDao;
        this.questionDao = questionDao;
        this.participantDao = participantDao;
        this.answerDao = answerDao;
        this.courseDao = courseDao;
        this.access = access;
        this.cards = cards;
        this.storage = storage;
        this.generator = generator;
    }

    /** Where a session is at a given moment; index is the current question (0-based). */
    record Timeline(LiveState state, int index, Instant questionStart) {
    }

    static Timeline timeline(LiveSession session, List<LiveQuestion> questions, Instant now) {
        int total = questions.size();
        if (ENDED.equals(session.getStatus())) {
            return new Timeline(new LiveState(ENDED, "ENDED", Math.max(total - 1, 0), total, 0, 0), total - 1, null);
        }
        if (!RUNNING.equals(session.getStatus()) || session.getStartedAt() == null) {
            return new Timeline(new LiveState(session.getStatus(), "WAITING", 0, total, 0, 0), -1, null);
        }
        long t = Duration.between(session.getStartedAt(), now).toMillis();
        if (t < COUNTDOWN_MS) {
            return new Timeline(new LiveState(RUNNING, "COUNTDOWN", 0, total, COUNTDOWN_MS - t,
                    (int) Math.ceil((COUNTDOWN_MS - t) / 1000.0)), -1, null);
        }
        long cursor = COUNTDOWN_MS;
        for (int i = 0; i < total; i++) {
            long answerMs = questions.get(i).getSeconds() * 1000L;
            Instant start = session.getStartedAt().plusMillis(cursor);
            if (t < cursor + answerMs) {
                return new Timeline(new LiveState(RUNNING, "QUESTION", i, total, cursor + answerMs - t, 0), i, start);
            }
            if (t < cursor + answerMs + REVEAL_MS) {
                return new Timeline(new LiveState(RUNNING, "REVEAL", i, total, cursor + answerMs + REVEAL_MS - t, 0), i, start);
            }
            cursor += answerMs + REVEAL_MS;
        }
        return new Timeline(new LiveState(RUNNING, "FINISHED", total - 1, total, 0, 0), total - 1, null);
    }

    // ---------------------------------------------------------------- Giảng viên

    @Override
    @Transactional(readOnly = true)
    public List<LiveSessionRow> sessions(String courseId, Instant from, Instant to) {
        String me = UserPrincipal.current().id();
        return sessionDao.findByCreator(me).stream()
                .filter(s -> !StringUtils.hasText(courseId) || courseId.equals(s.getCourseId()))
                .filter(s -> from == null || !date(s).isBefore(from))
                .filter(s -> to == null || !date(s).isAfter(to))
                .map(this::row).toList();
    }

    @Override
    @Transactional
    public LiveHostView create(CreateLiveRequest request) {
        Course course = access.requireLecturer(request.courseId());
        Lesson lesson = access.lesson(request.lessonId());
        if (!lesson.getCourseId().equals(course.getId())) {
            throw new BusinessRuleException("Bài học không thuộc khóa học đã chọn.");
        }
        if (request.questions().isEmpty()) {
            throw new BusinessRuleException(NO_QUESTION);
        }
        request.questions().forEach(LiveServiceImpl::validate);
        LiveSession session = new LiveSession();
        session.setId(UUID.randomUUID().toString());
        session.setCode(newCode());
        session.setCourseId(course.getId());
        session.setLessonId(lesson.getId());
        session.setTitle(StringUtils.hasText(request.title()) ? request.title().trim() : lesson.getTitle());
        session.setStatus(WAITING);
        session.setCreatedBy(UserPrincipal.current().id());
        session.setCreatedAt(Instant.now());
        session.setScheduledAt(request.scheduledAt() == null ? Instant.now() : request.scheduledAt());
        sessionDao.persist(session);
        int position = 0;
        for (LiveQuestionRequest q : request.questions()) {
            LiveQuestion question = new LiveQuestion();
            question.setId(UUID.randomUUID().toString());
            question.setSessionId(session.getId());
            question.setPosition(++position);
            question.setType(q.type());
            question.setContent(q.content().trim());
            question.setOptions("FILL".equals(q.type()) ? new ArrayList<>() : new ArrayList<>(q.options()));
            question.setCorrect(new ArrayList<>(q.correct().stream().map(String::trim).toList()));
            question.setExplanation(q.explanation());
            question.setSeconds(q.seconds());
            questionDao.persist(question);
        }
        log.info("Live session {} created for {}", session.getCode(), course.getCode());
        return host(session);
    }

    private static void validate(LiveQuestionRequest q) {
        switch (q.type()) {
            case "MCQ", "MULTI" -> {
                if (q.options() == null || q.options().stream().filter(StringUtils::hasText).count() < 2) {
                    throw new BusinessRuleException("Câu trắc nghiệm cần ít nhất 2 lựa chọn.");
                }
                boolean indexes = q.correct().stream().allMatch(c -> c.matches("\\d+") && Integer.parseInt(c) < q.options().size());
                if (q.correct().isEmpty() || !indexes || ("MCQ".equals(q.type()) && q.correct().size() != 1)) {
                    throw new BusinessRuleException("Chọn đáp án đúng cho câu \"" + q.content() + "\".");
                }
            }
            case "FILL" -> {
                if (q.correct().stream().noneMatch(StringUtils::hasText)) {
                    throw new BusinessRuleException("Nhập đáp án đúng cho câu điền từ.");
                }
            }
            default -> throw new BusinessRuleException("Dạng câu hỏi không hợp lệ.");
        }
    }

    private String newCode() {
        Set<String> used = sessionDao.findAll().stream().filter(s -> !ENDED.equals(s.getStatus()))
                .map(LiveSession::getCode).collect(Collectors.toSet());
        String code;
        do {
            code = String.format("%06d", RANDOM.nextInt(1_000_000));
        } while (used.contains(code) || code.startsWith("0"));
        return code;
    }

    @Override
    @Transactional(readOnly = true)
    public LiveHostView host(String sessionId) {
        return host(owned(sessionId));
    }

    @Override
    @Transactional
    public LiveHostView start(String sessionId) {
        LiveSession session = owned(sessionId);
        if (!WAITING.equals(session.getStatus())) {
            throw new BusinessRuleException("Phiên đã bắt đầu hoặc đã kết thúc.");
        }
        session.setStatus(RUNNING);
        session.setStartedAt(Instant.now());
        log.info("Live session {} started", session.getCode());
        return host(session);
    }

    @Override
    @Transactional
    public LiveHostView end(String sessionId) {
        LiveSession session = owned(sessionId);
        if (ENDED.equals(session.getStatus())) {
            throw new BusinessRuleException("Phiên đã kết thúc.");
        }
        if (session.getStartedAt() == null) {
            session.setStartedAt(Instant.now());
        }
        session.setStatus(ENDED);
        session.setEndedAt(Instant.now());
        log.info("Live session {} ended", session.getCode());
        return host(session);
    }

    @Override
    @Transactional(readOnly = true)
    public LiveResultView results(String sessionId) {
        LiveSession session = owned(sessionId);
        List<LiveQuestion> questions = questionDao.findBySession(sessionId);
        List<LiveAnswer> answers = answerDao.findBySession(sessionId);
        int participants = participantDao.findBySession(sessionId).size();
        int enrolled = cards.studentIds(session.getCourseId()).size();
        long correct = answers.stream().filter(LiveAnswer::isCorrect).count();
        int slots = participants * questions.size();
        List<QuestionResultRow> rows = new ArrayList<>();
        int worst = -1;
        int worstRate = 101;
        for (int i = 0; i < questions.size(); i++) {
            LiveQuestion q = questions.get(i);
            List<LiveAnswer> forQ = answers.stream().filter(a -> a.getQuestionId().equals(q.getId())).toList();
            int rate = participants == 0 ? 0 : (int) Math.round(forQ.stream().filter(LiveAnswer::isCorrect).count() * 100.0 / participants);
            if (rate < worstRate) {
                worstRate = rate;
                worst = i;
            }
            rows.add(new QuestionResultRow(i + 1, q.getType(), q.getContent(), q.getOptions(), q.getCorrect(), rate,
                    distribution(q, forQ), forQ.stream().mapToLong(LiveAnswer::getResponseMs).average().orElse(0) / 1000.0, false));
        }
        if (worst >= 0 && participants > 0) {
            QuestionResultRow r = rows.get(worst);
            rows.set(worst, new QuestionResultRow(r.number(), r.type(), r.content(), r.options(), r.correct(), r.correctRate(),
                    r.distribution(), r.averageSeconds(), true));
        }
        long duration = session.getStartedAt() == null ? 0 : Duration.between(session.getStartedAt(),
                session.getEndedAt() == null ? Instant.now() : session.getEndedAt()).getSeconds();
        return new LiveResultView(row(session), participants, enrolled,
                slots == 0 ? 0 : (int) Math.round(correct * 100.0 / slots), duration, questions.size(),
                ranking(sessionId), rows);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveQuestionView> suggest(LiveAiRequest request) {
        Lesson lesson = access.lessonForLecturer(request.lessonId());
        List<LiveQuestionView> views = new ArrayList<>();
        int n = 0;
        for (QuestionGenerator.Suggestion s : generator.suggest(lesson.getTitle(), storage.pageTexts(lesson.getSlidePath()),
                "MCQ", request.count())) {
            views.add(new LiveQuestionView(null, ++n, "MCQ", s.content(), s.options(),
                    List.of(String.valueOf(s.correctIndex() == null ? 0 : s.correctIndex())), s.explanation(), 20));
        }
        return views;
    }

    private LiveHostView host(LiveSession session) {
        List<LiveQuestion> questions = questionDao.findBySession(session.getId());
        Timeline timeline = timeline(session, questions, Instant.now());
        Map<String, String> names = cards.names(participantDao.findBySession(session.getId()).stream()
                .map(LiveParticipant::getStudentId).toList());
        QuestionStats stats = null;
        if (timeline.index() >= 0 && timeline.index() < questions.size()) {
            LiveQuestion q = questions.get(timeline.index());
            List<LiveAnswer> forQ = answerDao.findBySession(session.getId()).stream()
                    .filter(a -> a.getQuestionId().equals(q.getId())).toList();
            stats = new QuestionStats(q.getId(), distribution(q, forQ), forQ.size(), names.size(),
                    (int) forQ.stream().filter(LiveAnswer::isCorrect).count());
        }
        List<LiveQuestionView> views = new ArrayList<>();
        for (LiveQuestion q : questions) {
            views.add(new LiveQuestionView(q.getId(), q.getPosition(), q.getType(), q.getContent(), q.getOptions(),
                    q.getCorrect(), q.getExplanation(), q.getSeconds()));
        }
        return new LiveHostView(row(session), new ArrayList<>(names.values()), views, timeline.state(), stats,
                ranking(session.getId()), questions.stream().mapToInt(LiveQuestion::getSeconds).sum());
    }

    // ---------------------------------------------------------------- Sinh viên

    @Override
    @Transactional
    public JoinResponse join(String code) {
        String trimmed = code == null ? "" : code.replaceAll("\\s", "");
        LiveSession session = sessionDao.findByCode(trimmed).filter(s -> !ENDED.equals(s.getStatus()))
                .orElseThrow(() -> new BusinessRuleException(NOT_FOUND));
        String me = UserPrincipal.current().id();
        if (!access.enrolled(session.getCourseId(), me)) {
            throw new ForbiddenOperationException("Bạn không có tên trong khóa học của phiên này.");
        }
        boolean joined = participantDao.findBySession(session.getId()).stream().anyMatch(p -> p.getStudentId().equals(me));
        if (!joined) {
            LiveParticipant participant = new LiveParticipant();
            participant.setId(UUID.randomUUID().toString());
            participant.setSessionId(session.getId());
            participant.setStudentId(me);
            participant.setJoinedAt(Instant.now());
            participantDao.persist(participant);
        }
        return new JoinResponse(session.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public StudentLiveView state(String sessionId) {
        return studentView(participating(sessionId));
    }

    @Override
    @Transactional
    public StudentLiveView answer(String sessionId, LiveAnswerRequest request) {
        LiveSession session = participating(sessionId);
        List<LiveQuestion> questions = questionDao.findBySession(sessionId);
        Instant now = Instant.now();
        Timeline timeline = timeline(session, questions, now);
        if (!"QUESTION".equals(timeline.state().phase())) {
            throw new BusinessRuleException("Đã hết giờ trả lời câu này.");
        }
        LiveQuestion question = questions.get(timeline.index());
        if (!question.getId().equals(request.questionId())) {
            throw new BusinessRuleException("Câu hỏi này đã đóng.");
        }
        String me = UserPrincipal.current().id();
        boolean answered = answerDao.findBySession(sessionId).stream()
                .anyMatch(a -> a.getQuestionId().equals(question.getId()) && a.getStudentId().equals(me));
        if (answered) {
            throw new BusinessRuleException("Bạn đã gửi đáp án cho câu này.");
        }
        long elapsed = Duration.between(timeline.questionStart(), now).toMillis();
        boolean correct = correct(question, request.answer());
        LiveAnswer answer = new LiveAnswer();
        answer.setId(UUID.randomUUID().toString());
        answer.setSessionId(sessionId);
        answer.setQuestionId(question.getId());
        answer.setStudentId(me);
        answer.setAnswer(new ArrayList<>(request.answer()));
        answer.setCorrect(correct);
        answer.setResponseMs(elapsed);
        answer.setPoints(correct ? points(elapsed, question.getSeconds() * 1000L) : 0);
        answer.setAnsweredAt(now);
        answerDao.persist(answer);
        return studentView(session);
    }

    /** Correct answers score 500 – 1000 points: the faster, the more. */
    static int points(long elapsedMs, long totalMs) {
        double ratio = Math.min(1, Math.max(0, elapsedMs / (double) totalMs));
        return (int) Math.round(500 + 500 * (1 - ratio));
    }

    static boolean correct(LiveQuestion q, List<String> answer) {
        if (answer == null || answer.isEmpty()) {
            return false;
        }
        if ("FILL".equals(q.getType())) {
            String given = TextNormalizer.answer(answer.get(0));
            return q.getCorrect().stream().map(TextNormalizer::answer).anyMatch(given::equals);
        }
        return new HashSet<>(answer).equals(new HashSet<>(q.getCorrect()));
    }

    private StudentLiveView studentView(LiveSession session) {
        List<LiveQuestion> questions = questionDao.findBySession(session.getId());
        Timeline timeline = timeline(session, questions, Instant.now());
        Course course = access.course(session.getCourseId());
        Lesson lesson = access.lesson(session.getLessonId());
        String me = UserPrincipal.current().id();
        Map<String, LiveAnswer> mine = answerDao.findBySession(session.getId()).stream()
                .filter(a -> a.getStudentId().equals(me))
                .collect(Collectors.toMap(LiveAnswer::getQuestionId, a -> a, (a, b) -> a));
        String phase = timeline.state().phase();
        StudentLiveQuestion shown = null;
        List<String> myAnswer = null;
        Boolean lastCorrect = null;
        List<String> correct = null;
        String explanation = null;
        if (timeline.index() >= 0 && timeline.index() < questions.size() && !"ENDED".equals(phase)) {
            LiveQuestion q = questions.get(timeline.index());
            shown = new StudentLiveQuestion(q.getId(), q.getPosition(), q.getType(), q.getContent(), q.getOptions(), q.getSeconds());
            LiveAnswer a = mine.get(q.getId());
            myAnswer = a == null ? null : a.getAnswer();
            if ("REVEAL".equals(phase) || "FINISHED".equals(phase)) {
                lastCorrect = a != null && a.isCorrect();
                correct = q.getCorrect();
                explanation = q.getExplanation();
            }
        }
        MyLiveResult result = "ENDED".equals(phase) ? myResult(session, questions, mine, me) : null;
        return new StudentLiveView(session.getId(), session.getTitle(), course.getCode(), course.getName(),
                lesson.getTitle(), timeline.state(), shown, myAnswer, lastCorrect, correct, explanation, result);
    }

    private MyLiveResult myResult(LiveSession session, List<LiveQuestion> questions, Map<String, LiveAnswer> mine, String me) {
        List<RankRow> ranking = ranking(session.getId());
        RankRow own = ranking.stream().filter(r -> r.studentId().equals(me)).findFirst()
                .orElse(new RankRow(ranking.size(), me, cards.name(me), 0, 0));
        List<LiveReviewItem> review = new ArrayList<>();
        for (LiveQuestion q : questions) {
            LiveAnswer a = mine.get(q.getId());
            review.add(new LiveReviewItem(q.getPosition(), q.getType(), q.getContent(), q.getOptions(), q.getCorrect(),
                    a == null ? List.of() : a.getAnswer(), a != null && a.isCorrect(), q.getExplanation()));
        }
        double avg = mine.values().stream().mapToLong(LiveAnswer::getResponseMs).average().orElse(0) / 1000.0;
        return new MyLiveResult(own.rank(), ranking.size(), own.score(), own.correct(), questions.size(),
                Math.round(avg * 10) / 10.0, ranking.stream().limit(10).toList(), review);
    }

    // ---------------------------------------------------------------- Helpers

    private List<RankRow> ranking(String sessionId) {
        List<LiveParticipant> participants = participantDao.findBySession(sessionId);
        List<LiveAnswer> answers = answerDao.findBySession(sessionId);
        Map<String, String> names = cards.names(participants.stream().map(LiveParticipant::getStudentId).toList());
        Map<String, int[]> totals = new HashMap<>();
        Map<String, Long> time = new HashMap<>();
        participants.forEach(p -> totals.put(p.getStudentId(), new int[2]));
        for (LiveAnswer a : answers) {
            int[] t = totals.computeIfAbsent(a.getStudentId(), k -> new int[2]);
            t[0] += a.getPoints();
            t[1] += a.isCorrect() ? 1 : 0;
            time.merge(a.getStudentId(), a.getResponseMs(), Long::sum);
        }
        List<String> order = totals.keySet().stream()
                .sorted(Comparator.<String>comparingInt(id -> -totals.get(id)[0])
                        .thenComparingInt(id -> -totals.get(id)[1])
                        .thenComparingLong(id -> time.getOrDefault(id, Long.MAX_VALUE)))
                .toList();
        List<RankRow> rows = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            rows.add(new RankRow(i + 1, id, names.getOrDefault(id, id), totals.get(id)[0], totals.get(id)[1]));
        }
        return rows;
    }

    /** Votes per option for a choice question; for a fill-in question [đúng, sai]. */
    private static List<Integer> distribution(LiveQuestion q, List<LiveAnswer> answers) {
        if ("FILL".equals(q.getType())) {
            int right = (int) answers.stream().filter(LiveAnswer::isCorrect).count();
            return List.of(right, answers.size() - right);
        }
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < q.getOptions().size(); i++) {
            String key = String.valueOf(i);
            counts.add((int) answers.stream().filter(a -> a.getAnswer().contains(key)).count());
        }
        return counts;
    }

    private LiveSession owned(String sessionId) {
        LiveSession session = sessionDao.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên."));
        access.requireLecturer(session.getCourseId());
        return session;
    }

    private LiveSession participating(String sessionId) {
        LiveSession session = sessionDao.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
        String me = UserPrincipal.current().id();
        boolean joined = participantDao.findBySession(sessionId).stream().anyMatch(p -> p.getStudentId().equals(me));
        if (!joined) {
            throw new ForbiddenOperationException("Hãy nhập mã để tham gia phiên.");
        }
        return session;
    }

    private static Instant date(LiveSession s) {
        return Optional.ofNullable(s.getStartedAt()).orElse(Optional.ofNullable(s.getScheduledAt()).orElse(s.getCreatedAt()));
    }

    private LiveSessionRow row(LiveSession s) {
        Course course = courseDao.findById(s.getCourseId()).orElse(null);
        Lesson lesson = access.lesson(s.getLessonId());
        return new LiveSessionRow(s.getId(), s.getCode(), s.getTitle(), lesson.getId(), lesson.getTitle(),
                s.getCourseId(), course == null ? null : course.getCode(), course == null ? null : course.getName(),
                date(s), s.getStatus(), participantDao.findBySession(s.getId()).size(),
                cards.studentIds(s.getCourseId()).size());
    }
}
