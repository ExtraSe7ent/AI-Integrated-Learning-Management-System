package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.MaterialFeedback;

public interface IMaterialFeedbackDao extends IGenericDao<String, MaterialFeedback> {

    List<MaterialFeedback> findByCourse(String value);

    List<MaterialFeedback> findByLesson(String value);

    List<MaterialFeedback> findByLeader(String value);

    List<MaterialFeedback> findByLecturer(String value);
}
