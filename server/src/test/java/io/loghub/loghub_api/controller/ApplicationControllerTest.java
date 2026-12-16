package io.loghub.loghub_api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationControllerTest {

    private static final String EVENT = """
            {"environment": "dev", "level": "INFO", "message": "hi", "timestamp": "2026-01-01T00:00:00Z"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void revokingOneApplicationBlocksOnlyItsKey() throws Exception {
        MockHttpSession session = admin();

        String body = mockMvc.perform(post("/api/applications").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"billing\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("billing"))
                .andReturn().getResponse().getContentAsString();
        String key = objectMapper.readTree(body).get("key").asText();

        ingest(key).andExpect(status().isCreated()).andExpect(jsonPath("$.application").value("billing"));

        mockMvc.perform(post("/api/applications").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"billing\"}"))
                .andExpect(status().isConflict());

        JsonNode list = objectMapper.readTree(mockMvc.perform(get("/api/applications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'billing')].key").doesNotExist())
                .andReturn().getResponse().getContentAsString());
        long id = 0;
        for (JsonNode app : list) {
            if (app.get("name").asText().equals("billing")) id = app.get("id").asLong();
        }

        mockMvc.perform(post("/api/applications/" + id + "/revoke").session(session))
                .andExpect(status().isNoContent());

        ingest(key).andExpect(status().isUnauthorized());
        ingest("test-api-key").andExpect(status().isCreated());
    }

    @Test
    void requiresSession() throws Exception {
        mockMvc.perform(get("/api/applications").header("X-API-KEY", "test-api-key"))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions ingest(String key) throws Exception {
        return mockMvc.perform(post("/api/logs").header("X-API-KEY", key)
                .contentType(MediaType.APPLICATION_JSON).content(EVENT));
    }

    private MockHttpSession admin() throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }
}
