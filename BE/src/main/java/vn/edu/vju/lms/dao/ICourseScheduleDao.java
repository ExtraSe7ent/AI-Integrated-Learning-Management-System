package vn.edu.vju.lms.dao;

import java.util.Collection;
import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.CourseSchedule;

public interface ICourseScheduleDao extends IGenericDao<String, CourseSchedule> {

    List<CourseSchedule> findByCourse(String value);

    List<CourseSchedule> findByCourses(Collection<String> values);
}
