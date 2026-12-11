package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IReminderLogDao;
import vn.edu.vju.lms.entity.ReminderLog;

@Repository
public class ReminderLogDaoImpl extends HibernateGenericDao<String, ReminderLog> implements IReminderLogDao {

    public ReminderLogDaoImpl() {
        super(ReminderLog.class);
    }

    @Override
    public List<ReminderLog> findRecent() {
        return list("SELECT e FROM ReminderLog e ORDER BY e.createdAt DESC", java.util.Map.of());
    }

    @Override
    public List<ReminderLog> findByLesson(String lessonId) {
        return where("lessonId", lessonId, "e.createdAt DESC");
    }
}
