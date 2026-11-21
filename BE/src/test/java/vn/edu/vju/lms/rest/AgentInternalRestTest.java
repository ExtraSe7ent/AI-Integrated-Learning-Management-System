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
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.dao.IAgentGrantDao;
import vn.edu.vju.lms.service.AgentGrantService;

/** The connection register the MCP service keeps here: key gate, expiry that slides, rotation, revocation. */
class AgentInternalRestTest extends AbstractApiTest {
    private static final String KEY = "test-service-key-01234567890123456789";
    private static final long DAY = 86400;

    @Autowired LmsProperties properties;
    @Autowired IAgentGrantDao grantDao;
    @Autowired vn.edu.vju.lms.dao.IAgentClientDao clientDao;

    @Autowired AgentGrantService grants;

    @BeforeEach void key() {
        properties.getMcp().setInternalKey(KEY);
        grants.revokeAllForUser(LECTURER);
        grants.revokeAllForUser(LEADER);
    }

    @AfterEach void reset() {
        properties.getMcp().setInternalKey("");
        tx.executeWithoutResult(s -> {
            userDao.findById(LECTURER).orElseThrow().setActive(true);
            userDao.findById(LECTURER).orElseThrow().setMustChange(false);
        });
    }

    private HttpHeaders service() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-LMS-MCP-Key", KEY);
        return headers;
    }

    private static String hash(String seed) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.UTF_8)));
    }

    private String register() throws Exception {
        String id = "client-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/internal/agent/clients").headers(service()).contentType(JSON)
                .content(json(Map.of("client_id", id, "client_name", "Claude", "redirect_uris", List.of("https://client.example/cb")))))
                .andExpect(status().isCreated());
        return id;
    }

    private JsonNode grant(String user, String client, String refresh) throws Exception {
        return mapper.readTree(mvc.perform(post("/internal/agent/grants").headers(service()).contentType(JSON)
                .content(json(Map.of("userId", user, "clientId", client, "clientName", "Claude",
                        "scopes", List.of("lms:read", "lms:draft"), "refreshHash", refresh))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private int rotate(String from, String to, String client) throws Exception {
        return mvc.perform(post("/internal/agent/refresh").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", from, "newRefreshHash", to, "clientId", client))))
                .andReturn().getResponse().getStatus();
    }

    private int session(String grantId) throws Exception {
        return mvc.perform(post("/internal/agent/grants/" + grantId + "/session").headers(service()))
                .andReturn().getResponse().getStatus();
    }

    @Test void withoutTheServiceKeyEveryPathLooksMissing() throws Exception {
        mvc.perform(get("/internal/agent/clients/anything")).andExpect(status().isNotFound());
        mvc.perform(get("/internal/agent/clients/anything").header("X-LMS-MCP-Key", "wrong-key-wrong-key-wrong-key-wrong"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/internal/agent/clients/anything").headers(auth(LECTURER))).andExpect(status().isNotFound());
        mvc.perform(get("/internal/agent/users/" + LECTURER + "/grants").headers(auth(ADMIN))).andExpect(status().isNotFound());
        properties.getMcp().setInternalKey("");
        mvc.perform(get("/internal/agent/clients/anything").headers(service())).andExpect(status().isNotFound());
    }

    @Test void registeredClientIsReplayedAndCannotBeRegisteredTwice() throws Exception {
        String id = register();
        mvc.perform(get("/internal/agent/clients/" + id).headers(service())).andExpect(status().isOk())
                .andExpect(jsonPath("$.client_name").value("Claude"));
        mvc.perform(get("/internal/agent/clients/no-such-client").headers(service())).andExpect(status().isNotFound());
        mvc.perform(post("/internal/agent/clients").headers(service()).contentType(JSON)
                .content(json(Map.of("client_id", id)))).andExpect(status().isBadRequest());
        mvc.perform(post("/internal/agent/clients").headers(service()).contentType(JSON)
                .content(json(Map.of("client_name", "no id")))).andExpect(status().isBadRequest());
    }

    @Test void onlyActiveTeachingAccountsHoldGrants() throws Exception {
        String client = register();
        assertThat(grant(LECTURER, client, hash("a")).get("userId").asText()).isEqualTo(LECTURER);
        grant(LEADER, client, hash("b"));
        for (String account : List.of(STUDENT, ADMIN, "nobody")) {
            mvc.perform(post("/internal/agent/grants").headers(service()).contentType(JSON)
                    .content(json(Map.of("userId", account, "clientId", client, "clientName", "x",
                            "scopes", List.of("lms:read"), "refreshHash", hash(account)))))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/internal/agent/grants").headers(service()).contentType(JSON)
                .content(json(Map.of("userId", LECTURER, "clientId", "unregistered", "clientName", "x",
                        "scopes", List.of("lms:read"), "refreshHash", hash("c"))))).andExpect(status().isNotFound());
        mvc.perform(post("/internal/agent/grants").headers(service()).contentType(JSON)
                .content(json(Map.of("userId", LECTURER, "clientId", client, "clientName", "x",
                        "scopes", List.of("not a scope"), "refreshHash", hash("d"))))).andExpect(status().isBadRequest());
        mvc.perform(post("/internal/agent/grants").headers(service()).contentType(JSON)
                .content(json(Map.of("userId", LECTURER, "clientId", client, "clientName", "x",
                        "scopes", List.of("lms:read"), "refreshHash", "plain-token")))).andExpect(status().isBadRequest());
    }

    @Test void sessionGivesAShortLoginForTheLecturerAndStopsWhenTheAccountDoes() throws Exception {
        String client = register();
        String grantId = grant(LECTURER, client, hash("s")).get("id").asText();
        JsonNode session = mapper.readTree(mvc.perform(post("/internal/agent/grants/" + grantId + "/session").headers(service()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(session.get("userId").asText()).isEqualTo(LECTURER);
        assertThat(session.get("scopes")).hasSize(2);
        HttpHeaders bearer = new HttpHeaders();
        bearer.setBearerAuth(session.get("backendToken").asText());
        mvc.perform(get("/api/auth/me").headers(bearer)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(LECTURER));
        assertThat(session("not-a-grant")).isEqualTo(404);
        tx.executeWithoutResult(s -> userDao.findById(LECTURER).orElseThrow().setActive(false));
        assertThat(session(grantId)).isEqualTo(404);
        assertThat(rotate(hash("s"), hash("s2"), client)).isEqualTo(404);
        tx.executeWithoutResult(s -> { userDao.findById(LECTURER).orElseThrow().setActive(true); userDao.findById(LECTURER).orElseThrow().setMustChange(true); });
        assertThat(session(grantId)).isEqualTo(404);
    }

    @Test void grantExpiresAfterNinetyIdleDaysAndEveryRefreshStartsTheCountAgain() throws Exception {
        String client = register();
        JsonNode created = grant(LECTURER, client, hash("i1"));
        String id = created.get("id").asText();
        long now = Instant.now().getEpochSecond();
        assertThat(created.get("expiresAt").asLong()).isBetween(now + 90 * DAY - 60, now + 90 * DAY + 60);
        tx.executeWithoutResult(s -> grantDao.findById(id).orElseThrow().setExpiresAt(Instant.now().getEpochSecond() + 1000));
        assertThat(rotate(hash("i1"), hash("i2"), client)).isEqualTo(200);
        assertThat(grantDao.findById(id).orElseThrow().getExpiresAt()).isBetween(now + 90 * DAY - 60, now + 90 * DAY + 120);
        tx.executeWithoutResult(s -> grantDao.findById(id).orElseThrow().setExpiresAt(Instant.now().getEpochSecond() - 1));
        assertThat(session(id)).isEqualTo(404);
        assertThat(rotate(hash("i2"), hash("i3"), client)).isEqualTo(404);
        mvc.perform(get("/internal/agent/users/" + LECTURER + "/grants").headers(service()))
                .andExpect(jsonPath("$.grants[?(@.id=='" + id + "')]").isEmpty());
    }

    @Test void rotationReplacesTheTokenButForgivesALostResponseBriefly() throws Exception {
        String client = register();
        String id = grant(LECTURER, client, hash("r1")).get("id").asText();
        assertThat(rotate(hash("unknown"), hash("x"), client)).isEqualTo(404);
        assertThat(rotate(hash("r1"), hash("r2"), "another-client")).isEqualTo(404);
        assertThat(rotate(hash("r1"), hash("r2"), client)).isEqualTo(200);
        assertThat(rotate(hash("r1"), hash("r3"), client)).as("old token inside the grace").isEqualTo(200);
        assertThat(rotate(hash("r2"), hash("r4"), client)).as("a token that was never delivered").isEqualTo(404);
        assertThat(rotate(hash("r3"), hash("r5"), client)).isEqualTo(200);
        tx.executeWithoutResult(s -> grantDao.findById(id).orElseThrow().setPrevValidUntil(Instant.now().getEpochSecond() - 1));
        assertThat(rotate(hash("r3"), hash("r6"), client)).as("old token after the grace").isEqualTo(404);
        assertThat(rotate(hash("r5"), hash("r7"), client)).isEqualTo(200);
    }

    @Test void refreshMayNarrowButNeverWidenTheGrantedScopes() throws Exception {
        String client = register();
        grant(LECTURER, client, hash("w1"));
        mvc.perform(post("/internal/agent/refresh").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", hash("w1"), "newRefreshHash", hash("w2"), "clientId", client,
                        "scopes", List.of("lms:read", "lms:publish"))))).andExpect(status().isBadRequest());
        mvc.perform(post("/internal/agent/refresh").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", hash("w1"), "newRefreshHash", hash("w2"), "clientId", client,
                        "scopes", List.of("lms:read"))))).andExpect(status().isOk()).andExpect(jsonPath("$.scopes[0]").value("lms:read"))
                .andExpect(jsonPath("$.scopes.length()").value(1));
        mvc.perform(post("/internal/agent/refresh").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", hash("w2"), "newRefreshHash", hash("w3"), "clientId", client))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.scopes.length()").value(2));
    }

    @Test void clientRegistrationIsEncryptedInTheDatabase() throws Exception {
        String id = register();
        assertThat(clientDao.findById(id).orElseThrow().getMetadata()).doesNotContain("Claude").doesNotContain("client.example");
    }

    @Test void lecturersAndClientsRevokeOnlyTheirOwnGrants() throws Exception {
        String client = register();
        String own = grant(LECTURER, client, hash("v1")).get("id").asText();
        String leader = grant(LEADER, client, hash("v2")).get("id").asText();
        mvc.perform(delete("/internal/agent/users/" + LECTURER + "/grants/" + leader).headers(service()))
                .andExpect(jsonPath("$.revoked").value(0));
        assertThat(session(leader)).isEqualTo(200);
        mvc.perform(delete("/internal/agent/users/" + LECTURER + "/grants/" + own).headers(service()))
                .andExpect(jsonPath("$.revoked").value(1));
        assertThat(session(own)).isEqualTo(404);
        mvc.perform(post("/internal/agent/revoke").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", hash("v2"), "clientId", "another-client")))).andExpect(jsonPath("$.revoked").value(0));
        mvc.perform(post("/internal/agent/revoke").headers(service()).contentType(JSON)
                .content(json(Map.of("refreshHash", hash("v2"), "clientId", client)))).andExpect(jsonPath("$.revoked").value(1));
        assertThat(session(leader)).isEqualTo(404);
        grant(LECTURER, client, hash("v3"));
        grant(LECTURER, client, hash("v4"));
        mvc.perform(post("/internal/agent/users/" + LECTURER + "/revoke-all").headers(service()))
                .andExpect(jsonPath("$.revoked").value(2));
    }
}
