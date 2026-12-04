package vn.edu.vju.lms.rest.impl;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.LiveRest;
import vn.edu.vju.lms.service.LiveService;
import vn.edu.vju.lms.wrapper.LiveWrappers.CreateLiveRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.JoinRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.JoinResponse;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAiRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAnswerRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveHostView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveQuestionView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveResultView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveSessionRow;
import vn.edu.vju.lms.wrapper.LiveWrappers.StudentLiveView;

@RestController
public class LiveRestImpl implements LiveRest {

    private final LiveService service;

    public LiveRestImpl(LiveService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<List<LiveSessionRow>> sessions(String courseId, Instant from, Instant to) {
        return ResponseEntity.ok(service.sessions(courseId, from, to));
    }

    @Override
    public ResponseEntity<LiveHostView> create(CreateLiveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @Override
    public ResponseEntity<LiveHostView> host(String sessionId) {
        return ResponseEntity.ok(service.host(sessionId));
    }

    @Override
    public ResponseEntity<LiveHostView> start(String sessionId) {
        return ResponseEntity.ok(service.start(sessionId));
    }

    @Override
    public ResponseEntity<LiveHostView> end(String sessionId) {
        return ResponseEntity.ok(service.end(sessionId));
    }

    @Override
    public ResponseEntity<LiveResultView> results(String sessionId) {
        return ResponseEntity.ok(service.results(sessionId));
    }

    @Override
    public ResponseEntity<List<LiveQuestionView>> suggest(LiveAiRequest request) {
        return ResponseEntity.ok(service.suggest(request));
    }

    @Override
    public ResponseEntity<JoinResponse> join(JoinRequest request) {
        return ResponseEntity.ok(service.join(request.code()));
    }

    @Override
    public ResponseEntity<StudentLiveView> state(String sessionId) {
        return ResponseEntity.ok(service.state(sessionId));
    }

    @Override
    public ResponseEntity<StudentLiveView> answer(String sessionId, LiveAnswerRequest request) {
        return ResponseEntity.ok(service.answer(sessionId, request));
    }
}
