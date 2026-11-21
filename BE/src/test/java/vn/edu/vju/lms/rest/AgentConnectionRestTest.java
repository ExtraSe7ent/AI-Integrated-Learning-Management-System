package vn.edu.vju.lms.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.edu.vju.lms.AbstractApiTest;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.service.AgentGrantService;

/** The lecturer's page: the address to add in an AI app and the connections stored for that account only. */
class AgentConnectionRestTest extends AbstractApiTest {
    @Autowired LmsProperties properties;
    @Autowired AgentGrantService grants;

    @BeforeEach void clean() {
        grants.revokeAllForUser(LECTURER);
        grants.revokeAllForUser(LEADER);
    }

    @AfterEach void cleanup() { properties.getMcp().setPublicUrl(""); }

    private String connect(String user, String clientName) {
        String client = "page-client-" + UUID.randomUUID().toString().substring(0, 8);
        grants.registerClient(client, "{\"client_id\":\"" + client + "\"}");
        String refresh = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        return grants.createGrant(user, client, clientName, List.of("lms:read"), refresh).id();
    }

    @Test void onlyTeachingAccountsCanManageConnections() throws Exception {
        mvc.perform(get("/api/agent-connections")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/agent-connections").headers(auth(STUDENT))).andExpect(status().isForbidden());
        mvc.perform(get("/api/agent-connections").headers(auth(ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/api/agent-connections").headers(auth(LECTURER))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("disabled")).andExpect(jsonPath("$.mcpUrl").doesNotExist());
        mvc.perform(get("/api/agent-connections").headers(auth(LEADER))).andExpect(status().isOk());
    }

    @Test void readyStateShowsTheFixedLinkAndOnlyTheCallersOwnConnections() throws Exception {
        properties.getMcp().setPublicUrl("https://lms-mcp.example.test");
        String own = connect(LECTURER, "Claude");
        String others = connect(LEADER, "ChatGPT");
        JsonNode page = mapper.readTree(mvc.perform(get("/api/agent-connections").headers(auth(LECTURER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ready"))
                .andExpect(jsonPath("$.mcpUrl").value("https://lms-mcp.example.test/mcp"))
                .andReturn().getResponse().getContentAsString());
        assertThat(page.get("connections")).hasSize(1);
        assertThat(page.get("connections").get(0).get("id").asText()).isEqualTo(own);
        assertThat(page.get("connections").get(0).get("clientName").asText()).isEqualTo("Claude");
        assertThat(page.toString()).doesNotContain(others).doesNotContain("refresh").doesNotContain("Hash");
        mvc.perform(delete("/api/agent-connections/" + others).headers(auth(LECTURER))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/agent-connections/" + own).headers(auth(LECTURER))).andExpect(status().isOk()).andExpect(jsonPath("$.revoked").value(1));
        mvc.perform(delete("/api/agent-connections/" + own).headers(auth(LECTURER))).andExpect(status().isNotFound());
        mvc.perform(post("/api/agent-connections/revoke-all").headers(auth(LEADER))).andExpect(status().isOk()).andExpect(jsonPath("$.revoked").value(1));
    }

    @Test void aLocalOrMalformedAddressNeverBecomesALink() throws Exception {
        properties.getMcp().setPublicUrl("http://127.0.0.1:19090");
        mvc.perform(get("/api/agent-connections").headers(auth(LECTURER))).andExpect(jsonPath("$.status").value("local")).andExpect(jsonPath("$.mcpUrl").doesNotExist());
        for (String bad : List.of("https://user:pass@example.test", "https://example.test/path?x=1", "ftp://example.test", "not a url")) {
            properties.getMcp().setPublicUrl(bad);
            mvc.perform(get("/api/agent-connections").headers(auth(LECTURER))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("disabled")).andExpect(jsonPath("$.mcpUrl").doesNotExist());
        }
    }
}
