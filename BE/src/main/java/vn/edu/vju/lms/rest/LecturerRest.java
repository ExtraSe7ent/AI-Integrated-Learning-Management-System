package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

@Tag(name = "Giảng viên", description = "Tổng quan, khóa giảng dạy, theo dõi & bảng điểm, phúc khảo (mục 3.1, 3.2, 3.8, 3.9)")
@RequestMapping("/api/lecturer")
@PreAuthorize("hasAnyRole('LECTURER','COURSE_LEADER')")
public interface LecturerRest {

    @Operation(summary = "Giảng dạy hôm nay và việc đang chờ xử lý")
    @GetMapping("/overview")
    ResponseEntity<LecturerOverview> overview();

    @Operation(summary = "Khóa giảng dạy: chỉ các khóa bạn phụ trách")
    @GetMapping("/courses")
    ResponseEntity<List<CourseCard>> courses(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) String semester);

    @Operation(summary = "Theo dõi học tập của khóa: ba chỉ số và sinh viên cần chú ý")
    @GetMapping("/courses/{courseId}/tracking")
    ResponseEntity<TrackingView> tracking(@PathVariable String courseId);

    @Operation(summary = "Nhắc học một hoặc nhiều sinh viên")
    @PostMapping("/courses/{courseId}/remind")
    ResponseEntity<CountResult> remind(@PathVariable String courseId, @Valid @RequestBody RemindRequest request);

    @Operation(summary = "Bảng điểm của khóa học")
    @GetMapping("/courses/{courseId}/gradebook")
    ResponseEntity<GradebookView> gradebook(@PathVariable String courseId);

    @Operation(summary = "Chi tiết một sinh viên trong bảng điểm")
    @GetMapping("/courses/{courseId}/students/{studentId}")
    ResponseEntity<StudentDetail> student(@PathVariable String courseId, @PathVariable String studentId);

    @Operation(summary = "Câu tự luận chờ duyệt điểm AI chấm nháp")
    @GetMapping("/courses/{courseId}/essay-reviews")
    ResponseEntity<List<EssayReviewItem>> essayReviews(@PathVariable String courseId);

    @Operation(summary = "Duyệt điểm câu tự luận")
    @PostMapping("/attempts/{attemptId}/essay-approve")
    ResponseEntity<Void> approveEssay(@PathVariable String attemptId, @Valid @RequestBody EssayApproveRequest request);

    @Operation(summary = "Xem một bài làm của sinh viên")
    @GetMapping("/attempts/{attemptId}")
    ResponseEntity<AttemptView> attempt(@PathVariable String attemptId);

    @Operation(summary = "Yêu cầu phúc khảo; status: PENDING (Chờ xử lý), RESPONDED (Đã phản hồi), ALL")
    @GetMapping("/appeals")
    ResponseEntity<List<AppealView>> appeals(@RequestParam(required = false) String status);

    @Operation(summary = "Số yêu cầu phúc khảo đang chờ (số trên thanh bên)")
    @GetMapping("/appeals/pending-count")
    ResponseEntity<Integer> pendingAppeals();

    @Operation(summary = "Chi tiết yêu cầu phúc khảo")
    @GetMapping("/appeals/{appealId}")
    ResponseEntity<AppealView> appeal(@PathVariable String appealId);

    @Operation(summary = "Chấm lại và gửi phản hồi phúc khảo")
    @PostMapping("/appeals/{appealId}/respond")
    ResponseEntity<AppealView> respond(@PathVariable String appealId, @Valid @RequestBody AppealResponseRequest request);
}
