package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.wrapper.LessonWrappers.CreateLessonRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonDetail;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonItem;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonStudentRow;
import vn.edu.vju.lms.wrapper.LessonWrappers.LinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.OrderRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingChanges;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionView;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOutline;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentLesson;

@Tag(name = "Bài học", description = "Bài học, slide, tài liệu tham khảo, công bố và cập nhật (mục 3.3, 3.4, 3.6, 4.3)")
@RequestMapping("/api")
public interface LessonRest {

    String STAFF = "hasAnyRole('LECTURER','COURSE_LEADER','DEAN')";
    String LECTURER = "hasAnyRole('LECTURER','COURSE_LEADER')";

    @Operation(summary = "Danh sách bài học của khóa (giảng viên, trưởng nhóm HP)")
    @PreAuthorize(STAFF)
    @GetMapping("/courses/{courseId}/lessons")
    ResponseEntity<List<LessonItem>> lessons(@PathVariable String courseId);

    @Operation(summary = "Thêm bài học (trạng thái Nháp)")
    @PreAuthorize(LECTURER)
    @PostMapping("/courses/{courseId}/lessons")
    ResponseEntity<LessonItem> create(@PathVariable String courseId, @Valid @RequestBody CreateLessonRequest request);

    @Operation(summary = "Đổi thứ tự bài học (kéo thả)")
    @PreAuthorize(LECTURER)
    @PutMapping("/courses/{courseId}/lessons/order")
    ResponseEntity<List<LessonItem>> reorder(@PathVariable String courseId, @Valid @RequestBody OrderRequest request);

    @Operation(summary = "Chi tiết bài học; trưởng nhóm HP mở bài được tính là đã rà soát")
    @PreAuthorize(STAFF)
    @GetMapping("/lessons/{lessonId}")
    ResponseEntity<LessonDetail> detail(@PathVariable String lessonId);

    @Operation(summary = "Đổi tên bài học")
    @PreAuthorize(LECTURER)
    @PutMapping("/lessons/{lessonId}")
    ResponseEntity<LessonItem> rename(@PathVariable String lessonId, @Valid @RequestBody CreateLessonRequest request);

    @Operation(summary = "Tải slide lên hoặc thay slide (PDF, PPTX, tối đa 50 MB)")
    @PreAuthorize(LECTURER)
    @PostMapping(value = "/lessons/{lessonId}/slide", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<LessonDetail> uploadSlide(@PathVariable String lessonId, @RequestPart("file") MultipartFile file);

    @Operation(summary = "Tải tài liệu tham khảo lên")
    @PreAuthorize(LECTURER)
    @PostMapping(value = "/lessons/{lessonId}/references", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ReferenceView> addFile(@PathVariable String lessonId, @RequestPart("file") MultipartFile file);

    @Operation(summary = "Thêm liên kết ngoài làm tài liệu tham khảo")
    @PreAuthorize(LECTURER)
    @PostMapping("/lessons/{lessonId}/references/link")
    ResponseEntity<ReferenceView> addLink(@PathVariable String lessonId, @Valid @RequestBody LinkRequest request);

    @Operation(summary = "Xóa tài liệu tham khảo")
    @PreAuthorize(LECTURER)
    @DeleteMapping("/references/{referenceId}")
    ResponseEntity<Void> deleteReference(@PathVariable String referenceId);

    @Operation(summary = "Tiến độ sinh viên theo bài: xem slide, câu hỏi trước giờ, truy cập gần nhất")
    @PreAuthorize(STAFF)
    @GetMapping("/lessons/{lessonId}/students")
    ResponseEntity<List<LessonStudentRow>> students(@PathVariable String lessonId);

    @Operation(summary = "Công bố bài học (cần có slide)")
    @PreAuthorize(LECTURER)
    @PostMapping("/lessons/{lessonId}/publish")
    ResponseEntity<LessonDetail> publish(@PathVariable String lessonId);

    @Operation(summary = "Các thay đổi chưa lưu của bài đã công bố")
    @PreAuthorize(LECTURER)
    @GetMapping("/lessons/{lessonId}/pending-changes")
    ResponseEntity<PendingChanges> pendingChanges(@PathVariable String lessonId);

    @Operation(summary = "Cập nhật bài đã công bố: áp dụng thay đổi và chấm lại bài làm bị ảnh hưởng")
    @PreAuthorize(LECTURER)
    @PostMapping("/lessons/{lessonId}/apply-changes")
    ResponseEntity<LessonDetail> applyChanges(@PathVariable String lessonId);

    @Operation(summary = "Bỏ các thay đổi chưa lưu")
    @PreAuthorize(LECTURER)
    @PostMapping("/lessons/{lessonId}/discard-changes")
    ResponseEntity<LessonDetail> discardChanges(@PathVariable String lessonId);

    @Operation(summary = "Xem như sinh viên · nội dung bài học của khóa")
    @PreAuthorize(LECTURER)
    @GetMapping("/lessons/{lessonId}/preview/outline")
    ResponseEntity<CourseOutline> previewOutline(@PathVariable String lessonId);

    @Operation(summary = "Xem như sinh viên · trang bài học")
    @PreAuthorize(LECTURER)
    @GetMapping("/lessons/{lessonId}/preview")
    ResponseEntity<StudentLesson> previewLesson(@PathVariable String lessonId);

    @Operation(summary = "Lấy mô tả slide của bài học")
    @PreAuthorize(STAFF)
    @GetMapping("/lessons/{lessonId}/slide-description")
    ResponseEntity<SlideDescriptionView> getSlideDescription(@PathVariable String lessonId);

    @Operation(summary = "Cập nhật mô tả slide (tóm tắt chung + mô tả từng trang)")
    @PreAuthorize(LECTURER)
    @PutMapping("/lessons/{lessonId}/slide-description")
    ResponseEntity<SlideDescriptionView> updateSlideDescription(@PathVariable String lessonId,
            @Valid @RequestBody SlideDescriptionRequest request);

    @Operation(summary = "Tạo mô tả slide bằng AI từ nội dung slide")
    @PreAuthorize(LECTURER)
    @PostMapping("/lessons/{lessonId}/slide-description/ai-generate")
    ResponseEntity<SlideDescriptionView> generateSlideDescription(@PathVariable String lessonId);

    @Operation(summary = "Lấy danh sách chương video")
    @PreAuthorize(STAFF)
    @GetMapping("/references/{referenceId}/chapters")
    ResponseEntity<List<VideoChapterView>> getVideoChapters(@PathVariable String referenceId);

    @Operation(summary = "Lấy mô tả video: tóm tắt chung và nội dung, ví dụ từng phần")
    @PreAuthorize(STAFF)
    @GetMapping("/references/{referenceId}/video-description")
    ResponseEntity<VideoDescriptionView> getVideoDescription(@PathVariable String referenceId);

    @Operation(summary = "Lưu mô tả video (tóm tắt chung + từng phần)")
    @PreAuthorize(LECTURER)
    @PutMapping("/references/{referenceId}/video-description")
    ResponseEntity<VideoDescriptionView> updateVideoDescription(@PathVariable String referenceId,
            @Valid @RequestBody VideoDescriptionRequest request);

    @Operation(summary = "Soạn nháp mô tả video bằng AI (chưa lưu, giảng viên duyệt rồi mới lưu)")
    @PreAuthorize(LECTURER)
    @PostMapping("/references/{referenceId}/video-description/ai-generate")
    ResponseEntity<VideoDescriptionView> generateVideoDescription(@PathVariable String referenceId);

    @Operation(summary = "Cập nhật danh sách chương video")
    @PreAuthorize(LECTURER)
    @PutMapping("/references/{referenceId}/chapters")
    ResponseEntity<List<VideoChapterView>> updateVideoChapters(@PathVariable String referenceId,
            @Valid @RequestBody List<VideoChapterRequest> chapters);
}
