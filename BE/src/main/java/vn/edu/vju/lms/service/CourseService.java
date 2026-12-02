package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CodesRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseDetail;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseResponse;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollCheck;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.PersonOption;

/** Học phần của Trưởng khoa: tạo khóa học, phân công, thêm và gỡ sinh viên (mục 5.2 – 5.5). */
public interface CourseService {

    List<CourseCard> deanCourses(String semester, String q);

    List<String> semesters();

    CreateCourseResponse create(CreateCourseRequest request);

    CourseDetail detail(String courseId);

    List<PersonOption> lecturers(String q);

    List<PersonOption> leaders();

    List<PersonOption> students(String courseId, String q);

    EnrollCheck checkStudents(String courseId, EnrollRequest request);

    CountResult addStudents(String courseId, EnrollRequest request);

    CountResult removeStudents(String courseId, CodesRequest request);
}
