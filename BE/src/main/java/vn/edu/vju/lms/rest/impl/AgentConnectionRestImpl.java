package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.rest.AgentConnectionRest;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.service.AgentGrantService;
import vn.edu.vju.lms.wrapper.AgentWrappers.ConnectionPage;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;

@RestController
public class AgentConnectionRestImpl implements AgentConnectionRest {

    private final AgentGrantService service;

    public AgentConnectionRestImpl(AgentGrantService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<ConnectionPage> mine() {
        return ResponseEntity.ok(service.myConnections());
    }

    @Override
    public ResponseEntity<CountResult> revoke(String grantId) {
        if (!service.revokeForUser(grantId, UserPrincipal.current().id())) {
            throw new ResourceNotFoundException("Không tìm thấy kết nối.");
        }
        return ResponseEntity.ok(new CountResult(1, "Đã thu hồi kết nối"));
    }

    @Override
    public ResponseEntity<CountResult> revokeAll() {
        int count = service.revokeAllForUser(UserPrincipal.current().id());
        return ResponseEntity.ok(new CountResult(count, "Đã thu hồi " + count + " kết nối"));
    }
}
