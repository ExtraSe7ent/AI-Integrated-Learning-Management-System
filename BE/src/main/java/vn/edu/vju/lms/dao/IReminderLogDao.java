package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.ReminderLog;

public interface IReminderLogDao extends IGenericDao<String, ReminderLog> {

    /** Newest first. */
    List<ReminderLog> findRecent();

    List<ReminderLog> findByLesson(String lessonId);
}
