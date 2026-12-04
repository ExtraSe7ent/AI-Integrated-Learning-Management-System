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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

@Tag(name = "Sinh viên", description = "Tự học, bài tập trước/sau lớp, phúc khảo, kết quả học tập (mục 2.1 – 2.7, 2.9)")
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public interface StudentRest {

    @Operation(summary = "Học tập hôm nay: tiếp tục học và bài tập cần hoàn thành")
    @GetMapping("/overview")
    ResponseEntity<StudentOverview> overview();

    @Operation(summary = "Khóa học của tôi; status: ONGOING (Đang học), FINISHED (Đã hoàn thành), ALL")
    @GetMapping("/courses")
    ResponseEntity<List<CourseCard>> courses(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) String semester);

    @Operation(summary = "Nội dung bài học của khóa: các bài, hoạt động và tiến độ")
    @GetMapping("/courses/{courseId}/outline")
    ResponseEntity<CourseOutline> outline(@PathVariable String courseId);

    @Operation(summary = "Mở bài học: slide và tài liệu tham khảo")
    @GetMapping("/lessons/{lessonId}")
    ResponseEntity<StudentLesson> lesson(@PathVariable String lessonId);

    @Operation(summary = "Ghi nhận trang slide đã xem; xem tới trang cuối thì hoàn thành hoạt động")
    @PostMapping("/lessons/{lessonId}/slide-progress")
    ResponseEntity<ProgressResult> slideProgress(@PathVariable String lessonId, @Valid @RequestBody SlideProgressRequest request);

    @Operation(summary = "Ghi nhận đã mở một tài liệu tham khảo")
    @PostMapping("/references/{referenceId}/open")
    ResponseEntity<Void> openReference(@PathVariable String referenceId);

    @Operation(summary = "Ghi nhận vị trí đang xem video; xem đến cuối thì \"Đã xem hết\"")
    @PostMapping("/references/{referenceId}/video-progress")
    ResponseEntity<vn.edu.vju.lms.wrapper.LessonWrappers.WatchInfo> videoProgress(@PathVariable String referenceId,
            @Valid @RequestBody vn.edu.vju.lms.wrapper.StudyWrappers.VideoProgressRequest request);

    @Operation(summary = "Bài tập trước lớp")
    @GetMapping("/lessons/{lessonId}/pre-class")
    ResponseEntity<PreClassView> preClass(@PathVariable String lessonId);

    @Operation(summary = "Lưu đáp án bài tập trước lớp")
    @PutMapping("/lessons/{lessonId}/pre-class/answers")
    ResponseEntity<PreClassView> savePre(@PathVariable String lessonId, @Valid @RequestBody AnswersRequest request);

    @Operation(summary = "Nộp bài tập trước lớp")
    @PostMapping("/lessons/{lessonId}/pre-class/submit")
    ResponseEntity<PreClassView> submitPre(@PathVariable String lessonId);

    @Operation(summary = "Bài tập sau lớp: giới thiệu và tổng kết các lượt")
    @GetMapping("/lessons/{lessonId}/post-class")
    ResponseEntity<PostClassView> postClass(@PathVariable String lessonId);

    @Operation(summary = "Bắt đầu làm bài (hoặc làm lại); trả về lượt đang làm nếu có")
    @PostMapping("/lessons/{lessonId}/post-class/attempts")
    ResponseEntity<AttemptView> startPost(@PathVariable String lessonId);

    @Operation(summary = "Một lượt làm bài; sau khi nộp có chi tiết từng câu")
    @GetMapping("/attempts/{attemptId}")
    ResponseEntity<AttemptView> attempt(@PathVariable String attemptId);

    @Operation(summary = "Lưu tự động đáp án của lượt đang làm")
    @PutMapping("/attempts/{attemptId}/answers")
    ResponseEntity<AttemptView> saveAnswers(@PathVariable String attemptId, @Valid @RequestBody AnswersRequest request);

    @Operation(summary = "Nộp bài")
    @PostMapping("/attempts/{attemptId}/submit")
    ResponseEntity<AttemptView> submit(@PathVariable String attemptId);

    @Operation(summary = "Gửi yêu cầu phúc khảo lượt 1")
    @PostMapping("/attempts/{attemptId}/appeals")
    ResponseEntity<AppealView> appeal(@PathVariable String attemptId, @Valid @RequestBody AppealRequest request);

    @Operation(summary = "Xem phản hồi phúc khảo")
    @GetMapping("/appeals/{appealId}")
    ResponseEntity<AppealView> appealDetail(@PathVariable String appealId);

    @Operation(summary = "Kết quả học tập theo khóa học")
    @GetMapping("/results")
    ResponseEntity<ResultsView> results(@RequestParam(required = false) String courseId);
}
