package vn.edu.vju.lms.security;

import org.springframework.stereotype.Component;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.entity.Course;
import vn.edu.vju.lms.entity.Lesson;

/**
 * Who may see or change a course. There are no classes: a student reaches a course only by being in its student
 * list (mục 5.4); the lecturer and course leader are the two people the dean assigned (mục 5.3).
 */
@Component
public class AccessPolicy {

    public static final String PUBLISHED = "PUBLISHED";

    private final ICourseDao courseDao;
    private final ILessonDao lessonDao;
    private final IEnrollmentDao enrollmentDao;

    public AccessPolicy(ICourseDao courseDao, ILessonDao lessonDao, IEnrollmentDao enrollmentDao) {
        this.courseDao = courseDao;
        this.lessonDao = lessonDao;
        this.enrollmentDao = enrollmentDao;
    }

    public Course course(String courseId) {
        return courseDao.findById(courseId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học."));
    }

    public Lesson lesson(String lessonId) {
        return lessonDao.findById(lessonId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài học."));
    }

    public boolean enrolled(String courseId, String studentId) {
        return enrollmentDao.findByCourse(courseId).stream().anyMatch(e -> e.getStudentId().equals(studentId));
    }

    /** Lecturer of the course: the only one who edits its lessons, questions and live sessions. */
    public Course requireLecturer(String courseId) {
        Course course = course(courseId);
        UserPrincipal user = UserPrincipal.current();
        if (!(user.is(Role.LECTURER) || user.is(Role.COURSE_LEADER)) || !user.id().equals(course.getLecturerId())) {
            throw new ForbiddenOperationException("Bạn không phụ trách khóa học này.");
        }
        return course;
    }

    /** Lecturer or course leader of the course: both see every lesson, published or not (mục 4.3). */
    public Course requireStaff(String courseId) {
        Course course = course(courseId);
        UserPrincipal user = UserPrincipal.current();
        boolean allowed = user.id().equals(course.getLecturerId()) || user.id().equals(course.getLeaderId())
                || user.is(Role.DEAN);
        if (!allowed) {
            throw new ForbiddenOperationException("Bạn không phụ trách khóa học này.");
        }
        return course;
    }

    public Course requireLeader(String courseId) {
        Course course = course(courseId);
        if (!UserPrincipal.current().id().equals(course.getLeaderId())) {
            throw new ForbiddenOperationException("Bạn không phụ trách chuẩn hoá khóa học này.");
        }
        return course;
    }

    public Course requireStudent(String courseId) {
        Course course = course(courseId);
        if (!enrolled(courseId, UserPrincipal.current().id())) {
            throw new ForbiddenOperationException("Bạn không có tên trong danh sách sinh viên của khóa học này.");
        }
        return course;
    }

    public Lesson lessonForLecturer(String lessonId) {
        Lesson lesson = lesson(lessonId);
        requireLecturer(lesson.getCourseId());
        return lesson;
    }

    public Lesson lessonForStaff(String lessonId) {
        Lesson lesson = lesson(lessonId);
        requireStaff(lesson.getCourseId());
        return lesson;
    }

    /** A student sees a lesson only once it is published (mục 3.3: "Sinh viên chưa thấy bài này"). */
    public Lesson lessonForStudent(String lessonId) {
        Lesson lesson = lesson(lessonId);
        requireStudent(lesson.getCourseId());
        if (!PUBLISHED.equals(lesson.getStatus())) {
            throw new ForbiddenOperationException("Bài học chưa được công bố.");
        }
        return lesson;
    }
}
