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
@Table(name = "live_answers")
@Getter
@Setter
public class LiveAnswer {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String sessionId;

    @Column(length = 64)
    private String questionId;

    @Column(length = 50)
    private String studentId;

    @Convert(converter = JsonConverters.StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> answer = new ArrayList<>();

    private boolean correct;

    private int points;

    private long responseMs;

    private Instant answeredAt;
}
