package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "feedback_messages")
@Getter
@Setter
public class FeedbackMessage {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String feedbackId;

    @Column(length = 50)
    private String authorId;

    @Column(length = 20)
    private String kind;

    @Column(columnDefinition = "TEXT")
    private String content;

    private Instant createdAt;
}
