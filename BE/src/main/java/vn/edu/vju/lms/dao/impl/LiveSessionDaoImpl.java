package vn.edu.vju.lms.dao.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILiveSessionDao;
import vn.edu.vju.lms.entity.LiveSession;

@Repository
public class LiveSessionDaoImpl extends HibernateGenericDao<String, LiveSession> implements ILiveSessionDao {

    public LiveSessionDaoImpl() {
        super(LiveSession.class);
    }

    @Override
    public List<LiveSession> findByCreator(String value) {
        return where("createdBy", value, "e.createdAt DESC");
    }

    @Override
    public Optional<LiveSession> findByCode(String value) {
        return single("SELECT e FROM LiveSession e WHERE e.code = :value ORDER BY e.createdAt DESC", Map.of("value", value));
    }

    @Override
    public List<LiveSession> findByCourse(String value) {
        return where("courseId", value, "e.createdAt DESC");
    }
}
