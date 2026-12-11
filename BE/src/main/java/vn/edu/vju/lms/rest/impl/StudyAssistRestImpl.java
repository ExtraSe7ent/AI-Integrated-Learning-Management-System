package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.StudyAssistRest;
import vn.edu.vju.lms.service.StudyAssistService;
import vn.edu.vju.lms.wrapper.AssistWrappers.AskRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeSet;
import vn.edu.vju.lms.wrapper.AssistWrappers.TutorAnswer;

@RestController
public class StudyAssistRestImpl implements StudyAssistRest {

    private final StudyAssistService assist;

    public StudyAssistRestImpl(StudyAssistService assist) {
        this.assist = assist;
    }

    @Override
    public ResponseEntity<TutorAnswer> ask(String lessonId, AskRequest request) {
        return ResponseEntity.ok(assist.ask(lessonId, request.question()));
    }

    @Override
    public ResponseEntity<PracticeSet> practice(String lessonId, PracticeRequest request) {
        return ResponseEntity.ok(assist.practice(lessonId, request));
    }
}
