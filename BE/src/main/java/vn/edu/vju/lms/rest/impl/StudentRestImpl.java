package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.StudentRest;
import vn.edu.vju.lms.service.AppealService;
import vn.edu.vju.lms.service.AssessmentService;
import vn.edu.vju.lms.service.StudyService;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AnswersRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AttemptView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PostClassView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PreClassView;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOutline;
import vn.edu.vju.lms.wrapper.StudyWrappers.ProgressResult;
import vn.edu.vju.lms.wrapper.StudyWrappers.ResultsView;
import vn.edu.vju.lms.wrapper.StudyWrappers.SlideProgressRequest;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentLesson;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentOverview;

@RestController
public class StudentRestImpl implements StudentRest {

    private final StudyService study;
    private final AssessmentService assessment;
    private final AppealService appeals;

    public StudentRestImpl(StudyService study, AssessmentService assessment, AppealService appeals) {
        this.study = study;
        this.assessment = assessment;
        this.appeals = appeals;
    }

    @Override
    public ResponseEntity<StudentOverview> overview() {
        return ResponseEntity.ok(study.overview());
    }

    @Override
    public ResponseEntity<List<CourseCard>> courses(String q, String status, String semester) {
        return ResponseEntity.ok(study.courses(q, status, semester));
    }

    @Override
    public ResponseEntity<CourseOutline> outline(String courseId) {
        return ResponseEntity.ok(study.outline(courseId));
    }

    @Override
    public ResponseEntity<StudentLesson> lesson(String lessonId) {
        return ResponseEntity.ok(study.lesson(lessonId));
    }

    @Override
    public ResponseEntity<ProgressResult> slideProgress(String lessonId, SlideProgressRequest request) {
        return ResponseEntity.ok(study.slideProgress(lessonId, request.page()));
    }

    @Override
    public ResponseEntity<Void> openReference(String referenceId) {
        study.openReference(referenceId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<vn.edu.vju.lms.wrapper.LessonWrappers.WatchInfo> videoProgress(String referenceId,
            vn.edu.vju.lms.wrapper.StudyWrappers.VideoProgressRequest request) {
        return ResponseEntity.ok(study.videoProgress(referenceId, request));
    }

    @Override
    public ResponseEntity<PreClassView> preClass(String lessonId) {
        return ResponseEntity.ok(assessment.preClass(lessonId));
    }

    @Override
    public ResponseEntity<PreClassView> savePre(String lessonId, AnswersRequest request) {
        return ResponseEntity.ok(assessment.savePre(lessonId, request.answers()));
    }

    @Override
    public ResponseEntity<PreClassView> submitPre(String lessonId) {
        return ResponseEntity.ok(assessment.submitPre(lessonId));
    }

    @Override
    public ResponseEntity<PostClassView> postClass(String lessonId) {
        return ResponseEntity.ok(assessment.postClass(lessonId));
    }

    @Override
    public ResponseEntity<AttemptView> startPost(String lessonId) {
        return ResponseEntity.ok(assessment.startPost(lessonId));
    }

    @Override
    public ResponseEntity<AttemptView> attempt(String attemptId) {
        return ResponseEntity.ok(assessment.attempt(attemptId));
    }

    @Override
    public ResponseEntity<AttemptView> saveAnswers(String attemptId, AnswersRequest request) {
        return ResponseEntity.ok(assessment.saveAnswers(attemptId, request.answers()));
    }

    @Override
    public ResponseEntity<AttemptView> submit(String attemptId) {
        return ResponseEntity.ok(assessment.submit(attemptId));
    }

    @Override
    public ResponseEntity<AppealView> appeal(String attemptId, AppealRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appeals.create(attemptId, request));
    }

    @Override
    public ResponseEntity<AppealView> appealDetail(String appealId) {
        return ResponseEntity.ok(appeals.get(appealId));
    }

    @Override
    public ResponseEntity<ResultsView> results(String courseId) {
        return ResponseEntity.ok(study.results(courseId));
    }
}
