package vn.edu.vju.lms.rest.impl;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.rest.AgentInternalRest;
import vn.edu.vju.lms.service.AgentGrantService;
import vn.edu.vju.lms.wrapper.AgentWrappers.CreateGrant;
import vn.edu.vju.lms.wrapper.AgentWrappers.GrantView;
import vn.edu.vju.lms.wrapper.AgentWrappers.Refresh;
import vn.edu.vju.lms.wrapper.AgentWrappers.Revoke;
import vn.edu.vju.lms.wrapper.AgentWrappers.Rotated;
import vn.edu.vju.lms.wrapper.AgentWrappers.Session;

@RestController
public class AgentInternalRestImpl implements AgentInternalRest {

    private final AgentGrantService service;
    private final LmsProperties properties;

    public AgentInternalRestImpl(AgentGrantService service, LmsProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @Override
    public ResponseEntity<Void> registerClient(String key, JsonNode body) {
        guard(key);
        service.registerClient(body.path("client_id").asText(null), body.toString());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Override
    public ResponseEntity<String> client(String key, String clientId) {
        guard(key);
        return service.client(clientId)
                .map(metadata -> ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(metadata))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<GrantView> createGrant(String key, CreateGrant body) {
        guard(key);
        return ResponseEntity.ok(service.createGrant(body.userId(), body.clientId(), body.clientName(), body.scopes(),
                body.refreshHash()));
    }

    @Override
    public ResponseEntity<Session> session(String key, String grantId) {
        guard(key);
        return service.session(grantId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<Rotated> refresh(String key, Refresh body) {
        guard(key);
        return service.rotate(body.refreshHash(), body.newRefreshHash(), body.clientId(), body.scopes())
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<Map<String, Integer>> revoke(String key, Revoke body) {
        guard(key);
        return ResponseEntity.ok(Map.of("revoked", service.revokeForClient(body.grantId(), body.refreshHash(), body.clientId()) ? 1 : 0));
    }

    @Override
    public ResponseEntity<Map<String, List<GrantView>>> grants(String key, String userId) {
        guard(key);
        return ResponseEntity.ok(Map.of("grants", service.grantsOf(userId)));
    }

    @Override
    public ResponseEntity<Map<String, Integer>> revokeOne(String key, String userId, String grantId) {
        guard(key);
        return ResponseEntity.ok(Map.of("revoked", service.revokeForUser(grantId, userId) ? 1 : 0));
    }

    @Override
    public ResponseEntity<Map<String, Integer>> revokeAll(String key, String userId) {
        guard(key);
        return ResponseEntity.ok(Map.of("revoked", service.revokeAllForUser(userId)));
    }

    /** The global catch-all would turn a ResponseStatusException into a 500. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> status(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).build();
    }

    private void guard(String key) {
        String expected = properties.getMcp().getInternalKey();
        if (expected == null || expected.length() < 32 || key == null
                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
