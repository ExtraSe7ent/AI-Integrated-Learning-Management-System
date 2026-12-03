package vn.edu.vju.lms.service;

import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.service.LessonService.FileDownload;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceUpdate;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLookup;

/**
 * Videos in the lesson references (mục 3.11): a YouTube or Vimeo link, or an uploaded MP4 / MOV / WebM that is
 * processed before students can watch it (mục 2.10). Like files, a video added to a published lesson waits for
 * "Cập nhật".
 */
public interface VideoService {

    VideoLookup lookup(String url);

    ReferenceView addLink(String lessonId, VideoLinkRequest request);

    ReferenceView upload(String lessonId, MultipartFile file, String title, String description);

    /** "Tải lại": a new file for a video whose processing failed. */
    ReferenceView reupload(String referenceId, MultipartFile file);

    /** Display name and description, while the video is new (draft lesson or not yet applied). */
    ReferenceView update(String referenceId, ReferenceUpdate request);

    /** The uploaded video for a signed address issued with the lesson (supports HTTP Range for seeking). */
    FileDownload stream(String referenceId, String token);
}
