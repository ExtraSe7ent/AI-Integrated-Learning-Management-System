package vn.edu.vju.lms.rest.impl;

import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.FileRest;
import vn.edu.vju.lms.service.LessonService;
import vn.edu.vju.lms.service.LessonService.FileDownload;

@RestController
public class FileRestImpl implements FileRest {

    private final LessonService service;

    public FileRestImpl(LessonService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<Resource> slide(String lessonId, boolean pending) {
        return serve(service.slideFile(lessonId, pending));
    }

    @Override
    public ResponseEntity<Resource> reference(String referenceId) {
        return serve(service.referenceFile(referenceId));
    }

    private static ResponseEntity<Resource> serve(FileDownload file) {
        MediaType type;
        try {
            type = MediaType.parseMediaType(file.mime() == null ? "application/octet-stream" : file.mime());
        } catch (IllegalArgumentException e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(file.fileName() == null ? "tep" : file.fileName(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(file.resource());
    }
}
