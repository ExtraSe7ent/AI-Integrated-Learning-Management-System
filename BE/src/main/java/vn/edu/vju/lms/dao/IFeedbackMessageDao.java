package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.FeedbackMessage;

public interface IFeedbackMessageDao extends IGenericDao<String, FeedbackMessage> {

    List<FeedbackMessage> findByFeedback(String value);
}
