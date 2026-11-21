package vn.edu.vju.lms.rest;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.service.AgentGrantService;
import vn.edu.vju.lms.service.AgentGrantService.GrantView;
import vn.edu.vju.lms.service.AgentGrantService.Rotated;
import vn.edu.vju.lms.service.AgentGrantService.Session;

/**
 * Called only by the MCP service, which keeps its OAuth clients and connections here. Authenticated by the shared
 * service key alone: without a configured key (32+ characters) or with a wrong one every path looks like it does not
 * exist. The web never reaches these paths and no lecturer token is accepted here.
 */
@RestController
@RequestMapping("/internal/agent")
public class AgentInternalRest {

    public record CreateGrant(String userId, String clientId, String clientName, List<String> scopes, String refreshHash) { }

    public record Refresh(String refreshHash, String newRefreshHash, String clientId, List<String> scopes) { }

    public record Revoke(String grantId, String refreshHash, String clientId) { }

    private static final String KEY = "X-LMS-MCP-Key";

    private final AgentGrantService service;
    private final LmsProperties properties;

    public AgentInternalRest(AgentGrantService service, LmsProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @PostMapping("/clients")
    public ResponseEntity<Void> registerClient(@RequestHeader(value = KEY, required = false) String key, @RequestBody JsonNode body) {
        guard(key);
        service.registerClient(body.path("client_id").asText(null), body.toString());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/clients/{clientId}")
    public ResponseEntity<String> client(@RequestHeader(value = KEY, required = false) String key, @PathVariable String clientId) {
        guard(key);
        return service.client(clientId).map(metadata -> ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(metadata))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/grants")
    public GrantView createGrant(@RequestHeader(value = KEY, required = false) String key, @RequestBody CreateGrant body) {
        guard(key);
        return service.createGrant(body.userId(), body.clientId(), body.clientName(), body.scopes(), body.refreshHash());
    }

    @PostMapping("/grants/{grantId}/session")
    public ResponseEntity<Session> session(@RequestHeader(value = KEY, required = false) String key, @PathVariable String grantId) {
        guard(key);
        return service.session(grantId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/refresh")
    public ResponseEntity<Rotated> refresh(@RequestHeader(value = KEY, required = false) String key, @RequestBody Refresh body) {
        guard(key);
        return service.rotate(body.refreshHash(), body.newRefreshHash(), body.clientId(), body.scopes()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/revoke")
    public Map<String, Integer> revoke(@RequestHeader(value = KEY, required = false) String key, @RequestBody Revoke body) {
        guard(key);
        return Map.of("revoked", service.revokeForClient(body.grantId(), body.refreshHash(), body.clientId()) ? 1 : 0);
    }

    @GetMapping("/users/{userId}/grants")
    public Map<String, List<GrantView>> grants(@RequestHeader(value = KEY, required = false) String key, @PathVariable String userId) {
        guard(key);
        return Map.of("grants", service.grantsOf(userId));
    }

    @DeleteMapping("/users/{userId}/grants/{grantId}")
    public Map<String, Integer> revokeOne(@RequestHeader(value = KEY, required = false) String key, @PathVariable String userId,
            @PathVariable String grantId) {
        guard(key);
        return Map.of("revoked", service.revokeForUser(grantId, userId) ? 1 : 0);
    }

    @PostMapping("/users/{userId}/revoke-all")
    public Map<String, Integer> revokeAll(@RequestHeader(value = KEY, required = false) String key, @PathVariable String userId) {
        guard(key);
        return Map.of("revoked", service.revokeAllForUser(userId));
    }

    /** The global catch-all would turn a ResponseStatusException into a 500. */
    @org.springframework.web.bind.annotation.ExceptionHandler(ResponseStatusException.class)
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
