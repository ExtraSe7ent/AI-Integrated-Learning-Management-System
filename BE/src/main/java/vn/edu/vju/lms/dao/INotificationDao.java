package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.Notification;

public interface INotificationDao extends IGenericDao<String, Notification> {

    List<Notification> findByUser(String value);
}
