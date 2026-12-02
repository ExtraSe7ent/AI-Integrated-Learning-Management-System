package vn.edu.vju.lms.config;

import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "lms")
public class LmsProperties {

    private String timeZone = "Asia/Ho_Chi_Minh";
    /** Temporary password for imported accounts and admin resets when no mail server is configured. */
    private String defaultPassword = "12345678";
    private String mailFrom = "no-reply@vju-learning.local";
    private Cors cors = new Cors();
    private Security security = new Security();
    private Storage storage = new Storage();
    private Ai ai = new Ai();
    private Seed seed = new Seed();

    public java.time.ZoneId zone() {
        return timeZone == null || timeZone.isBlank() ? java.time.ZoneId.systemDefault() : java.time.ZoneId.of(timeZone);
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = List.of();
    }

    @Data
    public static class Security {
        private String jwtSecret;
        private long jwtTtlMinutes = 1440;
    }

    @Data
    public static class Storage {
        private String root = "./private_media";
        private long maxMb = 50;
    }

    @Data
    public static class Seed {
        private boolean enabled;
    }

    @Data
    public static class Ai {
        /** Blank: "Tạo bằng AI" and essay draft grading fall back to the built-in rule-based generator. */
        private String apiKey = "";
        private String baseUrl = "https://openrouter.ai/api/v1";
        private String model = "google/gemini-2.5-flash";
    }
}
