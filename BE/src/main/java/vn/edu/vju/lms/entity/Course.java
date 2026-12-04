package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "courses")
@Getter
@Setter
public class Course {

    @Id
    @Column(length = 64)
    private String id;

    private String code;

    private String name;

    private Integer credits;

    private String semester;

    @Column(length = 50)
    private String lecturerId;

    @Column(length = 50)
    private String leaderId;

    @Column(length = 20)
    private String status;

    private Instant createdAt;
}
