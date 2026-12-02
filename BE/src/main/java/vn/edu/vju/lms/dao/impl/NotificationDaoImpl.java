package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.INotificationDao;
import vn.edu.vju.lms.entity.Notification;

@Repository
public class NotificationDaoImpl extends HibernateGenericDao<String, Notification> implements INotificationDao {

    public NotificationDaoImpl() {
        super(Notification.class);
    }

    @Override
    public List<Notification> findByUser(String value) {
        return where("userId", value, "e.createdAt DESC");
    }
}
