package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import vn.edu.vju.lms.common.jpa.JsonConverters;

@Entity
@Table(name = "attempts")
@Getter
@Setter
public class Attempt {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 64)
    private String courseId;

    @Column(length = 50)
    private String studentId;

    @Column(length = 10)
    private String phase;

    @Column(name = "attempt_number")
    private int number;

    private Instant startedAt;

    private Instant deadlineAt;

    private Instant submittedAt;

    private boolean autoSubmitted;

    @Convert(converter = JsonConverters.AnswerMapConverter.class)
    @Column(columnDefinition = "TEXT")
    private Map<String, List<String>> answers = new LinkedHashMap<>();

    @Convert(converter = JsonConverters.GradeMapConverter.class)
    @Column(columnDefinition = "TEXT")
    private Map<String, GradeItem> results = new LinkedHashMap<>();

    private Double score;

    private Double maxScore;

    private boolean pendingReview;
}
