package vn.edu.vju.lms.wrapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Trợ lý AI trò chuyện — nút "Trợ lý AI" ở góc màn hình giảng viên và sinh viên. */
public final class ChatWrappers {

    private ChatWrappers() {
    }

    /** role: "user" hoặc "assistant". */
    public record ChatMessage(@NotBlank String role, @NotBlank String content) {
    }

    public record ChatRequest(@NotEmpty List<ChatMessage> messages) {
    }

    public record ChatReply(String reply) {
    }
}
