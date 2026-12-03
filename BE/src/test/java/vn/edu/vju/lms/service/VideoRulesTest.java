package vn.edu.vju.lms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Recognising video links (mục 3.11 bước 3) and reading uploaded videos (bước 7) without the database. */
public class VideoRulesTest {

    @TempDir
    Path dir;

    @Test
    void recognisesYoutubeAndVimeoLinks() {
        String[] youtube = {"https://www.youtube.com/watch?v=Q3kT9vXn2Lc", "youtube.com/watch?feature=share&v=Q3kT9vXn2Lc",
                "https://youtu.be/Q3kT9vXn2Lc?t=42", "https://m.youtube.com/watch?v=Q3kT9vXn2Lc",
                "https://www.youtube.com/embed/Q3kT9vXn2Lc", "https://www.youtube.com/shorts/Q3kT9vXn2Lc"};
        for (String url : youtube) {
            assertThat(VideoLinks.parse(url)).as(url).hasValueSatisfying(p -> {
                assertThat(p.source()).isEqualTo(VideoLinks.YOUTUBE);
                assertThat(p.videoId()).isEqualTo("Q3kT9vXn2Lc");
            });
        }
        assertThat(VideoLinks.parse("https://vimeo.com/76979871")).get().extracting(VideoLinks.Parsed::videoId).isEqualTo("76979871");
        assertThat(VideoLinks.parse("https://player.vimeo.com/video/76979871?h=1a2b3c4d5e")).get()
                .extracting(VideoLinks.Parsed::videoId).isEqualTo("76979871/1a2b3c4d5e");
        assertThat(VideoLinks.parse("https://vimeo.com/76979871/1a2b3c4d5e")).get()
                .extracting(VideoLinks.Parsed::watchUrl).isEqualTo("https://vimeo.com/76979871/1a2b3c4d5e");
        for (String bad : new String[] {"", "https://example.com/video.mp4", "https://www.youtube.com/watch?v=short",
                "https://www.youtube.com/@IBMTechnology", "https://vimeo.com/about", "javascript:alert(1)"}) {
            assertThat(VideoLinks.parse(bad)).as(bad).isEmpty();
        }
    }

    @Test
    void readsTheDurationOfMp4AndWebm() throws Exception {
        Path mp4 = dir.resolve("a.mp4");
        Files.write(mp4, mp4(252_400));
        assertThat(VideoInspector.durationSeconds(mp4)).isEqualTo(252);

        Path webm = dir.resolve("b.webm");
        try (InputStream in = getClass().getResourceAsStream("/seed/Demo_Postman_Bai1.webm")) {
            Files.copy(in, webm);
        }
        assertThat(VideoInspector.durationSeconds(webm)).isEqualTo(48);
    }

    @Test
    void rejectsFilesThatAreNotVideos() throws Exception {
        Path text = dir.resolve("c.mov");
        Files.writeString(text, "Không phải video, chỉ là một tệp văn bản đổi đuôi.");
        assertThatThrownBy(() -> VideoInspector.durationSeconds(text)).isInstanceOf(VideoInspector.UnreadableVideoException.class);
        Path pdf = dir.resolve("d.mp4");
        Files.write(pdf, "%PDF-1.7 0000000000000000000000".getBytes());
        assertThatThrownBy(() -> VideoInspector.durationSeconds(pdf)).isInstanceOf(VideoInspector.UnreadableVideoException.class);
        Path truncated = dir.resolve("e.mp4");
        byte[] full = mp4(1000);
        Files.write(truncated, java.util.Arrays.copyOf(full, 24));
        assertThatThrownBy(() -> VideoInspector.durationSeconds(truncated)).isInstanceOf(VideoInspector.UnreadableVideoException.class);
    }

    /** Smallest MP4 a player recognises: ftyp + moov › mvhd (timescale 1000) + an empty mdat. */
    public static byte[] mp4(long durationMillis) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(20);
        out.writeBytes("ftypisom");
        out.writeInt(0x200);
        out.writeBytes("isom");
        out.writeInt(8 + 108);
        out.writeBytes("moov");
        out.writeInt(108);
        out.writeBytes("mvhd");
        out.writeInt(0);
        out.writeInt(0);
        out.writeInt(0);
        out.writeInt(1000);
        out.writeInt((int) durationMillis);
        out.write(new byte[108 - 28]);
        out.writeInt(8);
        out.writeBytes("mdat");
        return bytes.toByteArray();
    }
}
