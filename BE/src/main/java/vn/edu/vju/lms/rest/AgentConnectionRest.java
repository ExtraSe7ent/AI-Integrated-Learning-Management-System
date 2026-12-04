package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.AgentWrappers.ConnectionPage;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;

@Tag(name = "Kết nối agent AI", description = "Giảng viên xem link MCP, các ứng dụng AI đã kết nối và thu hồi")
@RequestMapping("/api/agent-connections")
@PreAuthorize("hasAnyRole('LECTURER','COURSE_LEADER')")
public interface AgentConnectionRest {

    @Operation(summary = "Link MCP để thêm vào ứng dụng AI và các kết nối đang hoạt động của tôi")
    @GetMapping
    ResponseEntity<ConnectionPage> mine();

    @Operation(summary = "Thu hồi một kết nối")
    @DeleteMapping("/{grantId}")
    ResponseEntity<CountResult> revoke(@PathVariable String grantId);

    @Operation(summary = "Thu hồi tất cả kết nối của tôi")
    @PostMapping("/revoke-all")
    ResponseEntity<CountResult> revokeAll();
}
