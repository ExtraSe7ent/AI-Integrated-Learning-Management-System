package vn.edu.vju.lms.dao.impl;

import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILessonDao;
import vn.edu.vju.lms.entity.Lesson;

@Repository
public class LessonDaoImpl extends HibernateGenericDao<String, Lesson> implements ILessonDao {

    public LessonDaoImpl() {
        super(Lesson.class);
    }

    @Override
    public List<Lesson> findByCourse(String value) {
        return where("courseId", value, "e.position");
    }

    @Override
    public List<Lesson> findByCourses(Collection<String> values) {
        return whereIn("courseId", values);
    }
}
