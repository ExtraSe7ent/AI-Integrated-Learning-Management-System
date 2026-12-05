package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "lessons")
@Getter
@Setter
public class Lesson {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String courseId;

    private String title;

    private int position;

    @Column(length = 20)
    private String status;

    private Instant createdAt;

    private Instant updatedAt;

    private Instant publishedAt;

    private String slideFileName;

    private String slidePath;

    private Integer slidePages;

    private Long slideSize;

    private String pendingSlideFileName;

    private String pendingSlidePath;

    private Integer pendingSlidePages;

    private Long pendingSlideSize;

    private Instant preOpenAt;

    private Instant preCloseAt;

    private Instant postOpenAt;

    private Instant postCloseAt;

    private String postTitle;

    private Integer postDurationMinutes;

    @Column(length = 4000)
    private String slideDescription;

    @Column(columnDefinition = "TEXT")
    private String pendingSlideDescriptionJson;

    @Column(columnDefinition = "TEXT")
    private String pendingScheduleJson;
}
