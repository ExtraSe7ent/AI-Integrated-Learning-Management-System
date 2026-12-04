package vn.edu.vju.lms.service.impl;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.INotificationDao;
import vn.edu.vju.lms.entity.Notification;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.wrapper.OverviewWrappers.NotificationList;
import vn.edu.vju.lms.wrapper.OverviewWrappers.NotificationView;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final INotificationDao dao;

    public NotificationServiceImpl(INotificationDao dao) {
        this.dao = dao;
    }

    @Override
    @Transactional
    public void notify(String userId, String category, String message, String link) {
        if (userId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setId(UUID.randomUUID().toString());
        notification.setUserId(userId);
        notification.setCategory(category);
        notification.setMessage(message);
        notification.setLink(link);
        notification.setCreatedAt(Instant.now());
        dao.persist(notification);
    }

    @Override
    @Transactional
    public void notifyAll(Collection<String> userIds, String category, String message, String link) {
        userIds.forEach(id -> notify(id, category, message, link));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationList mine() {
        var items = dao.findByUser(UserPrincipal.current().id()).stream().limit(50)
                .map(n -> new NotificationView(n.getId(), n.getCategory(), n.getMessage(), n.getLink(), n.isReadFlag(),
                        n.getCreatedAt()))
                .toList();
        return new NotificationList((int) items.stream().filter(n -> !n.read()).count(), items);
    }

    @Override
    @Transactional
    public void markAllRead() {
        dao.findByUser(UserPrincipal.current().id()).forEach(n -> n.setReadFlag(true));
    }

    @Override
    @Transactional
    public void markRead(String id) {
        Notification notification = dao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo."));
        if (!notification.getUserId().equals(UserPrincipal.current().id())) {
            throw new ForbiddenOperationException("Bạn chỉ đọc được thông báo của mình.");
        }
        notification.setReadFlag(true);
    }
}
