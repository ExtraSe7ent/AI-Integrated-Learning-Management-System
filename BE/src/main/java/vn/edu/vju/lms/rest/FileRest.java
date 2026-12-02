package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Tệp học liệu", description = "Slide và tài liệu chỉ tải được khi có quyền xem bài học")
@RequestMapping("/api/files")
@PreAuthorize("isAuthenticated()")
public interface FileRest {

    @Operation(summary = "Tệp slide của bài; pending=true để giảng viên xem bản thay chưa cập nhật")
    @GetMapping("/slides/{lessonId}")
    ResponseEntity<Resource> slide(@PathVariable String lessonId, @RequestParam(defaultValue = "false") boolean pending);

    @Operation(summary = "Tệp tài liệu tham khảo")
    @GetMapping("/references/{referenceId}")
    ResponseEntity<Resource> reference(@PathVariable String referenceId);
}
