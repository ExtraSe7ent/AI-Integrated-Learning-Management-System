package vn.edu.vju.lms.wrapper;

import java.util.List;

/** Kết nối agent AI qua dịch vụ MCP: the register the MCP service keeps here, and the lecturer's own view of it. */
public final class AgentWrappers {

    private AgentWrappers() {
    }

    public record CreateGrant(String userId, String clientId, String clientName, List<String> scopes, String refreshHash) {
    }

    public record Refresh(String refreshHash, String newRefreshHash, String clientId, List<String> scopes) {
    }

    public record Revoke(String grantId, String refreshHash, String clientId) {
    }

    /** Times are epoch seconds, as the MCP service uses them. */
    public record GrantView(String id, String userId, String clientId, String clientName, List<String> scopes,
            long createdAt, long expiresAt) {
    }

    /** backendToken is a short-lived LMS login for the grant's lecturer; it never leaves the MCP service. */
    public record Session(String userId, String clientId, List<String> scopes, long expiresAt, String backendToken) {
    }

    public record Rotated(String grantId, String userId, String clientId, List<String> scopes, long expiresAt) {
    }

    /** status: READY (MCP configured), DISABLED (no MCP address or key on this server). */
    public record ConnectionPage(String status, String mcpUrl, String manageUrl, List<GrantView> connections) {
    }
}
