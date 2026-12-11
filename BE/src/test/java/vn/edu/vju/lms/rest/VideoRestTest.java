package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.service.VideoLinks;
import vn.edu.vju.lms.service.VideoRulesTest;

/** Videos in the lesson references: adding them (mục 3.11) and watching them (mục 2.10). */
class VideoRestTest extends AbstractApiTest {

    private JsonNode video(JsonNode refs, String title) {
        for (JsonNode r : refs) {
            if (title.equals(r.path("title").asText())) {
                return r;
            }
        }
        return null;
    }

    @Test
    void pastedLinksAreRecognisedOnlyForYoutubeAndVimeo() throws Exception {
        JsonNode yt = getAs(LECTURER, "/api/videos/lookup?url=https://youtu.be/lsMQRaeKNDk?t=30");
        assertThat(yt.path("source").asText()).isEqualTo("YOUTUBE");
        assertThat(yt.path("videoId").asText()).isEqualTo("lsMQRaeKNDk");
        assertThat(yt.path("thumbnailUrl").asText()).contains("lsMQRaeKNDk");
        JsonNode vimeo = getAs(LECTURER, "/api/videos/lookup?url=https://vimeo.com/76979871");
        assertThat(vimeo.path("source").asText()).isEqualTo("VIMEO");
        mvc.perform(get("/api/videos/lookup").param("url", "https://example.com/bai-giang.mp4").headers(auth(LECTURER)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(VideoLinks.NOT_RECOGNISED));
        mvc.perform(get("/api/videos/lookup").param("url", "https://youtu.be/lsMQRaeKNDk").headers(auth(STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentWatchesAVideoInTheLessonAndTheSystemRemembersWhere() throws Exception {
        String lesson = cse301Lesson(1);
        // Students get videos in their own list; the video that failed processing is not shown to them.
        JsonNode refs = getAs(STUDENT, "/api/student/lessons/" + lesson).path("videos");
        assertThat(refs.get(0).path("kind").asText()).isEqualTo("VIDEO");
        assertThat(video(refs, "Huong_dan_Swagger")).isNull();
        JsonNode yt = video(refs, "REST API là gì? · IBM Technology");
        assertThat(yt.path("video").path("source").asText()).isEqualTo("YOUTUBE");
        assertThat(yt.path("video").path("durationSeconds").asInt()).isEqualTo(552);
        assertThat(yt.path("watch").path("percent").asInt()).isEqualTo(40);
        assertThat(yt.path("watch").path("positionSeconds").asInt()).isEqualTo(221);

        JsonNode demo = video(refs, "Demo Postman bài 1");
        assertThat(demo.path("watch").path("percent").asInt()).isZero();
        String stream = demo.path("video").path("streamUrl").asText();
        assertThat(stream).startsWith("/api/media/videos/" + demo.path("id").asText() + "?token=");

        // The signed address plays without the login header and supports seeking; a forged token gets nothing.
        mvc.perform(get(stream).header(HttpHeaders.RANGE, "bytes=0-99"))
                .andExpect(status().isPartialContent()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, "video/webm"));
        mvc.perform(get("/api/media/videos/" + demo.path("id").asText()).param("token", "abc.def")).andExpect(status().isNotFound());
        mvc.perform(get("/api/media/videos/" + yt.path("id").asText() + "?" + stream.substring(stream.indexOf('?') + 1)))
                .andExpect(status().isNotFound());

        int startedBefore = video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Demo Postman bài 1")
                .path("openedCount").asInt();
        JsonNode half = postAs(STUDENT, "/api/student/references/" + demo.path("id").asText() + "/video-progress",
                Map.of("positionSeconds", 20, "durationSeconds", 48, "ended", false));
        assertThat(half.path("percent").asInt()).isEqualTo(42);
        assertThat(half.path("completed").asBoolean()).isFalse();
        JsonNode end = postAs(STUDENT, "/api/student/references/" + demo.path("id").asText() + "/video-progress",
                Map.of("positionSeconds", 48, "ended", true));
        assertThat(end.path("completed").asBoolean()).isTrue();
        assertThat(end.path("percent").asInt()).isEqualTo(100);

        JsonNode again = video(getAs(STUDENT, "/api/student/lessons/" + lesson).path("videos"), "Demo Postman bài 1");
        assertThat(again.path("watch").path("completed").asBoolean()).isTrue();
        assertThat(again.path("opened").asBoolean()).isTrue();

        // The lecturer sees how many students started each video; the outline names the kinds of references.
        JsonNode staff = video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Demo Postman bài 1");
        assertThat(staff.path("openedCount").asInt()).isEqualTo(startedBefore + 1);
        assertThat(staff.path("totalStudents").asInt()).isEqualTo(36);
        assertThat(staff.path("video").path("addedBy").asText()).isEqualTo("TS. Nguyễn Minh Anh");
        JsonNode outline = getAs(STUDENT, "/api/student/courses/" + courseId(LECTURER, "/api/lecturer/courses", "CSE301") + "/outline");
        assertThat(outline.toString()).contains("\"subtitle\":\"2 video\"").contains("PDF, Link");
    }

    @Test
    void lecturerAddsVideosByLinkAndByUpload() throws Exception {
        String lesson = cse301Lesson(3);
        JsonNode link = postAs(LECTURER, "/api/lessons/" + lesson + "/references/video",
                Map.of("url", "https://www.youtube.com/watch?v=-MTSQjw5DrM", "title", "RESTful API trong 100 giây",
                        "durationSeconds", 679));
        assertThat(link.path("kind").asText()).isEqualTo("VIDEO");
        assertThat(link.path("video").path("status").asText()).isEqualTo("READY");
        assertThat(link.path("video").path("durationSeconds").asInt()).isEqualTo(679);
        assertThat(link.path("video").path("watchUrl").asText()).isEqualTo("https://www.youtube.com/watch?v=-MTSQjw5DrM");
        mvc.perform(post("/api/lessons/" + lesson + "/references/video").headers(auth(LECTURER)).contentType(JSON)
                        .content(json(Map.of("url", "https://drive.google.com/file/d/abc", "title", "Video"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(VideoLinks.NOT_RECOGNISED));

        // A real MP4 is processed and its duration read; a renamed non-video fails and can be uploaded again.
        JsonNode mp4 = upload(lesson, "Bai3_Demo.mp4", VideoRulesTest.mp4(90_500), "Demo bài 3");
        assertThat(mp4.path("video").path("status").asText()).isEqualTo("PROCESSING");
        JsonNode ready = video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Demo bài 3");
        assertThat(ready.path("video").path("status").asText()).isEqualTo("READY");
        assertThat(ready.path("video").path("durationSeconds").asInt()).isEqualTo(91);

        JsonNode broken = upload(lesson, "Swagger.mov", "không phải video".getBytes(StandardCharsets.UTF_8), null);
        JsonNode failed = video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Swagger");
        assertThat(failed.path("video").path("status").asText()).isEqualTo("FAILED");
        assertThat(failed.path("video").path("statusMessage").asText()).isEqualTo("Không đọc được định dạng video");
        mvc.perform(multipart("/api/references/" + broken.path("id").asText() + "/video-file")
                        .file(new MockMultipartFile("file", "Swagger.mp4", "video/mp4", VideoRulesTest.mp4(30_000)))
                        .headers(auth(LECTURER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.video.status").value("PROCESSING"));
        JsonNode fixed = video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Swagger");
        assertThat(fixed.path("video").path("status").asText()).isEqualTo("READY");

        mvc.perform(multipart("/api/lessons/" + lesson + "/references/video-upload")
                        .file(new MockMultipartFile("file", "clip.avi", "video/x-msvideo", new byte[64])).headers(auth(LECTURER)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Chỉ nhận video MP4, MOV hoặc WebM."));

        // The display name can still be changed while the lesson is a draft; then the video is removed.
        JsonNode renamed = call(LECTURER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/api/references/" + mp4.path("id").asText()).contentType(JSON)
                .content(json(Map.of("title", "Demo Postman bài 3", "description", "Gọi API bằng Postman"))));
        assertThat(renamed.path("title").asText()).isEqualTo("Demo Postman bài 3");
        mvc.perform(delete("/api/references/" + mp4.path("id").asText()).headers(auth(LECTURER))).andExpect(status().isNoContent());
        assertThat(video(getAs(LECTURER, "/api/lessons/" + lesson).path("references"), "Demo Postman bài 3")).isNull();
    }

    @Test
    void lecturerSavesTheVideoDescriptionWithSummaryAndExamples() throws Exception {
        String lesson = cse301Lesson(3);
        String ref = postAs(LECTURER, "/api/lessons/" + lesson + "/references/video",
                Map.of("url", "https://www.youtube.com/watch?v=-MTSQjw5DrM", "title", "Mã trạng thái HTTP", "durationSeconds", 520))
                .path("id").asText();
        JsonNode empty = getAs(LECTURER, "/api/references/" + ref + "/video-description");
        assertThat(empty.path("durationSeconds").asInt()).isEqualTo(520);
        assertThat(empty.path("chapters")).isEmpty();

        JsonNode saved = call(LECTURER, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/api/references/" + ref + "/video-description").contentType(JSON)
                .content(json(Map.of("summary", "Ý nghĩa các nhóm mã trạng thái.", "chapters", java.util.List.of(
                        Map.of("startSeconds", 0, "title", "Mở đầu", "content", "Vì sao cần mã trạng thái.", "example", "200 OK"),
                        Map.of("startSeconds", 150, "title", "Nhóm 4xx", "content", "Lỗi phía client.", "example", "404 Not Found"))))));
        assertThat(saved.path("summary").asText()).isEqualTo("Ý nghĩa các nhóm mã trạng thái.");
        assertThat(saved.path("chapters")).hasSize(2);
        assertThat(saved.path("chapters").get(1).path("example").asText()).isEqualTo("404 Not Found");
        assertThat(getAs(LECTURER, "/api/references/" + ref + "/chapters").get(1).path("startSeconds").asInt()).isEqualTo(150);

        // Without an AI key the draft cannot be made; the lecturer is told so instead of getting an empty draft.
        mvc.perform(post("/api/references/" + ref + "/video-description/ai-generate").headers(auth(LECTURER)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aVideoAddedToAPublishedLessonWaitsForUpdate() throws Exception {
        String lesson = cse301Lesson(2);
        JsonNode added = postAs(LECTURER, "/api/lessons/" + lesson + "/references/video",
                Map.of("url", "https://vimeo.com/76979871", "title", "Video Vimeo mới"));
        assertThat(added.path("pendingAction").asText()).isEqualTo("CREATE");
        assertThat(video(getAs(STUDENT, "/api/student/lessons/" + lesson).path("references"), "Video Vimeo mới")).isNull();
        assertThat(getAs(LECTURER, "/api/lessons/" + lesson + "/pending-changes").toString()).contains("Video · Mới");
        mvc.perform(post("/api/student/references/" + added.path("id").asText() + "/video-progress").headers(auth(STUDENT))
                .contentType(JSON).content(json(Map.of("positionSeconds", 5, "ended", false)))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/references/" + added.path("id").asText()).headers(auth(LECTURER))).andExpect(status().isNoContent());
    }

    private JsonNode upload(String lesson, String name, byte[] content, String title) throws Exception {
        var request = multipart("/api/lessons/" + lesson + "/references/video-upload")
                .file(new MockMultipartFile("file", name, "application/octet-stream", content));
        if (title != null) {
            request.param("title", title);
        }
        String body = mvc.perform(request.headers(auth(LECTURER))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body);
    }
}
