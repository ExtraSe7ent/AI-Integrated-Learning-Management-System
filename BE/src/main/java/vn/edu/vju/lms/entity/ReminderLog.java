package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * One deadline reminder ("Nhắc hạn học tập"). A student gets at most one record per lesson phase and channel, so a
 * repeated scan never nags twice. channel: SYSTEM (chuông thông báo) or EMAIL; status: RECORDED, SENT or SIMULATED
 * (no mail server configured).
 */
@Entity
@Table(name = "reminder_logs",
        uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "lessonId", "phase", "channel"}))
@Getter
@Setter
public class ReminderLog {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 50)
    private String studentId;

    @Column(length = 64)
    private String courseId;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 10)
    private String phase;

    @Column(length = 10)
    private String channel;

    @Column(length = 12)
    private String status;

    private Instant deadlineAt;

    private Instant createdAt;
}
