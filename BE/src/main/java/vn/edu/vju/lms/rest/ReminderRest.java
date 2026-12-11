package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.AssistWrappers.DueReminder;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderEntry;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderScan;

@Tag(name = "Admin · Nhắc hạn học tập", description = "Quét hạn trong 24 giờ, nhắc trong hệ thống và qua email")
@RequestMapping("/api/admin/reminders")
@PreAuthorize("hasRole('ADMIN')")
public interface ReminderRest {

    @Operation(summary = "Sinh viên chưa nộp tự học/bài tập sẽ đóng trong 24 giờ")
    @GetMapping("/due")
    ResponseEntity<List<DueReminder>> due();

    @Operation(summary = "Nhắc các sinh viên trong danh sách; mỗi hạn chỉ nhắc một lần cho mỗi kênh")
    @PostMapping("/send")
    ResponseEntity<ReminderScan> send();

    @Operation(summary = "Nhật ký nhắc hạn, mới nhất trước")
    @GetMapping("/log")
    ResponseEntity<List<ReminderEntry>> log();
}
