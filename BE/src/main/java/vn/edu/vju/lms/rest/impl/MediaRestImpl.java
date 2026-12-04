package vn.edu.vju.lms.rest.impl;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.MediaRest;
import vn.edu.vju.lms.service.LessonService.FileDownload;
import vn.edu.vju.lms.service.VideoService;

@RestController
public class MediaRestImpl implements MediaRest {

    private final VideoService service;

    public MediaRestImpl(VideoService service) {
        this.service = service;
    }

    /** Spring answers a Range request for a Resource body with 206 Partial Content, so the player can seek. */
    @Override
    public ResponseEntity<Resource> video(String referenceId, String token) {
        FileDownload file = service.stream(referenceId, token);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.mime()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }
}
