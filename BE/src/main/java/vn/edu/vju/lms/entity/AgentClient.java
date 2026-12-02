package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** An AI application that registered itself with the MCP service (OAuth dynamic client registration). */
@Entity
@Table(name = "agent_clients")
@Getter
@Setter
public class AgentClient {

    @Id
    @Column(length = 128)
    private String id;

    /** The registration document exactly as the client sent it (it may hold a client secret), encrypted at rest. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String metadata;

    /** Epoch seconds. */
    @Column(name = "created_at", nullable = false)
    private long createdAt;
}
