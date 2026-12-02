package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.OverviewWrappers.NotificationList;

@Tag(name = "Thông báo", description = "Chuông thông báo (mục 1.4)")
@RequestMapping("/api/notifications")
public interface NotificationRest {

    @Operation(summary = "Thông báo của tôi, mới nhất trước")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    ResponseEntity<NotificationList> mine();

    @Operation(summary = "Đánh dấu tất cả đã đọc")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/read-all")
    ResponseEntity<Void> readAll();

    @Operation(summary = "Đánh dấu một thông báo đã đọc")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/read")
    ResponseEntity<Void> read(@PathVariable String id);
}
