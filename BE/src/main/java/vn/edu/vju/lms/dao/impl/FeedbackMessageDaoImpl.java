package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IFeedbackMessageDao;
import vn.edu.vju.lms.entity.FeedbackMessage;

@Repository
public class FeedbackMessageDaoImpl extends HibernateGenericDao<String, FeedbackMessage> implements IFeedbackMessageDao {

    public FeedbackMessageDaoImpl() {
        super(FeedbackMessage.class);
    }

    @Override
    public List<FeedbackMessage> findByFeedback(String value) {
        return where("feedbackId", value, "e.createdAt");
    }
}
