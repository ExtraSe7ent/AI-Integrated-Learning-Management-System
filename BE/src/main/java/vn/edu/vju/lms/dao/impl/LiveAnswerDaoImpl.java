package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILiveAnswerDao;
import vn.edu.vju.lms.entity.LiveAnswer;

@Repository
public class LiveAnswerDaoImpl extends HibernateGenericDao<String, LiveAnswer> implements ILiveAnswerDao {

    public LiveAnswerDaoImpl() {
        super(LiveAnswer.class);
    }

    @Override
    public List<LiveAnswer> findBySession(String value) {
        return where("sessionId", value, "e.answeredAt");
    }
}
