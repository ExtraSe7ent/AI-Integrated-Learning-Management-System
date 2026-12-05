package vn.edu.vju.lms.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.config.LmsProperties;

/** OpenAI-compatible chat completion; empty when no key is configured or the provider fails. */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final LmsProperties.Ai config;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public AiClient(LmsProperties properties) {
        this.config = properties.getAi();
    }

    public boolean enabled() {
        return StringUtils.hasText(config.getApiKey());
    }

    public Optional<String> complete(String system, String user) {
        if (!enabled()) {
            return Optional.empty();
        }
        return send(List.of(Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", user)));
    }

    /** Multi-turn chat: system prompt followed by the conversation so far (role: "user" | "assistant"). */
    public Optional<String> chat(String system, List<Map<String, String>> history) {
        if (!enabled()) {
            return Optional.empty();
        }
        List<Map<String, String>> messages = new java.util.ArrayList<>();
        messages.add(Map.of("role", "system", "content", system));
        messages.addAll(history);
        return send(messages);
    }

    private Optional<String> send(List<Map<String, String>> messages) {
        try {
            String body = mapper.writeValueAsString(
                    Map.of("model", config.getModel(), "temperature", 0.3, "messages", messages));
            HttpRequest request = HttpRequest.newBuilder(URI.create(config.getBaseUrl() + "/chat/completions"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.warn("AI provider answered {} — {}", response.statusCode(), response.body());
                return Optional.empty();
            }
            JsonNode content = mapper.readTree(response.body()).path("choices").path(0).path("message").path("content");
            return content.isMissingNode() ? Optional.empty() : Optional.of(content.asText());
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("AI provider failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** The first JSON array or object inside a model answer, which often comes wrapped in a code fence. */
    public Optional<JsonNode> json(String text) {
        int start = text.indexOf('[') >= 0 && (text.indexOf('{') < 0 || text.indexOf('[') < text.indexOf('{'))
                ? text.indexOf('[') : text.indexOf('{');
        int end = Math.max(text.lastIndexOf(']'), text.lastIndexOf('}'));
        if (start < 0 || end <= start) {
            return Optional.empty();
        }
        try {
            return Optional.of(mapper.readTree(text.substring(start, end + 1)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
