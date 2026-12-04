package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IAttemptDao;
import vn.edu.vju.lms.entity.Attempt;

@Repository
public class AttemptDaoImpl extends HibernateGenericDao<String, Attempt> implements IAttemptDao {

    public AttemptDaoImpl() {
        super(Attempt.class);
    }

    @Override
    public List<Attempt> findByLesson(String value) {
        return where("lessonId", value, "e.number");
    }

    @Override
    public List<Attempt> findByStudent(String value) {
        return where("studentId", value, "e.startedAt");
    }

    @Override
    public List<Attempt> findByCourse(String value) {
        return where("courseId", value, null);
    }
}
