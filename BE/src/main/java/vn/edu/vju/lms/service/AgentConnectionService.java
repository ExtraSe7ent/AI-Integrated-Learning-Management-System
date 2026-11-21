package vn.edu.vju.lms.service;

import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.security.UserPrincipal;

/** What a lecturer sees on the "AI agent connections" page: the address to add and the connections to revoke. */
@Service
public class AgentConnectionService {
    public record Connection(String id, String clientName, List<String> scopes, long createdAt, long expiresAt) { }
    public record Settings(String status, String message, String mcpUrl, List<Connection> connections) { }
    public record Revoked(int revoked) { }
    private final LmsProperties properties;
    private final AgentGrantService grants;

    public AgentConnectionService(LmsProperties properties, AgentGrantService grants) {
        this.properties = properties; this.grants = grants;
    }

    public Settings settings() {
        String configured = properties.getMcp().getPublicUrl();
        if (configured == null || configured.isBlank()) {
            return new Settings("disabled", "Kết nối agent AI chưa được bật. Liên hệ người quản trị hệ thống.", null, List.of());
        }
        URI base;
        try {
            base = URI.create(configured.strip());
        } catch (IllegalArgumentException e) {
            return new Settings("disabled", "Địa chỉ dịch vụ agent AI chưa được cấu hình đúng. Liên hệ người quản trị.", null, List.of());
        }
        boolean origin = base.getHost() != null && base.getUserInfo() == null && base.getQuery() == null && base.getFragment() == null
                && (base.getPath() == null || base.getPath().isEmpty() || base.getPath().equals("/"));
        if (!origin || !List.of("http", "https").contains(base.getScheme())) {
            return new Settings("disabled", "Địa chỉ dịch vụ agent AI chưa được cấu hình đúng. Liên hệ người quản trị.", null, List.of());
        }
        boolean remote = "https".equals(base.getScheme());
        List<Connection> connections = grants.grantsOf(UserPrincipal.current().id()).stream()
                .map(g -> new Connection(g.id(), g.clientName(), g.scopes(), g.createdAt(), g.expiresAt())).toList();
        return new Settings(remote ? "ready" : "local",
                remote ? "" : "MCP đang chạy nội bộ. Người quản trị cần bật địa chỉ HTTPS để kết nối ứng dụng AI.",
                remote ? "https://" + base.getAuthority() + "/mcp" : null, connections);
    }

    public Revoked revoke(String id) {
        if (!grants.revokeForUser(id, UserPrincipal.current().id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy kết nối của bạn.");
        }
        return new Revoked(1);
    }

    public Revoked revokeAll() { return new Revoked(grants.revokeAllForUser(UserPrincipal.current().id())); }
}
