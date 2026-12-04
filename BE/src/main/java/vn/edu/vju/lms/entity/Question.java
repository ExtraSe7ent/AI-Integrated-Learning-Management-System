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
@Table(name = "questions")
@Getter
@Setter
public class Question {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 10)
    private String phase;

    private int position;

    @Column(length = 10)
    private String type;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Convert(converter = JsonConverters.StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> options = new ArrayList<>();

    private Integer correctIndex;

    @Convert(converter = JsonConverters.NestedStringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<List<String>> blanks = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String sampleAnswer;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private double points;

    private Instant createdAt;

    @Column(length = 10)
    private String pendingAction;

    @Column(columnDefinition = "TEXT")
    private String pendingJson;
}
