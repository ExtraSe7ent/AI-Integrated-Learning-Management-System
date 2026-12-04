package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.TrackingWrappers.GradebookView;
import vn.edu.vju.lms.wrapper.TrackingWrappers.LecturerOverview;
import vn.edu.vju.lms.wrapper.TrackingWrappers.StudentDetail;
import vn.edu.vju.lms.wrapper.TrackingWrappers.TrackingView;

/** Giảng viên: tổng quan, khóa giảng dạy, theo dõi học tập, bảng điểm và nhắc học (mục 3.1, 3.2, 3.8). */
public interface TrackingService {

    LecturerOverview overview();

    List<CourseCard> courses(String q, String status, String semester);

    TrackingView tracking(String courseId);

    CountResult remind(String courseId, List<String> studentIds);

    GradebookView gradebook(String courseId);

    StudentDetail student(String courseId, String studentId);
}
