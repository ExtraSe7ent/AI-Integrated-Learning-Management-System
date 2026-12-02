package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.FeedbackRest;
import vn.edu.vju.lms.service.FeedbackService;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackBox;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackView;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FixedRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.TextRequest;

@RestController
public class FeedbackRestImpl implements FeedbackRest {

    private final FeedbackService service;

    public FeedbackRestImpl(FeedbackService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<FeedbackView> create(String lessonId, FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(lessonId, request));
    }

    @Override
    public ResponseEntity<List<FeedbackView>> forLesson(String lessonId) {
        return ResponseEntity.ok(service.forLesson(lessonId));
    }

    @Override
    public ResponseEntity<FeedbackBox> box(String courseId, String tab) {
        return ResponseEntity.ok(service.box(courseId, tab));
    }

    @Override
    public ResponseEntity<FeedbackView> get(String feedbackId) {
        return ResponseEntity.ok(service.get(feedbackId));
    }

    @Override
    public ResponseEntity<FeedbackView> keep(String feedbackId, TextRequest request) {
        return ResponseEntity.ok(service.keep(feedbackId, request.content()));
    }

    @Override
    public ResponseEntity<FeedbackView> fixed(String feedbackId, FixedRequest request) {
        return ResponseEntity.ok(service.fixed(feedbackId, request));
    }

    @Override
    public ResponseEntity<FeedbackView> reply(String feedbackId, TextRequest request) {
        return ResponseEntity.ok(service.reply(feedbackId, request.content()));
    }

    @Override
    public ResponseEntity<FeedbackView> close(String feedbackId) {
        return ResponseEntity.ok(service.close(feedbackId));
    }

    @Override
    public ResponseEntity<FeedbackView> reopen(String feedbackId, TextRequest request) {
        return ResponseEntity.ok(service.reopen(feedbackId, request == null ? null : request.content()));
    }

    @Override
    public ResponseEntity<FeedbackView> remind(String feedbackId) {
        return ResponseEntity.ok(service.remind(feedbackId));
    }
}
