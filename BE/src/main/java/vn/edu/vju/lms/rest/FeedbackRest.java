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
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackBox;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackView;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FixedRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.TextRequest;

@Tag(name = "Góp ý học liệu", description = "Trưởng nhóm HP gửi và theo dõi góp ý, giảng viên xử lý (mục 3.10, 4.3, 4.4)")
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('LECTURER','COURSE_LEADER')")
public interface FeedbackRest {

    @Operation(summary = "Trưởng nhóm HP gửi góp ý cho giảng viên về slide, câu hỏi hoặc tài liệu")
    @PostMapping("/lessons/{lessonId}/feedback")
    ResponseEntity<FeedbackView> create(@PathVariable String lessonId, @Valid @RequestBody FeedbackRequest request);

    @Operation(summary = "Panel Góp ý của bài học")
    @GetMapping("/lessons/{lessonId}/feedback")
    ResponseEntity<List<FeedbackView>> forLesson(@PathVariable String lessonId);

    @Operation(summary = "Hộp thư Góp ý học liệu của giảng viên; tab: TODO, WAITING, CLOSED")
    @GetMapping("/courses/{courseId}/feedback")
    ResponseEntity<FeedbackBox> box(@PathVariable String courseId, @RequestParam(required = false) String tab);

    @Operation(summary = "Chi tiết góp ý kèm cuộc trao đổi")
    @GetMapping("/feedback/{feedbackId}")
    ResponseEntity<FeedbackView> get(@PathVariable String feedbackId);

    @Operation(summary = "Giảng viên giữ nguyên, bắt buộc nhập lý do")
    @PostMapping("/feedback/{feedbackId}/keep")
    ResponseEntity<FeedbackView> keep(@PathVariable String feedbackId, @Valid @RequestBody TextRequest request);

    @Operation(summary = "Giảng viên đã sửa, kèm bản đã sửa và ghi chú")
    @PostMapping("/feedback/{feedbackId}/fixed")
    ResponseEntity<FeedbackView> fixed(@PathVariable String feedbackId, @RequestBody FixedRequest request);

    @Operation(summary = "Trưởng nhóm trả lời giảng viên / gửi góp ý bổ sung (mở lại cho giảng viên)")
    @PostMapping("/feedback/{feedbackId}/reply")
    ResponseEntity<FeedbackView> reply(@PathVariable String feedbackId, @Valid @RequestBody TextRequest request);

    @Operation(summary = "Trưởng nhóm đồng ý / xác nhận đã ổn, đóng góp ý")
    @PostMapping("/feedback/{feedbackId}/close")
    ResponseEntity<FeedbackView> close(@PathVariable String feedbackId);

    @Operation(summary = "Trưởng nhóm mở lại góp ý đã đóng")
    @PostMapping("/feedback/{feedbackId}/reopen")
    ResponseEntity<FeedbackView> reopen(@PathVariable String feedbackId, @RequestBody(required = false) TextRequest request);

    @Operation(summary = "Nhắc giảng viên (tối đa một lần mỗi 24 giờ)")
    @PostMapping("/feedback/{feedbackId}/remind")
    ResponseEntity<FeedbackView> remind(@PathVariable String feedbackId);
}
