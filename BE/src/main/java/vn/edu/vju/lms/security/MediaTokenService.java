package vn.edu.vju.lms.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.config.LmsProperties;

/**
 * Signed, short-lived addresses for playing an uploaded video. A {@code <video>} element cannot send the
 * Authorization header, so the page gets an address that names one video and one account and expires; the token is
 * issued only to someone who may see the video and is checked again when the video is served.
 */
@Component
public class MediaTokenService {

    public record Grant(String referenceId, String userId) {
    }

    private final SecretKeySpec key;
    private final Duration ttl;

    public MediaTokenService(LmsProperties properties) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    ("vju-learning.media-token." + properties.getSecurity().getJwtSecret()).getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(digest, "HmacSHA256");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
        this.ttl = Duration.ofMinutes(Math.max(1, properties.getVideo().getStreamTokenMinutes()));
    }

    public String issue(String referenceId, String userId) {
        String payload = referenceId + "|" + userId + "|" + Instant.now().plus(ttl).getEpochSecond();
        return encode(payload.getBytes(StandardCharsets.UTF_8)) + "." + encode(sign(payload));
    }

    /** The video and account the token was issued for, if it is genuine, unexpired and names this video. */
    public Optional<Grant> verify(String token, String referenceId) {
        if (token == null) {
            return Optional.empty();
        }
        int dot = token.indexOf('.');
        if (dot <= 0) {
            return Optional.empty();
        }
        try {
            String payload = new String(Base64.getUrlDecoder().decode(token.substring(0, dot)), StandardCharsets.UTF_8);
            byte[] signature = Base64.getUrlDecoder().decode(token.substring(dot + 1));
            if (!MessageDigest.isEqual(signature, sign(payload))) {
                return Optional.empty();
            }
            String[] parts = payload.split(java.util.regex.Pattern.quote("|"));
            if (parts.length != 3 || !parts[0].equals(referenceId)
                    || Instant.now().getEpochSecond() > Long.parseLong(parts[2])) {
                return Optional.empty();
            }
            return Optional.of(new Grant(parts[0], parts[1]));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
