package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILiveQuestionDao;
import vn.edu.vju.lms.entity.LiveQuestion;

@Repository
public class LiveQuestionDaoImpl extends HibernateGenericDao<String, LiveQuestion> implements ILiveQuestionDao {

    public LiveQuestionDaoImpl() {
        super(LiveQuestion.class);
    }

    @Override
    public List<LiveQuestion> findBySession(String value) {
        return where("sessionId", value, "e.position");
    }
}
