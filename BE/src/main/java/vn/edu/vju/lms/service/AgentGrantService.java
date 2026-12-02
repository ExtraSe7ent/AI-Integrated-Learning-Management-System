package vn.edu.vju.lms.service;

import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.wrapper.AgentWrappers.ConnectionPage;
import vn.edu.vju.lms.wrapper.AgentWrappers.GrantView;
import vn.edu.vju.lms.wrapper.AgentWrappers.Rotated;
import vn.edu.vju.lms.wrapper.AgentWrappers.Session;

/**
 * The durable record of which AI applications a lecturer connected through the MCP service. The MCP service keeps no
 * connection state of its own, so it can restart, sleep or move without anyone reconnecting. A grant expires after
 * lms.mcp.grant-idle-days without a refresh; the account's role and status are checked every time the grant is used,
 * so disabling a lecturer cuts every connection at once. Only lecturers and course leaders may connect.
 */
public interface AgentGrantService {

    void registerClient(String clientId, String metadata);

    Optional<String> client(String clientId);

    GrantView createGrant(String userId, String clientId, String clientName, List<String> scopes, String refreshHash);

    /** Empty when the grant is unknown, revoked, idle past its expiry, or its lecturer may no longer connect. */
    Optional<Session> session(String grantId);

    /** Replaces the refresh token and slides the idle window; requested scopes may narrow but never widen. */
    Optional<Rotated> rotate(String refreshHash, String newRefreshHash, String clientId, List<String> requestedScopes);

    /** RFC 7009 revocation by the application itself: only its own grants, by grant id or by refresh token. */
    boolean revokeForClient(String grantId, String refreshHash, String clientId);

    List<GrantView> grantsOf(String userId);

    boolean revokeForUser(String grantId, String userId);

    int revokeAllForUser(String userId);

    /** Trang "Kết nối agent AI" of the signed-in lecturer. */
    ConnectionPage myConnections();
}
