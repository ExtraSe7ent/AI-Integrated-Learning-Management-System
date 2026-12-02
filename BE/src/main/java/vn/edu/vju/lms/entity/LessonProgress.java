package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.edu.vju.lms.common.jpa.JsonConverters;

@Entity
@Table(name = "lesson_progress")
@Getter
@Setter
public class LessonProgress {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 64)
    private String courseId;

    @Column(length = 50)
    private String studentId;

    private int slidePage;

    private boolean slideDone;

    @Convert(converter = JsonConverters.StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> openedRefs = new ArrayList<>();

    private Instant lastAccessAt;
}
