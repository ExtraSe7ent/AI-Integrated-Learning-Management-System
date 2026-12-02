package vn.edu.vju.lms.dao;

import java.util.Collection;
import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Lesson;

public interface ILessonDao extends IGenericDao<String, Lesson> {

    List<Lesson> findByCourse(String value);

    List<Lesson> findByCourses(Collection<String> values);
}
