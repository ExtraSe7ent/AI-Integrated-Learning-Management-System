package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IAppealDao;
import vn.edu.vju.lms.entity.Appeal;

@Repository
public class AppealDaoImpl extends HibernateGenericDao<String, Appeal> implements IAppealDao {

    public AppealDaoImpl() {
        super(Appeal.class);
    }

    @Override
    public List<Appeal> findByLecturer(String value) {
        return where("lecturerId", value, "e.createdAt DESC");
    }

    @Override
    public List<Appeal> findByAttempt(String value) {
        return where("attemptId", value, "e.createdAt");
    }

    @Override
    public List<Appeal> findByStudent(String value) {
        return where("studentId", value, "e.createdAt DESC");
    }
}
