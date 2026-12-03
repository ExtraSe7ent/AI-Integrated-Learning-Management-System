package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Where a student is in a video of the references (mục 2.10): resume position, furthest point and "Đã xem hết". */
@Entity
@Table(name = "video_watches", indexes = @Index(name = "ix_video_watch_ref_student", columnList = "referenceId,studentId", unique = true))
@Getter
@Setter
public class VideoWatch {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64, nullable = false)
    private String referenceId;

    @Column(length = 64, nullable = false)
    private String lessonId;

    @Column(length = 64, nullable = false)
    private String studentId;

    /** Last position in seconds, where the player resumes. */
    private int positionSeconds;

    /** Furthest point reached in seconds, used for "Đã xem 40%". */
    private int furthestSeconds;

    private boolean completed;

    private Instant updatedAt;
}
