package vn.edu.vju.lms.rest;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.AgentWrappers.CreateGrant;
import vn.edu.vju.lms.wrapper.AgentWrappers.GrantView;
import vn.edu.vju.lms.wrapper.AgentWrappers.Refresh;
import vn.edu.vju.lms.wrapper.AgentWrappers.Revoke;
import vn.edu.vju.lms.wrapper.AgentWrappers.Rotated;
import vn.edu.vju.lms.wrapper.AgentWrappers.Session;

/**
 * Called only by the MCP service (MCP/src/store.mjs), which keeps its OAuth clients and connections here.
 * Authenticated by the shared service key in X-LMS-MCP-Key alone: without a configured key (32+ characters) or with a
 * wrong one every path answers 404. No lecturer token is accepted here and the web never calls these paths.
 */
@Hidden
@RequestMapping("/internal/agent")
public interface AgentInternalRest {

    String KEY = "X-LMS-MCP-Key";

    @PostMapping("/clients")
    ResponseEntity<Void> registerClient(@RequestHeader(value = KEY, required = false) String key, @RequestBody JsonNode body);

    @GetMapping("/clients/{clientId}")
    ResponseEntity<String> client(@RequestHeader(value = KEY, required = false) String key, @PathVariable String clientId);

    @PostMapping("/grants")
    ResponseEntity<GrantView> createGrant(@RequestHeader(value = KEY, required = false) String key, @RequestBody CreateGrant body);

    @PostMapping("/grants/{grantId}/session")
    ResponseEntity<Session> session(@RequestHeader(value = KEY, required = false) String key, @PathVariable String grantId);

    @PostMapping("/refresh")
    ResponseEntity<Rotated> refresh(@RequestHeader(value = KEY, required = false) String key, @RequestBody Refresh body);

    @PostMapping("/revoke")
    ResponseEntity<Map<String, Integer>> revoke(@RequestHeader(value = KEY, required = false) String key, @RequestBody Revoke body);

    @GetMapping("/users/{userId}/grants")
    ResponseEntity<Map<String, List<GrantView>>> grants(@RequestHeader(value = KEY, required = false) String key,
            @PathVariable String userId);

    @DeleteMapping("/users/{userId}/grants/{grantId}")
    ResponseEntity<Map<String, Integer>> revokeOne(@RequestHeader(value = KEY, required = false) String key,
            @PathVariable String userId, @PathVariable String grantId);

    @PostMapping("/users/{userId}/revoke-all")
    ResponseEntity<Map<String, Integer>> revokeAll(@RequestHeader(value = KEY, required = false) String key,
            @PathVariable String userId);
}
