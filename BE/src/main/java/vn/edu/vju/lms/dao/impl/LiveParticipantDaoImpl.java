package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILiveParticipantDao;
import vn.edu.vju.lms.entity.LiveParticipant;

@Repository
public class LiveParticipantDaoImpl extends HibernateGenericDao<String, LiveParticipant> implements ILiveParticipantDao {

    public LiveParticipantDaoImpl() {
        super(LiveParticipant.class);
    }

    @Override
    public List<LiveParticipant> findBySession(String value) {
        return where("sessionId", value, "e.joinedAt");
    }

    @Override
    public List<LiveParticipant> findByStudent(String value) {
        return where("studentId", value, "e.joinedAt");
    }
}
