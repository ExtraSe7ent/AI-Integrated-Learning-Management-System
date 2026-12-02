package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.NotificationRest;
import vn.edu.vju.lms.service.NotificationService;
import vn.edu.vju.lms.wrapper.OverviewWrappers.NotificationList;

@RestController
public class NotificationRestImpl implements NotificationRest {

    private final NotificationService service;

    public NotificationRestImpl(NotificationService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<NotificationList> mine() {
        return ResponseEntity.ok(service.mine());
    }

    @Override
    public ResponseEntity<Void> readAll() {
        service.markAllRead();
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> read(String id) {
        service.markRead(id);
        return ResponseEntity.noContent().build();
    }
}
