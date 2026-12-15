package io.loghub.loghub_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public record LogEvent(
        // Opcional: a chave identifica a aplicação. Se vier, precisa bater com ela.
        @Schema(types = {"string", "null"}, description = "Opcional: a X-API-KEY identifica a aplicação. Se vier, precisa ser o nome dela.")
        // [\s\S] em vez de (?s): a regex vai para o OpenAPI e precisa valer também em ECMA-262 (JSON Schema)
        @Pattern(regexp = "[\\s\\S]*\\S[\\s\\S]*", message = "Application must not be blank")
        String application,

        @Schema(pattern = "\\S")
        @NotBlank(message = "Environment is required")
        String environment,

        @NotNull(message = "Level is required")
        LogLevel level,

        @Schema(pattern = "\\S")
        @NotBlank(message = "Message is required")
        @Size(min = 1, max = 10000, message = "Message must be at most 10000 characters")
        String message,

        @NotNull(message = "Timestamp is required")
        Instant timestamp,

        @Schema(types = {"string", "null"})
        String traceId,

        @Schema(types = {"object", "null"}, maxProperties = 50)
        @Size(max = 50, message = "Metadata must have at most 50 entries")
        Map<String, Object> metadata,

        @Valid
        SdkInfo sdk
) {
}

