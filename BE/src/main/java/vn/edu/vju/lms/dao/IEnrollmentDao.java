package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Enrollment;

public interface IEnrollmentDao extends IGenericDao<String, Enrollment> {

    List<Enrollment> findByCourse(String value);

    List<Enrollment> findByStudent(String value);
}
