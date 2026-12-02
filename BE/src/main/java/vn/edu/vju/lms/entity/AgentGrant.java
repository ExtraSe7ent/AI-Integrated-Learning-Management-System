package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A lecturer's permission for one AI application. Only SHA-256 hashes of refresh tokens are stored; times are epoch
 * seconds. expiresAt slides forward on every refresh, so a grant dies after the configured idle period.
 */
@Entity
@Table(name = "agent_grants", indexes = {
        @Index(name = "idx_agent_grants_refresh", columnList = "refresh_hash"),
        @Index(name = "idx_agent_grants_user", columnList = "user_id")})
@Getter
@Setter
public class AgentGrant {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "user_id", nullable = false, length = 50)
    private String userId;

    @Column(name = "client_id", nullable = false, length = 128)
    private String clientId;

    @Column(name = "client_name", nullable = false, length = 200)
    private String clientName;

    /** Space-separated OAuth scopes. */
    @Column(nullable = false, length = 400)
    private String scopes;

    @Column(name = "refresh_hash", nullable = false, length = 64)
    private String refreshHash;

    /** The previous refresh token stays usable for a short grace so a lost response does not strand the client. */
    @Column(name = "prev_refresh_hash", length = 64)
    private String prevRefreshHash;

    @Column(name = "prev_valid_until")
    private Long prevValidUntil;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    @Column(name = "last_used_at")
    private Long lastUsedAt;

    @Column(name = "expires_at", nullable = false)
    private long expiresAt;
}
