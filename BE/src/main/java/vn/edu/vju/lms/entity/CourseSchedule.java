package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "course_schedules")
@Getter
@Setter
public class CourseSchedule {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String courseId;

    private Instant startAt;

    private Instant endAt;

    private String room;

    private String kind;

    private String topic;
}
