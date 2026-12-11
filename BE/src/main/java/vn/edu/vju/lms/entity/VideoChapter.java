package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "video_chapters")
@Getter
@Setter
public class VideoChapter {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String referenceId;

    private int startSeconds;

    @Column(length = 255)
    private String title;

    @Column(length = 4000)
    private String content;

    @Column(length = 4000)
    private String example;
}
