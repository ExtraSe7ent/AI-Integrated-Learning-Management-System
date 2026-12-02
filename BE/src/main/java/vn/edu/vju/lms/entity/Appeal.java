package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "appeals")
@Getter
@Setter
public class Appeal {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String attemptId;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 64)
    private String courseId;

    @Column(length = 50)
    private String studentId;

    @Column(length = 50)
    private String lecturerId;

    @Column(length = 64)
    private String questionId;

    private int questionNumber;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(length = 20)
    private String status;

    private Double oldPoints;

    private Double newPoints;

    private Double maxPoints;

    private Double oldTotal;

    private Double newTotal;

    @Column(columnDefinition = "TEXT")
    private String response;

    private Instant createdAt;

    private Instant respondedAt;

    private String respondedBy;
}
