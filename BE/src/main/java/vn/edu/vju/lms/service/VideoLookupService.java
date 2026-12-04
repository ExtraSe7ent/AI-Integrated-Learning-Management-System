package vn.edu.vju.lms.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLookup;

/**
 * "Đã nhận diện video" (mục 3.11 bước 3): the link is recognised locally, then YouTube or Vimeo is asked over
 * oEmbed (no API key) for the title, thumbnail and, for Vimeo, the duration. Only the video address is sent.
 */
@Service
public class VideoLookupService {

    private static final Logger log = LoggerFactory.getLogger(VideoLookupService.class);

    static final String NOT_AVAILABLE = "Không lấy được thông tin video. Video cần ở chế độ Công khai hoặc Không công khai "
            + "để sinh viên xem được.";

    private final boolean enabled;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    public VideoLookupService(LmsProperties properties, ObjectMapper mapper) {
        this.enabled = properties.getVideo().isLookupEnabled();
        this.mapper = mapper;
    }

    public VideoLookup lookup(String url) {
        VideoLinks.Parsed parsed = VideoLinks.parse(url).orElseThrow(() -> new BusinessRuleException(VideoLinks.NOT_RECOGNISED));
        boolean youtube = VideoLinks.YOUTUBE.equals(parsed.source());
        String fallbackTitle = youtube ? "Video YouTube" : "Video Vimeo";
        String thumbnail = youtube ? VideoLinks.youtubeThumbnail(parsed.videoId()) : null;
        if (!enabled) {
            return new VideoLookup(parsed.source(), parsed.videoId(), parsed.watchUrl(), fallbackTitle, thumbnail, null, null, null);
        }
        String endpoint = youtube ? "https://www.youtube.com/oembed?format=json&url=" : "https://vimeo.com/api/oembed.json?url=";
        Optional<JsonNode> info = fetch(endpoint + URLEncoder.encode(parsed.watchUrl(), StandardCharsets.UTF_8));
        if (info.isEmpty()) {
            return new VideoLookup(parsed.source(), parsed.videoId(), parsed.watchUrl(), fallbackTitle, thumbnail, null, null,
                    NOT_AVAILABLE);
        }
        JsonNode node = info.get();
        String title = text(node, "title");
        String thumb = text(node, "thumbnail_url");
        Integer duration = node.path("duration").isNumber() && node.path("duration").asInt() > 0 ? node.path("duration").asInt() : null;
        return new VideoLookup(parsed.source(), parsed.videoId(), parsed.watchUrl(), title == null ? fallbackTitle : title,
                youtube || thumb == null ? thumbnail : thumb, duration, text(node, "description"), null);
    }

    private Optional<JsonNode> fetch(String address) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/json").header("User-Agent", "VJU-Learning/1.0").GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.info("oEmbed answered {} for a video link", response.statusCode());
                return Optional.empty();
            }
            return Optional.of(mapper.readTree(response.body()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.info("oEmbed lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asText("").trim();
        return value.isEmpty() ? null : value;
    }
}
