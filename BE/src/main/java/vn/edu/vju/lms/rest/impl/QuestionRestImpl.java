package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.QuestionRest;
import vn.edu.vju.lms.service.QuestionService;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;
import vn.edu.vju.lms.wrapper.LessonWrappers.ScheduleRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.AiSuggestRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionBatch;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionGroups;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionView;

@RestController
public class QuestionRestImpl implements QuestionRest {

    private final QuestionService service;

    public QuestionRestImpl(QuestionService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<QuestionGroups> list(String lessonId) {
        return ResponseEntity.ok(service.list(lessonId));
    }

    @Override
    public ResponseEntity<QuestionView> create(String lessonId, QuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(lessonId, request));
    }

    @Override
    public ResponseEntity<List<QuestionView>> createAll(String lessonId, QuestionBatch batch) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAll(lessonId, batch.questions()));
    }

    @Override
    public ResponseEntity<QuestionView> update(String questionId, QuestionRequest request) {
        return ResponseEntity.ok(service.update(questionId, request));
    }

    @Override
    public ResponseEntity<Void> delete(String questionId) {
        service.delete(questionId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<PhaseSettings> schedule(String lessonId, ScheduleRequest request) {
        return ResponseEntity.ok(service.schedule(lessonId, request));
    }

    @Override
    public ResponseEntity<List<QuestionView>> suggest(String lessonId, AiSuggestRequest request) {
        return ResponseEntity.ok(service.suggest(lessonId, request));
    }
}
