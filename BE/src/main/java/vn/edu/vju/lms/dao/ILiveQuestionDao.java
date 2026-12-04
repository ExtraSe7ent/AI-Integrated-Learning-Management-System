package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LiveQuestion;

public interface ILiveQuestionDao extends IGenericDao<String, LiveQuestion> {

    List<LiveQuestion> findBySession(String value);
}
