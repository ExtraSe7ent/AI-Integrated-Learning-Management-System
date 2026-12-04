package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.OverviewWrappers.LeaderOverview;

@Tag(name = "Trưởng nhóm học phần", description = "Tổng quan chuẩn hoá, khóa học phụ trách (mục 4.1, 4.2)")
@RequestMapping("/api/leader")
@PreAuthorize("hasRole('COURSE_LEADER')")
public interface LeaderRest {

    @Operation(summary = "Việc đang chờ xử lý, tiến độ chuẩn hoá theo khóa, tình hình góp ý")
    @GetMapping("/overview")
    ResponseEntity<LeaderOverview> overview();

    @Operation(summary = "Khóa học phụ trách chuẩn hoá")
    @GetMapping("/courses")
    ResponseEntity<List<CourseCard>> courses(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) String semester);
}
