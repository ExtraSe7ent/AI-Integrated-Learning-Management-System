package vn.edu.vju.lms.rest.impl;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.rest.VideoRest;
import vn.edu.vju.lms.service.VideoService;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceUpdate;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLookup;

@RestController
public class VideoRestImpl implements VideoRest {

    private final VideoService service;

    public VideoRestImpl(VideoService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<VideoLookup> lookup(String url) {
        return ResponseEntity.ok(service.lookup(url));
    }

    @Override
    public ResponseEntity<ReferenceView> addLink(String lessonId, VideoLinkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addLink(lessonId, request));
    }

    @Override
    public ResponseEntity<ReferenceView> upload(String lessonId, MultipartFile file, String title, String description) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.upload(lessonId, file, title, description));
    }

    @Override
    public ResponseEntity<ReferenceView> reupload(String referenceId, MultipartFile file) {
        return ResponseEntity.ok(service.reupload(referenceId, file));
    }

    @Override
    public ResponseEntity<ReferenceView> update(String referenceId, ReferenceUpdate request) {
        return ResponseEntity.ok(service.update(referenceId, request));
    }
}
