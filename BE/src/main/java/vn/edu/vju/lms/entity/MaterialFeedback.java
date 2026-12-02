package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "material_feedback")
@Getter
@Setter
public class MaterialFeedback {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String courseId;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 20)
    private String targetType;

    @Column(length = 64)
    private String targetId;

    private String targetLabel;

    @Column(length = 50)
    private String leaderId;

    @Column(length = 50)
    private String lecturerId;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(length = 20)
    private String status;

    @Column(length = 20)
    private String flag;

    private String revisedFileName;

    private boolean leaderUnread;

    private Instant seenByLecturerAt;

    private Instant lastRemindedAt;

    private Instant createdAt;

    private Instant updatedAt;
}
