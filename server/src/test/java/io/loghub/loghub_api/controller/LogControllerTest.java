package io.loghub.loghub_api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.loghub.loghub_api.dto.LogEvent;
import io.loghub.loghub_api.dto.LogLevel;
import io.loghub.loghub_api.dto.SdkInfo;
import io.loghub.loghub_api.repository.LogEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogControllerTest {

    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String VALID_API_KEY = "test-api-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LogEventRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/logs - Should return 401 when API key is missing")
    void shouldReturn401WhenApiKeyMissing() throws Exception {
        LogEvent logEvent = createValidLogEvent();

        mockMvc.perform(post("/api/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logEvent)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Missing API Key"));
    }

    @Test
    @DisplayName("POST /api/logs - Should return 401 when API key is invalid")
    void shouldReturn401WhenApiKeyInvalid() throws Exception {
        LogEvent logEvent = createValidLogEvent();

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, "invalid-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logEvent)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid API Key"));
    }

    @Test
    @DisplayName("POST /api/logs - Should create log event successfully")
    void shouldCreateLogEventSuccessfully() throws Exception {
        LogEvent logEvent = createValidLogEvent();

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logEvent)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.application").value("default"))
                .andExpect(jsonPath("$.environment").value("dev"))
                .andExpect(jsonPath("$.level").value("ERROR"))
                .andExpect(jsonPath("$.message").value("Test error message"));
    }

    @Test
    @DisplayName("POST /api/logs - Should return 400 when required fields are missing")
    void shouldReturn400WhenRequiredFieldsMissing() throws Exception {
        String invalidPayload = """
                {
                    "application": "default"
                }
                """;

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/logs - Should return paginated logs")
    void shouldReturnPaginatedLogs() throws Exception {
        // Create some logs first
        for (int i = 0; i < 5; i++) {
            LogEvent logEvent = createValidLogEvent();
            mockMvc.perform(post("/api/logs")
                    .header(API_KEY_HEADER, VALID_API_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(logEvent)));
        }

        mockMvc.perform(get("/api/logs")
                        .session(admin())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    @DisplayName("GET /api/logs - Should filter by application")
    void shouldFilterByApplication() throws Exception {
        // Create log with specific application
        LogEvent logEvent = new LogEvent(
                null,
                "prod",
                LogLevel.WARN,
                "Warning message",
                Instant.now(),
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/logs")
                .header(API_KEY_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logEvent)));

        mockMvc.perform(get("/api/logs")
                        .session(admin())
                        .param("application", "default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].application").value("default"));

        mockMvc.perform(get("/api/logs")
                        .session(admin())
                        .param("application", "other"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/logs - Should filter by level")
    void shouldFilterByLevel() throws Exception {
        // Create ERROR log
        LogEvent errorLog = new LogEvent(
                "default",
                "dev",
                LogLevel.ERROR,
                "Error message",
                Instant.now(),
                null,
                null,
                null
        );

        // Create INFO log
        LogEvent infoLog = new LogEvent(
                "default",
                "dev",
                LogLevel.INFO,
                "Info message",
                Instant.now(),
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/logs")
                .header(API_KEY_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(errorLog)));

        mockMvc.perform(post("/api/logs")
                .header(API_KEY_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(infoLog)));

        mockMvc.perform(get("/api/logs")
                        .session(admin())
                        .param("level", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].level").value("ERROR"));
    }

    @Test
    @DisplayName("GET /api/logs - Should filter by from/to date range")
    void shouldFilterByDateRange() throws Exception {
        Instant now = Instant.now();

        LogEvent oldLog = new LogEvent(
                "default", "dev", LogLevel.INFO, "Old message",
                now.minusSeconds(3600), null, null, null
        );
        LogEvent recentLog = new LogEvent(
                "default", "dev", LogLevel.INFO, "Recent message",
                now, null, null, null
        );

        mockMvc.perform(post("/api/logs")
                .header(API_KEY_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(oldLog)));

        mockMvc.perform(post("/api/logs")
                .header(API_KEY_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(recentLog)));

        mockMvc.perform(get("/api/logs")
                        .session(admin())
                        .param("from", now.minusSeconds(60).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].message").value("Recent message"));
    }

    @Test
    @DisplayName("GET /health - Should return health status without API key")
    void shouldReturnHealthWithoutApiKey() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("UI routes - Should serve SPA without login and no longer expose env-config.js")
    void shouldServeUiWithoutLogin() throws Exception {
        mockMvc.perform(get("/logs"))
                .andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/env-config.js"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/logs - Should fill application from the API key when omitted")
    void shouldFillApplicationFromKey() throws Exception {
        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"environment": "dev", "level": "INFO", "message": "hi",
                                 "timestamp": "2026-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.application").value("default"));
    }

    @Test
    @DisplayName("POST /api/logs - Should return 400 when application differs from the API key's")
    void shouldRejectApplicationMismatch() throws Exception {
        LogEvent logEvent = new LogEvent("someone-else", "dev", LogLevel.INFO, "hi", Instant.now(),
                null, null, null);

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logEvent)))
                .andExpect(status().isBadRequest());
        org.assertj.core.api.Assertions.assertThat(repository.count()).isZero();
    }

    @Test
    @DisplayName("GET /api/logs - Should require a session, not an API key")
    void shouldRequireSessionForQueries() throws Exception {
        mockMvc.perform(get("/api/logs"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/logs").header(API_KEY_HEADER, VALID_API_KEY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Auth - Login opens a session that /me and logout use")
    void shouldLoginAndLogout() throws Exception {
        MockHttpSession session = admin();
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));
        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Auth - Wrong password is 401 and repeated failures are 429")
    void shouldRateLimitFailedLogins() throws Exception {
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(login("wrong").with(fromIp("10.0.0.9")))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(login("admin").with(fromIp("10.0.0.9")))
                .andExpect(status().isTooManyRequests());
        mockMvc.perform(login("admin").with(fromIp("10.0.0.10")))
                .andExpect(status().isOk());
    }

    private MockHttpSession admin() throws Exception {
        return (MockHttpSession) mockMvc.perform(login("admin"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private static MockHttpServletRequestBuilder login(String password) {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"admin\", \"password\": \"" + password + "\"}");
    }

    private static RequestPostProcessor fromIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    @Test
    @DisplayName("POST /api/logs - Should accept a batch and report rejected events by index")
    void shouldReportMixedBatch() throws Exception {
        String batch = "[" + objectMapper.writeValueAsString(createValidLogEvent()) + ","
                + "{\"environment\":\"dev\",\"level\":\"INFO\",\"timestamp\":\"2026-01-01T00:00:00Z\"},"
                + objectMapper.writeValueAsString(new LogEvent("someone-else", "dev", LogLevel.INFO, "hi",
                        Instant.now(), null, null, null)) + ","
                + "{\"environment\":\"dev\",\"level\":\"NOPE\",\"message\":\"x\",\"timestamp\":\"2026-01-01T00:00:00Z\"},"
                + "42]";

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batch))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.rejected[*].index", contains(1, 2, 3, 4)))
                .andExpect(jsonPath("$.rejected[0].reason").value("message: Message is required"))
                .andExpect(jsonPath("$.rejected[1].reason", containsString("must match")));
        org.assertj.core.api.Assertions.assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("POST /api/logs - Should store a batch of 500 events in one request")
    void shouldStoreBatchOf500() throws Exception {
        String event = objectMapper.writeValueAsString(createValidLogEvent());
        String batch = "[" + String.join(",", java.util.Collections.nCopies(500, event)) + "]";

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batch))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(500))
                .andExpect(jsonPath("$.rejected", hasSize(0)));
        org.assertj.core.api.Assertions.assertThat(repository.count()).isEqualTo(500);
    }

    @Test
    @DisplayName("POST /api/logs - Should enforce event count and body size limits")
    void shouldEnforceBatchLimits() throws Exception {
        String event = objectMapper.writeValueAsString(createValidLogEvent());

        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[" + String.join(",", java.util.Collections.nCopies(1001, event)) + "]"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[\"" + "x".repeat(LogController.MAX_BYTES) + "\"]"))
                .andExpect(status().isPayloadTooLarge());
        org.assertj.core.api.Assertions.assertThat(repository.count()).isZero();
    }

    @Autowired
    private io.loghub.loghub_api.service.LogEventService service;

    @Test
    @DisplayName("Retention job deletes only events older than LOGHUB_RETENTION_DAYS")
    void shouldPurgeExpiredEvents() throws Exception {
        String batch = "[" + objectMapper.writeValueAsString(createValidLogEvent()) + ","
                + objectMapper.writeValueAsString(new LogEvent(null, "dev", LogLevel.INFO, "old",
                        Instant.now().minus(java.time.Duration.ofDays(15)), null, null, null)) + "]";
        mockMvc.perform(post("/api/logs")
                        .header(API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batch))
                .andExpect(jsonPath("$.accepted").value(2));

        service.purgeExpired();

        org.assertj.core.api.Assertions.assertThat(repository.findAll())
                .extracting(e -> e.getMessage()).containsExactly("Test error message");
    }

    private LogEvent createValidLogEvent() {
        return new LogEvent(
                "default",
                "dev",
                LogLevel.ERROR,
                "Test error message",
                Instant.now(),
                "trace-123",
                Map.of("userId", "user-456", "action", "login"),
                new SdkInfo("java", "1.0.0")
        );
    }
}

