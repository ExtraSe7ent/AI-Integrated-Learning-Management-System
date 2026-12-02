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
import vn.edu.vju.lms.wrapper.CourseWrappers.CodesRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseDetail;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseResponse;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollCheck;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.PersonOption;
import vn.edu.vju.lms.wrapper.OverviewWrappers.DeanOverview;

@Tag(name = "Trưởng khoa", description = "Tổng quan khoa, học phần, tạo khóa học, thêm và gỡ sinh viên (mục 5.1 – 5.5)")
@RequestMapping("/api/dean")
@PreAuthorize("hasRole('DEAN')")
public interface DeanRest {

    @Operation(summary = "Tổng quan khoa theo học kỳ")
    @GetMapping("/overview")
    ResponseEntity<DeanOverview> overview(@RequestParam(required = false) String semester);

    @Operation(summary = "Danh sách học phần của học kỳ, tìm theo mã hoặc tên")
    @GetMapping("/courses")
    ResponseEntity<List<CourseCard>> courses(@RequestParam(required = false) String semester,
            @RequestParam(required = false) String q);

    @Operation(summary = "Các học kỳ có trong hệ thống")
    @GetMapping("/semesters")
    ResponseEntity<List<String>> semesters();

    @Operation(summary = "Tạo khóa học và phân công giảng viên, trưởng nhóm học phần")
    @PostMapping("/courses")
    ResponseEntity<CreateCourseResponse> create(@Valid @RequestBody CreateCourseRequest request);

    @Operation(summary = "Chi tiết khóa học kèm danh sách sinh viên")
    @GetMapping("/courses/{courseId}")
    ResponseEntity<CourseDetail> detail(@PathVariable String courseId);

    @Operation(summary = "Giảng viên để phân công, kèm số khóa đang dạy")
    @GetMapping("/lecturers")
    ResponseEntity<List<PersonOption>> lecturers(@RequestParam(required = false) String q);

    @Operation(summary = "Trưởng nhóm học phần để phân công")
    @GetMapping("/leaders")
    ResponseEntity<List<PersonOption>> leaders();

    @Operation(summary = "Sinh viên để chọn thêm vào khóa học")
    @GetMapping("/courses/{courseId}/candidates")
    ResponseEntity<List<PersonOption>> candidates(@PathVariable String courseId, @RequestParam(required = false) String q);

    @Operation(summary = "Kiểm tra danh sách mã sinh viên (chọn từ danh sách hoặc nhập từ Excel)")
    @PostMapping("/courses/{courseId}/students/check")
    ResponseEntity<EnrollCheck> check(@PathVariable String courseId, @Valid @RequestBody EnrollRequest request);

    @Operation(summary = "Thêm sinh viên hợp lệ vào khóa học, bỏ qua dòng lỗi")
    @PostMapping("/courses/{courseId}/students")
    ResponseEntity<CountResult> add(@PathVariable String courseId, @Valid @RequestBody EnrollRequest request);

    @Operation(summary = "Gỡ sinh viên khỏi khóa học")
    @PostMapping("/courses/{courseId}/students/remove")
    ResponseEntity<CountResult> remove(@PathVariable String courseId, @Valid @RequestBody CodesRequest request);
}
