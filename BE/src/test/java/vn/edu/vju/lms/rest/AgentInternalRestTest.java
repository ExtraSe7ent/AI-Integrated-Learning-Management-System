package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.vju.lms.AbstractApiTest;

/** The connection register the MCP service keeps in the backend (MCP/src/store.mjs) and the lecturer's view of it. */
class AgentInternalRestTest extends AbstractApiTest {

    private static final String KEY = "test-mcp-internal-key-0123456789-abcdefghijkl";

    private static String hash(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder request) {
        return request.header("X-LMS-MCP-Key", KEY).contentType(JSON);
    }

    private JsonNode body(MockHttpServletRequestBuilder request) throws Exception {
        String text = mvc.perform(internal(request)).andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(text);
    }

    private void register(String clientId) throws Exception {
        mvc.perform(internal(post("/internal/agent/clients"))
                        .content(json(Map.of("client_id", clientId, "client_name", "Claude", "client_secret", "s3cret",
                                "redirect_uris", List.of("https://claude.ai/api/mcp/auth_callback")))))
                .andExpect(status().isCreated());
    }

    @Test
    void wrongOrMissingKeyLooksLikeNothingIsThere() throws Exception {
        mvc.perform(get("/internal/agent/clients/x")).andExpect(status().isNotFound());
        mvc.perform(get("/internal/agent/clients/x").header("X-LMS-MCP-Key", "wrong-key-wrong-key-wrong-key-wrong"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/internal/agent/users/GV001/grants").headers(auth(LECTURER))).andExpect(status().isNotFound());
    }

    @Test
    void fullConnectionLifecycle() throws Exception {
        register("client-life");
        JsonNode client = body(get("/internal/agent/clients/client-life"));
        assertThat(client.path("client_secret").asText()).isEqualTo("s3cret");

        // Only an active lecturer or course leader may connect.
        mvc.perform(internal(post("/internal/agent/grants")).content(json(Map.of("userId", STUDENT, "clientId", "client-life",
                "clientName", "Claude", "scopes", List.of("lms:read"), "refreshHash", hash("r0"))))).andExpect(status().isForbidden());
        JsonNode grant = body(post("/internal/agent/grants").content(json(Map.of("userId", LECTURER, "clientId", "client-life",
                "clientName", "Claude", "scopes", List.of("lms:read", "lms:draft"), "refreshHash", hash("r1")))));
        String grantId = grant.path("id").asText();

        // The session carries a short LMS login that works on the lecturer's own API.
        JsonNode session = body(post("/internal/agent/grants/" + grantId + "/session"));
        assertThat(session.path("userId").asText()).isEqualTo(LECTURER);
        mvc.perform(get("/api/lecturer/courses").header("Authorization", "Bearer " + session.path("backendToken").asText()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].code").exists());

        // Refresh rotates; the previous token stays valid for a short grace; scopes can never widen.
        JsonNode rotated = body(post("/internal/agent/refresh").content(json(Map.of("refreshHash", hash("r1"),
                "newRefreshHash", hash("r2"), "clientId", "client-life"))));
        assertThat(rotated.path("grantId").asText()).isEqualTo(grantId);
        mvc.perform(internal(post("/internal/agent/refresh")).content(json(Map.of("refreshHash", hash("r2"),
                "newRefreshHash", hash("r3"), "clientId", "other-client")))).andExpect(status().isNotFound());
        mvc.perform(internal(post("/internal/agent/refresh")).content(json(Map.of("refreshHash", hash("r2"),
                "newRefreshHash", hash("r3"), "clientId", "client-life", "scopes", List.of("lms:publish")))))
                .andExpect(status().isBadRequest());

        // The lecturer sees the connection on the web and revokes it; the MCP session then disappears.
        JsonNode page = getAs(LECTURER, "/api/agent-connections");
        assertThat(page.path("status").asText()).isEqualTo("READY");
        assertThat(page.path("mcpUrl").asText()).isEqualTo("http://127.0.0.1:19090/mcp");
        assertThat(page.path("connections").toString()).contains(grantId);
        call(LECTURER, delete("/api/agent-connections/" + grantId));
        mvc.perform(internal(post("/internal/agent/grants/" + grantId + "/session"))).andExpect(status().isNotFound());
    }

    @Test
    void deactivatingTheLecturerCutsTheConnection() throws Exception {
        register("client-cut");
        String grantId = body(post("/internal/agent/grants").content(json(Map.of("userId", "GV003", "clientId", "client-cut",
                "clientName", "ChatGPT", "scopes", List.of("lms:read"), "refreshHash", hash("c1"))))).path("id").asText();
        mvc.perform(internal(post("/internal/agent/grants/" + grantId + "/session"))).andExpect(status().isOk());
        call(ADMIN, post("/api/admin/accounts/GV003/deactivate"));
        mvc.perform(internal(post("/internal/agent/grants/" + grantId + "/session"))).andExpect(status().isNotFound());
        call(ADMIN, post("/api/admin/accounts/GV003/activate"));
        assertThat(body(post("/internal/agent/users/GV003/revoke-all")).path("revoked").asInt()).isEqualTo(1);
    }

    @Test
    void questionBatchIsAllOrNothing() throws Exception {
        String lesson = cse301Lesson(4);
        var good = Map.of("phase", "PRE", "type", "MCQ", "content", "REST là gì?", "options", List.of("A", "B"),
                "correctIndex", 0, "points", 1);
        var bad = Map.of("phase", "PRE", "type", "MCQ", "content", "Thiếu đáp án", "options", List.of("A", "B"), "points", 1);
        mvc.perform(post("/api/lessons/" + lesson + "/questions/batch").headers(auth(LECTURER)).contentType(JSON)
                        .content(json(Map.of("questions", List.of(good, bad)))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Câu 2:")));
        assertThat(getAs(LECTURER, "/api/lessons/" + lesson + "/questions").path("pre").size()).isZero();
        assertThat(postAs(LECTURER, "/api/lessons/" + lesson + "/questions/batch", Map.of("questions", List.of(good, good))).size())
                .isEqualTo(2);
    }
}
