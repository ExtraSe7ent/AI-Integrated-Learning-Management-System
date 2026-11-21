package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Gradebook;

@Tag(name = "Sổ điểm lớp")
@RequestMapping("/api/class-info/{classId}/gradebook")
public interface GradebookRest {

    @Operation(summary = "Danh sách sinh viên và điểm từng bài tập đã công bố của một lớp trong phạm vi của người dùng")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER','COURSE_LEADER','DEAN')")
    @GetMapping
    ResponseEntity<Gradebook> get(@PathVariable String classId);
}
