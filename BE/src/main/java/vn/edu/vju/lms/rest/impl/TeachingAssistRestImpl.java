package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.TeachingAssistRest;
import vn.edu.vju.lms.service.TeachingAssistService;
import vn.edu.vju.lms.wrapper.AssistWrappers.CourseInsights;
import vn.edu.vju.lms.wrapper.AssistWrappers.EssayDraft;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReviewRequest;

@RestController
public class TeachingAssistRestImpl implements TeachingAssistRest {

    private final TeachingAssistService assist;

    public TeachingAssistRestImpl(TeachingAssistService assist) {
        this.assist = assist;
    }

    @Override
    public ResponseEntity<List<EssayDraft>> drafts(String courseId) {
        return ResponseEntity.ok(assist.drafts(courseId));
    }

    @Override
    public ResponseEntity<EssayDraft> approve(String attemptId, String questionId, ReviewRequest request) {
        return ResponseEntity.ok(assist.approve(attemptId, questionId, request));
    }

    @Override
    public ResponseEntity<CourseInsights> insights(String courseId) {
        return ResponseEntity.ok(assist.insights(courseId));
    }
}
