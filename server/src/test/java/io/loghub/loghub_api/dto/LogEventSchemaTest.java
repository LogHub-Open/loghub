package io.loghub.loghub_api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SpecVersion;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps components.schemas.LogEvent of contract/openapi.json and the LogEvent DTO in sync: every event must get
 * the same verdict from the JSON Schema and from Bean Validation.
 */
class LogEventSchemaTest {

    private static final Path SPEC = Path.of("../contract/openapi.json");

    private final ObjectMapper mapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final JsonSchema schema = loadSchema();

    @Test
    void validEventPassesSchemaAndBeanValidation() {
        LogEvent event = new LogEvent("orders", "prod", LogLevel.INFO, "ok", Instant.now(),
                "trace-1", Map.of("userId", 42), new SdkInfo("java", "1.0.0"));
        assertVerdict(event, true);
    }

    @Test
    void minimalEventWithNullOptionalsPasses() {
        assertVerdict(new LogEvent("orders", "prod", LogLevel.INFO, "ok", Instant.now(),
                null, null, null), true);
        assertVerdict(new LogEvent(null, "prod", LogLevel.INFO, "ok", Instant.now(),
                null, null, null), true);
        assertVerdict(new LogEvent("multi\nline", "prod", LogLevel.INFO, "ok", Instant.now(),
                null, null, null), true);
    }

    @Test
    void invalidEventsFailSchemaAndBeanValidation() {
        Instant now = Instant.now();
        Map<String, Object> tooMuchMetadata = new HashMap<>();
        for (int i = 0; i <= 50; i++) tooMuchMetadata.put("k" + i, i);

        assertVerdict(new LogEvent(" ", "prod", LogLevel.INFO, "ok", now, null, null, null), false);
        assertVerdict(new LogEvent(" \n ", "prod", LogLevel.INFO, "ok", now, null, null, null), false);
        assertVerdict(new LogEvent("orders", null, LogLevel.INFO, "ok", now, null, null, null), false);
        assertVerdict(new LogEvent("orders", "prod", null, "ok", now, null, null, null), false);
        assertVerdict(new LogEvent("orders", "prod", LogLevel.INFO, "x".repeat(10001), now, null, null, null), false);
        assertVerdict(new LogEvent("orders", "prod", LogLevel.INFO, "ok", null, null, null, null), false);
        assertVerdict(new LogEvent("orders", "prod", LogLevel.INFO, "ok", now, null, tooMuchMetadata, null), false);
        assertVerdict(new LogEvent("orders", "prod", LogLevel.INFO, "ok", now, null, null, new SdkInfo("java", "")), false);
    }

    private void assertVerdict(LogEvent event, boolean valid) {
        JsonNode json = mapper.valueToTree(event);
        assertThat(schema.validate(json)).as("schema errors for %s", json).matches(errors -> errors.isEmpty() == valid);
        assertThat(validator.validate(event).isEmpty()).as("bean validation for %s", json).isEqualTo(valid);
    }

    private static JsonSchema loadSchema() {
        // OpenAPI 3.1 usa JSON Schema 2020-12; o ponteiro resolve os $ref (#/components/schemas/...).
        return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
                .getSchema(SchemaLocation.of(SPEC.toAbsolutePath().normalize().toUri() + "#/components/schemas/LogEvent"));
    }
}
