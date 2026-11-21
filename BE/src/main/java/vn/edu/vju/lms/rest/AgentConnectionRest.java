package vn.edu.vju.lms.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.service.AgentConnectionService;

@RestController
@RequestMapping("/api/agent-connections")
@PreAuthorize("hasAnyRole('LECTURER','COURSE_LEADER')")
public class AgentConnectionRest {
    private final AgentConnectionService service;
    public AgentConnectionRest(AgentConnectionService service) { this.service=service; }
    @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<java.util.Map<String,String>> error(org.springframework.web.server.ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(java.util.Map.of("message",error.getReason()==null?"Không thể quản lý kết nối agent.":error.getReason()));
    }
    @GetMapping
    public AgentConnectionService.Settings get() { return service.settings(); }
    @DeleteMapping("/{id}")
    public AgentConnectionService.Revoked revoke(@PathVariable String id) { return service.revoke(id); }
    @PostMapping("/revoke-all")
    public AgentConnectionService.Revoked revokeAll() { return service.revokeAll(); }
}
