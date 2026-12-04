package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.edu.vju.lms.common.jpa.JsonConverters;

@Entity
@Table(name = "live_questions")
@Getter
@Setter
public class LiveQuestion {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String sessionId;

    private int position;

    @Column(length = 10)
    private String type;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Convert(converter = JsonConverters.StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> options = new ArrayList<>();

    @Convert(converter = JsonConverters.StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> correct = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private int seconds;
}
