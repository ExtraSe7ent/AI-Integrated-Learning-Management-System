package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;
import vn.edu.vju.lms.wrapper.LessonWrappers.ScheduleRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.AiSuggestRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionBatch;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionGroups;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionView;

@Tag(name = "Câu hỏi", description = "Soạn câu hỏi trước giờ học và sau giờ học, hẹn giờ mở/đóng, tạo bằng AI (mục 3.5)")
@RequestMapping("/api")
public interface QuestionRest {

    @Operation(summary = "Câu hỏi của bài, chia hai nhóm Trước giờ học và Sau giờ học")
    @PreAuthorize(LessonRest.STAFF)
    @GetMapping("/lessons/{lessonId}/questions")
    ResponseEntity<QuestionGroups> list(@PathVariable String lessonId);

    @Operation(summary = "Thêm câu hỏi (Trắc nghiệm, Điền từ, Tự luận)")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/lessons/{lessonId}/questions")
    ResponseEntity<QuestionView> create(@PathVariable String lessonId, @Valid @RequestBody QuestionRequest request);

    @Operation(summary = "Thêm nhiều câu hỏi cùng lúc: lưu tất cả hoặc không lưu câu nào")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/lessons/{lessonId}/questions/batch")
    ResponseEntity<List<QuestionView>> createAll(@PathVariable String lessonId, @Valid @RequestBody QuestionBatch batch);

    @Operation(summary = "Sửa câu hỏi")
    @PreAuthorize(LessonRest.LECTURER)
    @PutMapping("/questions/{questionId}")
    ResponseEntity<QuestionView> update(@PathVariable String questionId, @Valid @RequestBody QuestionRequest request);

    @Operation(summary = "Xóa câu hỏi")
    @PreAuthorize(LessonRest.LECTURER)
    @DeleteMapping("/questions/{questionId}")
    ResponseEntity<Void> delete(@PathVariable String questionId);

    @Operation(summary = "Hẹn giờ mở, đóng (và thời lượng bài tập sau giờ học)")
    @PreAuthorize(LessonRest.LECTURER)
    @PutMapping("/lessons/{lessonId}/schedule")
    ResponseEntity<PhaseSettings> schedule(@PathVariable String lessonId, @Valid @RequestBody ScheduleRequest request);

    @Operation(summary = "Tạo bằng AI: gợi ý câu hỏi từ slide (chưa lưu)")
    @PreAuthorize(LessonRest.LECTURER)
    @PostMapping("/lessons/{lessonId}/questions/ai-suggestions")
    ResponseEntity<List<QuestionView>> suggest(@PathVariable String lessonId, @Valid @RequestBody AiSuggestRequest request);
}
