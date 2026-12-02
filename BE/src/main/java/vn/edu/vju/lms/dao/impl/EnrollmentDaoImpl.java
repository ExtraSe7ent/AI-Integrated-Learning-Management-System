package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IEnrollmentDao;
import vn.edu.vju.lms.entity.Enrollment;

@Repository
public class EnrollmentDaoImpl extends HibernateGenericDao<String, Enrollment> implements IEnrollmentDao {

    public EnrollmentDaoImpl() {
        super(Enrollment.class);
    }

    @Override
    public List<Enrollment> findByCourse(String value) {
        return where("courseId", value, "e.addedAt");
    }

    @Override
    public List<Enrollment> findByStudent(String value) {
        return where("studentId", value, "e.addedAt");
    }
}
