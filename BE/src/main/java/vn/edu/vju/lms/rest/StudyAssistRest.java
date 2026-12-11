package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.AssistWrappers.AskRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeSet;
import vn.edu.vju.lms.wrapper.AssistWrappers.TutorAnswer;

@Tag(name = "Sinh viên · Trợ lý học tập", description = "Hỏi đáp theo học liệu và luyện tập từ slide")
@RequestMapping("/api/student/assist")
@PreAuthorize("hasRole('STUDENT')")
public interface StudyAssistRest {

    @Operation(summary = "Hỏi trợ lý; câu trả lời chỉ dựa trên slide của bài và kèm số trang nguồn")
    @PostMapping("/lessons/{lessonId}/ask")
    ResponseEntity<TutorAnswer> ask(@PathVariable String lessonId, @Valid @RequestBody AskRequest request);

    @Operation(summary = "Tạo bộ câu trắc nghiệm luyện tập (không tính điểm) từ một phạm vi trang slide")
    @PostMapping("/lessons/{lessonId}/practice")
    ResponseEntity<PracticeSet> practice(@PathVariable String lessonId, @Valid @RequestBody PracticeRequest request);
}
