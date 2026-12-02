package vn.edu.vju.lms.service.impl;

import java.time.Duration;
import java.time.Instant;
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
import vn.edu.vju.lms.dao.IFeedbackMessageDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.FeedbackMessage;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.MaterialFeedback;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.FeedbackService;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackBox;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackView;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FixedRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.MessageView;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(FeedbackServiceImpl.class);
    public static final String OPEN = "OPEN";
    public static final String KEPT = "KEPT";
    public static final String FIXED = "FIXED";
    public static final String CLOSED = "CLOSED";
    public static final String REOPENED = "REOPENED";
    public static final String REMINDED = "REMINDED";
    /** "Tối đa một lần mỗi 24 giờ", and only once the lecturer has left it unopened for more than 24 hours. */
    static final Duration REMIND_GAP = Duration.ofHours(24);

    private final IMaterialFeedbackDao feedbackDao;
    private final IFeedbackMessageDao messageDao;
    private final IUserAccountDao userDao;
    private final AccessPolicy access;
    private final CourseCards cards;
    private final NotificationService notifications;

    public FeedbackServiceImpl(IMaterialFeedbackDao feedbackDao, IFeedbackMessageDao messageDao, IUserAccountDao userDao,
            AccessPolicy access, CourseCards cards, NotificationService notifications) {
        this.feedbackDao = feedbackDao;
        this.messageDao = messageDao;
        this.userDao = userDao;
        this.access = access;
        this.cards = cards;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public FeedbackView create(String lessonId, FeedbackRequest request) {
        Lesson lesson = access.lesson(lessonId);
        Course course = access.requireLeader(lesson.getCourseId());
        if (!List.of("SLIDE", "QUESTION", "REFERENCE").contains(request.targetType())) {
            throw new BusinessRuleException("Học liệu được góp ý không hợp lệ.");
        }
        MaterialFeedback feedback = new MaterialFeedback();
        feedback.setId(UUID.randomUUID().toString());
        feedback.setCourseId(course.getId());
        feedback.setLessonId(lessonId);
        feedback.setTargetType(request.targetType());
        feedback.setTargetId(request.targetId());
        feedback.setTargetLabel(request.targetLabel().trim());
        feedback.setLeaderId(UserPrincipal.current().id());
        feedback.setLecturerId(course.getLecturerId());
        feedback.setContent(request.content().trim());
        feedback.setStatus(OPEN);
        feedback.setCreatedAt(Instant.now());
        feedback.setUpdatedAt(Instant.now());
        feedbackDao.persist(feedback);
        message(feedback, "COMMENT", feedback.getContent());
        notifications.notify(course.getLecturerId(), NotificationService.FEEDBACK,
                "Trưởng nhóm HP gửi góp ý mới về " + feedback.getTargetLabel() + " (" + lesson.getTitle() + ").",
                "/giang-vien/khoa-hoc/" + course.getId() + "/gop-y?id=" + feedback.getId());
        log.info("Feedback {} sent on lesson {}", feedback.getId(), lessonId);
        return view(feedback);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackView> forLesson(String lessonId) {
        Lesson lesson = access.lessonForStaff(lessonId);
        return feedbackDao.findByLesson(lesson.getId()).stream().map(this::view).toList();
    }

    @Override
    @Transactional
    public FeedbackView get(String feedbackId) {
        MaterialFeedback feedback = require(feedbackId);
        String me = UserPrincipal.current().id();
        if (me.equals(feedback.getLecturerId())) {
            if (feedback.getSeenByLecturerAt() == null) {
                feedback.setSeenByLecturerAt(Instant.now());
            }
        } else if (me.equals(feedback.getLeaderId())) {
            feedback.setLeaderUnread(false);
        } else {
            throw new ForbiddenOperationException("Bạn không xem được góp ý này.");
        }
        return view(feedback);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackBox box(String courseId, String tab) {
        access.requireLecturer(courseId);
        List<MaterialFeedback> all = feedbackDao.findByCourse(courseId);
        int todo = (int) all.stream().filter(f -> OPEN.equals(f.getStatus())).count();
        int waiting = (int) all.stream().filter(f -> KEPT.equals(f.getStatus()) || FIXED.equals(f.getStatus())).count();
        int closed = (int) all.stream().filter(f -> CLOSED.equals(f.getStatus())).count();
        String selected = StringUtils.hasText(tab) ? tab : "TODO";
        List<FeedbackView> items = all.stream().filter(f -> switch (selected) {
            case "WAITING" -> KEPT.equals(f.getStatus()) || FIXED.equals(f.getStatus());
            case "CLOSED" -> CLOSED.equals(f.getStatus());
            default -> OPEN.equals(f.getStatus());
        }).map(this::view).toList();
        return new FeedbackBox(todo, waiting, closed, items);
    }

    @Override
    @Transactional
    public FeedbackView keep(String feedbackId, String reason) {
        MaterialFeedback feedback = forLecturer(feedbackId);
        if (!StringUtils.hasText(reason)) {
            throw new BusinessRuleException("Vui lòng nhập lý do giữ nguyên.");
        }
        answer(feedback, KEPT, "KEEP", reason.trim());
        notifications.notify(feedback.getLeaderId(), NotificationService.FEEDBACK,
                "Giảng viên đã giữ nguyên " + feedback.getTargetLabel() + " và gửi lý do.", leaderLink(feedback));
        return view(feedback);
    }

    @Override
    @Transactional
    public FeedbackView fixed(String feedbackId, FixedRequest request) {
        MaterialFeedback feedback = forLecturer(feedbackId);
        feedback.setRevisedFileName(StringUtils.hasText(request.revisedFileName()) ? request.revisedFileName().trim() : null);
        String note = StringUtils.hasText(request.note()) ? request.note().trim() : "Giảng viên đã sửa học liệu theo góp ý.";
        answer(feedback, FIXED, "FIXED", note);
        notifications.notify(feedback.getLeaderId(), NotificationService.FEEDBACK,
                "Giảng viên đã sửa " + feedback.getTargetLabel() + ".", leaderLink(feedback));
        return view(feedback);
    }

    private void answer(MaterialFeedback feedback, String status, String kind, String content) {
        if (!OPEN.equals(feedback.getStatus())) {
            throw new BusinessRuleException("Góp ý này không ở trạng thái cần xử lý.");
        }
        if (feedback.getSeenByLecturerAt() == null) {
            feedback.setSeenByLecturerAt(Instant.now());
        }
        feedback.setStatus(status);
        feedback.setFlag(null);
        feedback.setLeaderUnread(true);
        feedback.setUpdatedAt(Instant.now());
        message(feedback, kind, content);
        log.info("Feedback {} answered: {}", feedback.getId(), status);
    }

    @Override
    @Transactional
    public FeedbackView reply(String feedbackId, String content) {
        MaterialFeedback feedback = forLeader(feedbackId);
        if (!KEPT.equals(feedback.getStatus()) && !FIXED.equals(feedback.getStatus())) {
            throw new BusinessRuleException("Chỉ trả lời được khi giảng viên đã phản hồi góp ý.");
        }
        reopenWith(feedback, "REPLY", content);
        return view(feedback);
    }

    @Override
    @Transactional
    public FeedbackView close(String feedbackId) {
        MaterialFeedback feedback = forLeader(feedbackId);
        if (CLOSED.equals(feedback.getStatus())) {
            throw new BusinessRuleException("Góp ý đã được đóng.");
        }
        feedback.setStatus(CLOSED);
        feedback.setFlag(null);
        feedback.setLeaderUnread(false);
        feedback.setUpdatedAt(Instant.now());
        message(feedback, "CONFIRM", "Trưởng nhóm đã xác nhận ổn và đóng góp ý.");
        notifications.notify(feedback.getLecturerId(), NotificationService.FEEDBACK,
                "Trưởng nhóm HP đã xác nhận góp ý về " + feedback.getTargetLabel() + " là ổn.", lecturerLink(feedback));
        return view(feedback);
    }

    @Override
    @Transactional
    public FeedbackView reopen(String feedbackId, String content) {
        MaterialFeedback feedback = forLeader(feedbackId);
        if (!CLOSED.equals(feedback.getStatus())) {
            throw new BusinessRuleException("Chỉ mở lại được góp ý đã đóng.");
        }
        reopenWith(feedback, "REOPEN", StringUtils.hasText(content) ? content : "Trưởng nhóm mở lại góp ý.");
        return view(feedback);
    }

    private void reopenWith(MaterialFeedback feedback, String kind, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessRuleException("Vui lòng nhập nội dung trả lời giảng viên.");
        }
        feedback.setStatus(OPEN);
        feedback.setFlag(REOPENED);
        feedback.setLeaderUnread(false);
        feedback.setUpdatedAt(Instant.now());
        message(feedback, kind, content.trim());
        notifications.notify(feedback.getLecturerId(), NotificationService.FEEDBACK,
                "Trưởng nhóm HP đã mở lại góp ý về " + feedback.getTargetLabel() + ".", lecturerLink(feedback));
    }

    @Override
    @Transactional
    public FeedbackView remind(String feedbackId) {
        MaterialFeedback feedback = forLeader(feedbackId);
        if (!canRemind(feedback, Instant.now())) {
            throw new BusinessRuleException("Chỉ nhắc được khi giảng viên chưa mở góp ý sau hơn 24 giờ, tối đa một lần mỗi 24 giờ.");
        }
        feedback.setFlag(REMINDED);
        feedback.setLastRemindedAt(Instant.now());
        feedback.setUpdatedAt(Instant.now());
        message(feedback, "REMIND", "Trưởng nhóm nhắc giảng viên xem góp ý.");
        notifications.notify(feedback.getLecturerId(), NotificationService.FEEDBACK,
                "Trưởng nhóm HP nhắc bạn xem góp ý về " + feedback.getTargetLabel() + ".", lecturerLink(feedback));
        return view(feedback);
    }

    static boolean canRemind(MaterialFeedback f, Instant now) {
        return OPEN.equals(f.getStatus()) && f.getSeenByLecturerAt() == null
                && f.getCreatedAt().plus(REMIND_GAP).isBefore(now)
                && (f.getLastRemindedAt() == null || f.getLastRemindedAt().plus(REMIND_GAP).isBefore(now));
    }

    private MaterialFeedback forLecturer(String id) {
        MaterialFeedback feedback = require(id);
        if (!UserPrincipal.current().id().equals(feedback.getLecturerId())) {
            throw new ForbiddenOperationException("Bạn không phụ trách góp ý này.");
        }
        return feedback;
    }

    private MaterialFeedback forLeader(String id) {
        MaterialFeedback feedback = require(id);
        if (!UserPrincipal.current().id().equals(feedback.getLeaderId())) {
            throw new ForbiddenOperationException("Bạn không gửi góp ý này.");
        }
        return feedback;
    }

    private MaterialFeedback require(String id) {
        return feedbackDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy góp ý."));
    }

    private void message(MaterialFeedback feedback, String kind, String content) {
        FeedbackMessage message = new FeedbackMessage();
        message.setId(UUID.randomUUID().toString());
        message.setFeedbackId(feedback.getId());
        message.setAuthorId(UserPrincipal.current().id());
        message.setKind(kind);
        message.setContent(content);
        message.setCreatedAt(Instant.now());
        messageDao.persist(message);
    }

    private static String lecturerLink(MaterialFeedback f) {
        return "/giang-vien/khoa-hoc/" + f.getCourseId() + "/gop-y?id=" + f.getId();
    }

    private static String leaderLink(MaterialFeedback f) {
        return "/truong-nhom-hp/chuan-hoa/" + f.getCourseId() + "?bai=" + f.getLessonId() + "&gopy=" + f.getId();
    }

    private FeedbackView view(MaterialFeedback f) {
        Course course = access.course(f.getCourseId());
        Lesson lesson = access.lesson(f.getLessonId());
        List<FeedbackMessage> messages = messageDao.findByFeedback(f.getId());
        Map<String, UserAccount> authors = userDao.findByIds(messages.stream().map(FeedbackMessage::getAuthorId).distinct().toList())
                .stream().collect(java.util.stream.Collectors.toMap(UserAccount::getId, u -> u));
        List<MessageView> views = messages.stream().map(m -> {
            UserAccount author = authors.get(m.getAuthorId());
            return new MessageView(m.getId(), m.getAuthorId(), author == null ? m.getAuthorId() : author.getName(),
                    author == null || author.getRole() == null ? null : author.getRole().label(), m.getKind(), m.getContent(),
                    m.getCreatedAt());
        }).toList();
        return new FeedbackView(f.getId(), course.getId(), course.getCode(), course.getName(), lesson.getId(),
                lesson.getTitle(), f.getTargetType(), f.getTargetId(), f.getTargetLabel(), f.getLeaderId(),
                cards.name(f.getLeaderId()), f.getLecturerId(), cards.name(f.getLecturerId()), f.getContent(), f.getStatus(),
                f.getFlag(), f.getRevisedFileName(), f.isLeaderUnread(), f.getSeenByLecturerAt(), f.getLastRemindedAt(),
                canRemind(f, Instant.now()), f.getCreatedAt(), f.getUpdatedAt(), views);
    }
}
