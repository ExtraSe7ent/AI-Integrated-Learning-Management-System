package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.OverviewWrappers.DeanOverview;
import vn.edu.vju.lms.wrapper.OverviewWrappers.LeaderOverview;

/** Tổng quan chuẩn hoá của Trưởng nhóm HP (mục 4.1, 4.2) và tổng quan khoa của Trưởng khoa (mục 5.1). */
public interface OverviewService {

    LeaderOverview leader();

    List<CourseCard> leaderCourses(String q, String status, String semester);

    DeanOverview dean(String semester);
}
