package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LessonProgress;

public interface ILessonProgressDao extends IGenericDao<String, LessonProgress> {

    List<LessonProgress> findByLesson(String value);

    List<LessonProgress> findByStudent(String value);

    List<LessonProgress> findByCourse(String value);
}
