package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILessonProgressDao;
import vn.edu.vju.lms.entity.LessonProgress;

@Repository
public class LessonProgressDaoImpl extends HibernateGenericDao<String, LessonProgress> implements ILessonProgressDao {

    public LessonProgressDaoImpl() {
        super(LessonProgress.class);
    }

    @Override
    public List<LessonProgress> findByLesson(String value) {
        return where("lessonId", value, null);
    }

    @Override
    public List<LessonProgress> findByStudent(String value) {
        return where("studentId", value, "e.lastAccessAt DESC");
    }

    @Override
    public List<LessonProgress> findByCourse(String value) {
        return where("courseId", value, null);
    }
}
