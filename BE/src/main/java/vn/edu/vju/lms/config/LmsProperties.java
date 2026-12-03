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
    private Mcp mcp = new Mcp();
    private Video video = new Video();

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

    /** The MCP service (MCP/) that lets a lecturer's AI application work on their courses. */
    @Data
    public static class Mcp {
        /** Public HTTPS origin of the MCP service, shown to lecturers as the address to add in their AI app. */
        private String publicUrl = "";
        /** Shared secret (32+ characters) the MCP service sends to /internal/agent/**; blank disables those paths. */
        private String internalKey = "";
        /** A connection that is not refreshed for this many days expires; every refresh starts the count again. */
        private long grantIdleDays = 90;
    }

    /** Videos of the lesson references (mục 2.10, 3.11). */
    @Data
    public static class Video {
        /** Largest uploaded video (MP4, MOV, WebM). */
        private long maxMb = 500;
        /** Ask YouTube and Vimeo (oEmbed) for the title, thumbnail and duration of a pasted link. */
        private boolean lookupEnabled = true;
        /** Check uploaded videos on a background thread; false checks them right after the upload (tests). */
        private boolean asyncProcessing = true;
        /** How long a signed address for playing an uploaded video stays valid. */
        private long streamTokenMinutes = 360;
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
