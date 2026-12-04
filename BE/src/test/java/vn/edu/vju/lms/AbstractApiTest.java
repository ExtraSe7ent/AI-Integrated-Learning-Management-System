package vn.edu.vju.lms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.vju.lms.config.DataSeeder;

/** Full application on an in-memory database loaded with the storyboard demo data (password 12345678). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractApiTest {

    protected static final MediaType JSON = MediaType.APPLICATION_JSON;
    protected static final String STUDENT = DataSeeder.STUDENT;
    protected static final String LECTURER = DataSeeder.LECTURER;
    protected static final String LEADER = DataSeeder.LEADER;
    protected static final String DEAN = DataSeeder.DEAN;
    protected static final String ADMIN = DataSeeder.ADMIN;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper mapper;

    protected String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }

    protected HttpHeaders auth(String user) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(JSON)
                        .content(json(Map.of("username", user, "password", DataSeeder.PASSWORD))))
                .andReturn().getResponse().getContentAsString();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(mapper.readTree(body).path("token").asText());
        return headers;
    }

    /** Performs the request as the user and returns the JSON body (expects a 2xx answer). */
    protected JsonNode call(String user, MockHttpServletRequestBuilder request) throws Exception {
        var response = mvc.perform(request.headers(auth(user))).andReturn().getResponse();
        if (response.getStatus() >= 300) {
            throw new AssertionError(response.getStatus() + " " + response.getContentAsString());
        }
        String text = response.getContentAsString();
        return text.isEmpty() ? mapper.nullNode() : mapper.readTree(text);
    }

    protected JsonNode getAs(String user, String path) throws Exception {
        return call(user, get(path));
    }

    protected JsonNode postAs(String user, String path, Object body) throws Exception {
        return call(user, post(path).contentType(JSON).content(json(body)));
    }

    protected String courseId(String user, String listPath, String code) throws Exception {
        for (JsonNode course : getAs(user, listPath)) {
            if (code.equals(course.path("code").asText())) {
                return course.path("id").asText();
            }
        }
        throw new AssertionError("Không thấy khóa " + code);
    }

    protected String cse301Lesson(int position) throws Exception {
        String course = courseId(LECTURER, "/api/lecturer/courses", "CSE301");
        for (JsonNode lesson : getAs(LECTURER, "/api/courses/" + course + "/lessons")) {
            if (lesson.path("position").asInt() == position) {
                return lesson.path("id").asText();
            }
        }
        throw new AssertionError("Không thấy bài " + position);
    }

    protected static byte[] pdf(int pages) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (int i = 0; i < pages; i++) {
                document.addPage(new PDPage());
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}
