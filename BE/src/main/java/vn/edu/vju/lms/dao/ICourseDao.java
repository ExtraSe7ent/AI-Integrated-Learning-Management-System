package vn.edu.vju.lms.dao;

import java.util.Collection;
import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Course;

public interface ICourseDao extends IGenericDao<String, Course> {

    List<Course> findByLecturer(String value);

    List<Course> findByLeader(String value);

    List<Course> findBySemester(String value);

    List<Course> findByIds(Collection<String> values);
}
