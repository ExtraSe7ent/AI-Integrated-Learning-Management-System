package vn.edu.vju.lms.service;

import java.util.Collection;
import vn.edu.vju.lms.wrapper.OverviewWrappers.NotificationList;

/** Chuông thông báo (mục 1.4). Other services call {@link #notify} when something concerns a user. */
public interface NotificationService {

    String COURSE = "Cập nhật từ khóa học";
    String FEEDBACK = "Góp ý học liệu";
    String APPEAL = "Phúc khảo";

    void notify(String userId, String category, String message, String link);

    void notifyAll(Collection<String> userIds, String category, String message, String link);

    NotificationList mine();

    void markAllRead();

    void markRead(String id);
}
