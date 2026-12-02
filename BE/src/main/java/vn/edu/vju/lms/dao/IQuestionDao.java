package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Question;

public interface IQuestionDao extends IGenericDao<String, Question> {

    List<Question> findByLesson(String value);
}
