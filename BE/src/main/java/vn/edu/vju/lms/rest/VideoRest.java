package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceUpdate;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLookup;

@Tag(name = "Video tài liệu tham khảo", description = "Thêm video bằng liên kết YouTube, Vimeo hoặc tải video lên (mục 3.11)")
@RequestMapping("/api")
@PreAuthorize(LessonRest.LECTURER)
public interface VideoRest {

    @Operation(summary = "Nhận diện liên kết YouTube hoặc Vimeo: tên, ảnh xem trước, thời lượng")
    @GetMapping("/videos/lookup")
    ResponseEntity<VideoLookup> lookup(@RequestParam String url);

    @Operation(summary = "Thêm video bằng liên kết YouTube hoặc Vimeo")
    @PostMapping("/lessons/{lessonId}/references/video")
    ResponseEntity<ReferenceView> addLink(@PathVariable String lessonId, @Valid @RequestBody VideoLinkRequest request);

    @Operation(summary = "Tải video lên (MP4, MOV, WebM, tối đa 500 MB); video ở trạng thái Đang xử lý")
    @PostMapping(value = "/lessons/{lessonId}/references/video-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ReferenceView> upload(@PathVariable String lessonId, @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String title, @RequestParam(required = false) String description);

    @Operation(summary = "Tải lại tệp cho video bị lỗi xử lý")
    @PostMapping(value = "/references/{referenceId}/video-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ReferenceView> reupload(@PathVariable String referenceId, @RequestPart("file") MultipartFile file);

    @Operation(summary = "Đổi tên hiển thị và mô tả của tài liệu mới thêm")
    @PutMapping("/references/{referenceId}")
    ResponseEntity<ReferenceView> update(@PathVariable String referenceId, @Valid @RequestBody ReferenceUpdate request);
}
