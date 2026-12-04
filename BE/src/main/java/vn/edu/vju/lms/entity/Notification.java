package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "notifications")
@Getter
@Setter
public class Notification {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 50)
    private String userId;

    private String category;

    @Column(columnDefinition = "TEXT")
    private String message;

    private String link;

    @Column(name = "is_read")
    private boolean readFlag;

    private Instant createdAt;
}
