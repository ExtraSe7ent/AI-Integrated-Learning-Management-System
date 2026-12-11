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
import vn.edu.vju.lms.wrapper.AssistWrappers.CourseInsights;
import vn.edu.vju.lms.wrapper.AssistWrappers.EssayDraft;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReviewRequest;

@Tag(name = "Giảng viên · Hỗ trợ giảng dạy", description = "Duyệt điểm nháp tự luận do AI chấm và phân tích học tập")
@RequestMapping("/api/lecturer/assist")
@PreAuthorize("hasRole('LECTURER')")
public interface TeachingAssistRest {

    @Operation(summary = "Bài tự luận AI đã chấm nháp, chờ giảng viên duyệt")
    @GetMapping("/courses/{courseId}/essay-drafts")
    ResponseEntity<List<EssayDraft>> drafts(@PathVariable String courseId);

    @Operation(summary = "Duyệt và công bố điểm một câu tự luận (có thể sửa điểm, thêm nhận xét)")
    @PostMapping("/attempts/{attemptId}/questions/{questionId}/approve")
    ResponseEntity<EssayDraft> approve(@PathVariable String attemptId, @PathVariable String questionId,
            @Valid @RequestBody ReviewRequest request);

    @Operation(summary = "Nội dung cần củng cố theo tỉ lệ trả lời chưa đúng của từng câu hỏi")
    @GetMapping("/courses/{courseId}/insights")
    ResponseEntity<CourseInsights> insights(@PathVariable String courseId);
}
