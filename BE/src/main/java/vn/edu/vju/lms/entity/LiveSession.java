package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "live_sessions")
@Getter
@Setter
public class LiveSession {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 6)
    private String code;

    @Column(length = 64)
    private String courseId;

    @Column(length = 64)
    private String lessonId;

    private String title;

    @Column(length = 20)
    private String status;

    private String createdBy;

    private Instant createdAt;

    private Instant scheduledAt;

    private Instant startedAt;

    private Instant endedAt;
}
