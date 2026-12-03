package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Served without the login header: the signed token in the address is the permission (MediaTokenService). */
@Tag(name = "Phát video", description = "Video tải lên, phát bằng địa chỉ có chữ ký do trang bài học cấp")
@RequestMapping("/api/media")
public interface MediaRest {

    @Operation(summary = "Phát video tải lên; hỗ trợ Range để tua")
    @GetMapping("/videos/{referenceId}")
    ResponseEntity<Resource> video(@PathVariable String referenceId, @RequestParam String token);
}
