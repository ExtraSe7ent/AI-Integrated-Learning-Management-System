package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

@Tag(name = "Hỏi trên lớp", description = "Giảng viên tạo và vận hành phiên (mục 3.7), sinh viên tham gia (mục 2.8)")
@RequestMapping("/api/live")
public interface LiveRest {

    @Operation(summary = "Danh sách phiên của giảng viên, lọc theo khóa học và khoảng thời gian")
    @PreAuthorize(LessonRest.LECTURER)
    @GetMapping("/sessions")
    ResponseEntity<List<LiveSessionRow>> sessions(@RequestParam(required = false) String courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to);

    @Operation(summary = "Tạo phiên, hệ thống cấp mã 6 số")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/sessions")
    ResponseEntity<LiveHostView> create(@Valid @RequestBody CreateLiveRequest request);

    @Operation(summary = "Màn điều khiển phiên: mã, sinh viên đã vào, câu hiện tại, bảng xếp hạng")
    @PreAuthorize(LessonRest.LECTURER)
    @GetMapping("/sessions/{sessionId}/host")
    ResponseEntity<LiveHostView> host(@PathVariable String sessionId);

    @Operation(summary = "Bắt đầu phiên")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/sessions/{sessionId}/start")
    ResponseEntity<LiveHostView> start(@PathVariable String sessionId);

    @Operation(summary = "Kết thúc phiên")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/sessions/{sessionId}/end")
    ResponseEntity<LiveHostView> end(@PathVariable String sessionId);

    @Operation(summary = "Kết quả phiên: tổng quan và từng câu")
    @PreAuthorize(LessonRest.LECTURER)
    @GetMapping("/sessions/{sessionId}/results")
    ResponseEntity<LiveResultView> results(@PathVariable String sessionId);

    @Operation(summary = "Tạo bằng AI: gợi ý câu hỏi cho phiên từ slide của bài")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/ai-suggestions")
    ResponseEntity<List<LiveQuestionView>> suggest(@Valid @RequestBody LiveAiRequest request);

    @Operation(summary = "Sinh viên nhập mã 6 số để tham gia")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/join")
    ResponseEntity<JoinResponse> join(@Valid @RequestBody JoinRequest request);

    @Operation(summary = "Trạng thái phiên phía sinh viên (gọi định kỳ)")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/sessions/{sessionId}/state")
    ResponseEntity<StudentLiveView> state(@PathVariable String sessionId);

    @Operation(summary = "Gửi đáp án cho câu đang mở")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/sessions/{sessionId}/answers")
    ResponseEntity<StudentLiveView> answer(@PathVariable String sessionId, @Valid @RequestBody LiveAnswerRequest request);
}
