package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Attempt;

public interface IAttemptDao extends IGenericDao<String, Attempt> {

    List<Attempt> findByLesson(String value);

    List<Attempt> findByStudent(String value);

    List<Attempt> findByCourse(String value);
}
