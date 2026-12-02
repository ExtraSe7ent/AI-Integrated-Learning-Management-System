package vn.edu.vju.lms.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.dao.ILessonReviewDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.LessonReview;
import vn.edu.vju.lms.entity.MaterialFeedback;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.CourseCards;
import vn.edu.vju.lms.service.CourseService;
import vn.edu.vju.lms.service.OverviewService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.OverviewWrappers.DeanOverview;
import vn.edu.vju.lms.wrapper.OverviewWrappers.DeanTask;
import vn.edu.vju.lms.wrapper.OverviewWrappers.FeedbackStats;
import vn.edu.vju.lms.wrapper.OverviewWrappers.LeaderOverview;

@Service
public class OverviewServiceImpl implements OverviewService {

    private final ICourseDao courseDao;
    private final ILessonDao lessonDao;
    private final ILessonReviewDao reviewDao;
    private final IMaterialFeedbackDao feedbackDao;
    private final CourseCards cards;
    private final CourseService courseService;

    public OverviewServiceImpl(ICourseDao courseDao, ILessonDao lessonDao, ILessonReviewDao reviewDao,
            IMaterialFeedbackDao feedbackDao, CourseCards cards, CourseService courseService) {
        this.courseDao = courseDao;
        this.lessonDao = lessonDao;
        this.reviewDao = reviewDao;
        this.feedbackDao = feedbackDao;
        this.cards = cards;
        this.courseService = courseService;
    }

    @Override
    @Transactional(readOnly = true)
    public LeaderOverview leader() {
        String me = UserPrincipal.current().id();
        Instant now = Instant.now();
        List<MaterialFeedback> feedback = feedbackDao.findByLeader(me);
        List<MaterialFeedback> responded = feedback.stream()
                .filter(f -> FeedbackServiceImpl.KEPT.equals(f.getStatus()) || FeedbackServiceImpl.FIXED.equals(f.getStatus()))
                .toList();
        List<MaterialFeedback> unseen = feedback.stream()
                .filter(f -> FeedbackServiceImpl.OPEN.equals(f.getStatus()) && f.getSeenByLecturerAt() == null
                        && f.getCreatedAt().plus(FeedbackServiceImpl.REMIND_GAP).isBefore(now))
                .sorted(Comparator.comparing(MaterialFeedback::getCreatedAt)).toList();
        List<Course> courses = courseDao.findByLeader(me);
        Map<String, Instant> reviewed = reviewDao.findByLeader(me).stream()
                .collect(Collectors.toMap(LessonReview::getLessonId, LessonReview::getReviewedAt, (a, b) -> a));
        List<Lesson> reReview = courses.stream().flatMap(c -> lessonDao.findByCourse(c.getId()).stream())
                .filter(l -> reviewed.containsKey(l.getId()) && l.getUpdatedAt() != null
                        && l.getUpdatedAt().isAfter(reviewed.get(l.getId())))
                .toList();
        FeedbackStats stats = new FeedbackStats(
                (int) feedback.stream().filter(f -> !FeedbackServiceImpl.CLOSED.equals(f.getStatus())).count(),
                (int) feedback.stream().filter(f -> FeedbackServiceImpl.OPEN.equals(f.getStatus())).count(),
                responded.size(),
                (int) feedback.stream().filter(f -> FeedbackServiceImpl.CLOSED.equals(f.getStatus())).count());
        return new LeaderOverview(responded.size(), unseen.size(), unseen.isEmpty() ? null : unseen.get(0).getCreatedAt(),
                reReview.size(), reReview.isEmpty() ? null : reReview.get(0).getId(),
                unseen.isEmpty() ? null : unseen.get(0).getId(), responded.isEmpty() ? null : responded.get(0).getId(),
                courses.stream().map(c -> cards.forLeader(c, me)).toList(), stats);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseCard> leaderCourses(String q, String status, String semester) {
        String me = UserPrincipal.current().id();
        return courseDao.findByLeader(me).stream()
                .filter(c -> TextNormalizer.matches(q, c.getCode(), c.getName()))
                .filter(c -> !StringUtils.hasText(semester) || semester.equals(c.getSemester()))
                .filter(c -> !StringUtils.hasText(status) || "ALL".equals(status) || status.equals(c.getStatus()))
                .sorted(Comparator.comparing(Course::getCode))
                .map(c -> cards.forLeader(c, me)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeanOverview dean(String semester) {
        String selected = StringUtils.hasText(semester) ? semester : CourseCards.CURRENT_SEMESTER;
        List<Course> courses = courseDao.findBySemester(selected);
        List<CourseCard> rows = courses.stream().map(cards::forDean).toList();
        Set<String> students = new HashSet<>();
        courses.forEach(c -> students.addAll(cards.studentIds(c.getId())));
        List<Integer> completions = rows.stream().map(CourseCard::completion).filter(Objects::nonNull).toList();
        int average = (int) Math.round(completions.stream().mapToInt(Integer::intValue).average().orElse(0));
        List<DeanTask> tasks = new ArrayList<>();
        for (CourseCard row : rows) {
            if (row.studentCount() == 0) {
                tasks.add(new DeanTask(row.id(), "EMPTY", row.code() + " chưa có sinh viên",
                        row.recentlyCreated() ? "Khóa học vừa tạo, cần thêm sinh viên" : "Cần thêm sinh viên vào khóa học"));
            } else if (row.completion() != null && completions.size() > 1 && row.completion() < average) {
                tasks.add(new DeanTask(row.id(), "LOW", row.code() + " hoàn thành tự học thấp",
                        row.completion() + "%, thấp hơn mức chung của khoa " + average + "%"));
            }
        }
        return new DeanOverview(selected, courseService.semesters(), courses.size(), students.size(), average, tasks, rows);
    }
}
