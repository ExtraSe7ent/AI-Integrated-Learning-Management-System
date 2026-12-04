package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * A reference of a lesson: FILE, LINK or VIDEO (mục 3.4, 3.11). A video comes from a YouTube or Vimeo link or is
 * uploaded; an uploaded video is checked in the background and students only see it once it is READY.
 */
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

    /** YOUTUBE, VIMEO or UPLOAD (videos only). */
    @Column(length = 10)
    private String videoSource;

    /** The provider's video id for YOUTUBE and VIMEO. */
    @Column(length = 64)
    private String videoId;

    @Column(length = 1000)
    private String thumbnailUrl;

    private Integer durationSeconds;

    /** READY, PROCESSING or FAILED (videos only). */
    @Column(length = 12)
    private String videoStatus;

    /** Why processing failed, shown to the lecturer. */
    private String statusMessage;

    @Column(length = 2000)
    private String description;

    /** Account id of the lecturer who added the reference. */
    @Column(length = 64)
    private String createdBy;
}
