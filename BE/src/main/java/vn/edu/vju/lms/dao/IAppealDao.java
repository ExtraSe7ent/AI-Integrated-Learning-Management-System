package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Appeal;

public interface IAppealDao extends IGenericDao<String, Appeal> {

    List<Appeal> findByLecturer(String value);

    List<Appeal> findByAttempt(String value);

    List<Appeal> findByStudent(String value);
}
