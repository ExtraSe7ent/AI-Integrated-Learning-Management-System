package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "reference_items")
@Getter
@Setter
public class ReferenceItem {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String lessonId;

    @Column(length = 10)
    private String kind;

    private String title;

    @Column(length = 1000)
    private String url;

    private String fileName;

    private String filePath;

    private Long fileSize;

    private String mime;

    private Instant createdAt;

    @Column(length = 10)
    private String pendingAction;
}
