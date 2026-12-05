package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "slide_page_descriptions")
@Getter
@Setter
public class SlidePageDescription {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String lessonId;

    private int page;

    @Column(length = 255)
    private String title;

    @Column(length = 4000)
    private String content;

    @Column(length = 2000)
    private String example;
}
