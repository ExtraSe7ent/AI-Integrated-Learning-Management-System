package vn.edu.vju.lms.service;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Recognises a pasted YouTube or Vimeo link (mục 3.11 bước 3) without asking the provider. */
public final class VideoLinks {

    public static final String YOUTUBE = "YOUTUBE";
    public static final String VIMEO = "VIMEO";
    public static final String UPLOAD = "UPLOAD";

    public static final String NOT_RECOGNISED = "Chưa nhận diện được video. Hãy dán liên kết YouTube hoặc Vimeo.";

    private static final Pattern YOUTUBE_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Pattern YOUTUBE_PATH = Pattern.compile("^/(?:embed|shorts|live|v)/([A-Za-z0-9_-]{11})(?:[/?#].*)?$");
    private static final Pattern VIMEO_PATH = Pattern.compile("^/(?:video/|channels/[^/]+/|groups/[^/]+/videos/)?(\\d{3,12})(?:/([0-9a-f]{6,20}))?/?$");

    private VideoLinks() {
    }

    /**
     * source and id of a link; a Vimeo id may carry the private hash of an unlisted video as "123456/abcdef".
     * watchUrl is the canonical page to open on the provider ("Mở trên YouTube").
     */
    public record Parsed(String source, String videoId, String watchUrl) {
    }

    public static Optional<Parsed> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        URI uri;
        try {
            String text = raw.trim();
            uri = URI.create(text.matches("(?i)^https?://.*") ? text : "https://" + text);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^(www\\.|m\\.)", "");
        String path = uri.getPath() == null ? "" : uri.getPath();
        String query = uri.getRawQuery() == null ? "" : uri.getRawQuery();
        if (host.equals("youtu.be")) {
            String id = path.replaceFirst("^/", "").split("/")[0];
            return youtube(id);
        }
        if (host.equals("youtube.com") || host.equals("music.youtube.com") || host.equals("youtube-nocookie.com")) {
            if (path.equals("/watch")) {
                return youtube(param(query, "v"));
            }
            Matcher m = YOUTUBE_PATH.matcher(path);
            return m.matches() ? youtube(m.group(1)) : Optional.empty();
        }
        if (host.equals("vimeo.com") || host.equals("player.vimeo.com")) {
            Matcher m = VIMEO_PATH.matcher(path);
            if (!m.matches()) {
                return Optional.empty();
            }
            String hash = m.group(2) != null ? m.group(2) : param(query, "h");
            String id = m.group(1) + (hash == null || !hash.matches("[0-9a-f]{6,20}") ? "" : "/" + hash);
            return Optional.of(new Parsed(VIMEO, id, "https://vimeo.com/" + id));
        }
        return Optional.empty();
    }

    private static Optional<Parsed> youtube(String id) {
        if (id == null || !YOUTUBE_ID.matcher(id).matches()) {
            return Optional.empty();
        }
        return Optional.of(new Parsed(YOUTUBE, id, "https://www.youtube.com/watch?v=" + id));
    }

    private static String param(String query, String name) {
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0 && part.substring(0, eq).equals(name)) {
                return part.substring(eq + 1);
            }
        }
        return null;
    }

    /** Thumbnail YouTube always serves for a public or unlisted video. */
    public static String youtubeThumbnail(String id) {
        return "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg";
    }
}
