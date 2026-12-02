package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.LecturerRest;
import vn.edu.vju.lms.service.AppealService;
import vn.edu.vju.lms.service.AssessmentService;
import vn.edu.vju.lms.service.TrackingService;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealResponseRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AttemptView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.EssayApproveRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.EssayReviewItem;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.TrackingWrappers.GradebookView;
import vn.edu.vju.lms.wrapper.TrackingWrappers.LecturerOverview;
import vn.edu.vju.lms.wrapper.TrackingWrappers.RemindRequest;
import vn.edu.vju.lms.wrapper.TrackingWrappers.StudentDetail;
import vn.edu.vju.lms.wrapper.TrackingWrappers.TrackingView;

@RestController
public class LecturerRestImpl implements LecturerRest {

    private final TrackingService tracking;
    private final AssessmentService assessment;
    private final AppealService appeals;

    public LecturerRestImpl(TrackingService tracking, AssessmentService assessment, AppealService appeals) {
        this.tracking = tracking;
        this.assessment = assessment;
        this.appeals = appeals;
    }

    @Override
    public ResponseEntity<LecturerOverview> overview() {
        return ResponseEntity.ok(tracking.overview());
    }

    @Override
    public ResponseEntity<List<CourseCard>> courses(String q, String status, String semester) {
        return ResponseEntity.ok(tracking.courses(q, status, semester));
    }

    @Override
    public ResponseEntity<TrackingView> tracking(String courseId) {
        return ResponseEntity.ok(tracking.tracking(courseId));
    }

    @Override
    public ResponseEntity<CountResult> remind(String courseId, RemindRequest request) {
        return ResponseEntity.ok(tracking.remind(courseId, request.studentIds()));
    }

    @Override
    public ResponseEntity<GradebookView> gradebook(String courseId) {
        return ResponseEntity.ok(tracking.gradebook(courseId));
    }

    @Override
    public ResponseEntity<StudentDetail> student(String courseId, String studentId) {
        return ResponseEntity.ok(tracking.student(courseId, studentId));
    }

    @Override
    public ResponseEntity<List<EssayReviewItem>> essayReviews(String courseId) {
        return ResponseEntity.ok(assessment.essayReviews(courseId));
    }

    @Override
    public ResponseEntity<Void> approveEssay(String attemptId, EssayApproveRequest request) {
        assessment.approveEssay(attemptId, request.questionId(), request.points());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<AttemptView> attempt(String attemptId) {
        return ResponseEntity.ok(assessment.attempt(attemptId));
    }

    @Override
    public ResponseEntity<List<AppealView>> appeals(String status) {
        return ResponseEntity.ok(appeals.lecturerAppeals(status));
    }

    @Override
    public ResponseEntity<Integer> pendingAppeals() {
        return ResponseEntity.ok(appeals.pendingCount());
    }

    @Override
    public ResponseEntity<AppealView> appeal(String appealId) {
        return ResponseEntity.ok(appeals.get(appealId));
    }

    @Override
    public ResponseEntity<AppealView> respond(String appealId, AppealResponseRequest request) {
        return ResponseEntity.ok(appeals.respond(appealId, request));
    }
}
