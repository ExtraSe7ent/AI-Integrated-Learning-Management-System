package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "enrollments")
@Getter
@Setter
public class Enrollment {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String courseId;

    @Column(length = 50)
    private String studentId;

    private Instant addedAt;
}
