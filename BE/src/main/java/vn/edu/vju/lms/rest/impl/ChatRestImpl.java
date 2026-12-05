package vn.edu.vju.lms.rest.impl;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.ai.AiClient;
import vn.edu.vju.lms.rest.ChatRest;
import vn.edu.vju.lms.wrapper.ChatWrappers.ChatMessage;
import vn.edu.vju.lms.wrapper.ChatWrappers.ChatReply;
import vn.edu.vju.lms.wrapper.ChatWrappers.ChatRequest;

@RestController
public class ChatRestImpl implements ChatRest {

    private static final String SYSTEM_PROMPT = "Bạn là trợ lý AI của hệ thống học tập VJU Learning. "
            + "Trả lời ngắn gọn, rõ ràng, bằng tiếng Việt. Giúp giảng viên soạn bài, soạn câu hỏi, và giúp sinh viên "
            + "ôn tập, giải thích kiến thức. Nếu câu hỏi ngoài phạm vi học tập, vẫn trả lời ngắn gọn và lịch sự.";
    private static final int MAX_HISTORY = 20;

    private final AiClient ai;

    public ChatRestImpl(AiClient ai) {
        this.ai = ai;
    }

    @Override
    public ResponseEntity<ChatReply> chat(ChatRequest request) {
        List<ChatMessage> messages = request.messages();
        List<ChatMessage> trimmed = messages.size() > MAX_HISTORY
                ? messages.subList(messages.size() - MAX_HISTORY, messages.size())
                : messages;
        List<Map<String, String>> history = trimmed.stream()
                .map(m -> Map.of("role", m.role(), "content", m.content()))
                .toList();
        String reply = ai.chat(SYSTEM_PROMPT, history)
                .orElse("Trợ lý AI hiện không khả dụng. Vui lòng kiểm tra cấu hình AI (Vilao) hoặc thử lại sau.");
        return ResponseEntity.ok(new ChatReply(reply));
    }
}
