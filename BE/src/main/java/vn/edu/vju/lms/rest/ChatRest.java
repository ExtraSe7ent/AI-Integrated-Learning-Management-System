package vn.edu.vju.lms.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.vju.lms.wrapper.ChatWrappers.ChatReply;
import vn.edu.vju.lms.wrapper.ChatWrappers.ChatRequest;

@Tag(name = "Trợ lý AI", description = "Trò chuyện với trợ lý AI; dùng cho giảng viên và sinh viên")
@RequestMapping("/api/ai")
@PreAuthorize("isAuthenticated()")
public interface ChatRest {

    @Operation(summary = "Gửi đoạn trò chuyện (toàn bộ lịch sử), nhận câu trả lời của trợ lý AI")
    @PostMapping("/chat")
    ResponseEntity<ChatReply> chat(@Valid @RequestBody ChatRequest request);
}
