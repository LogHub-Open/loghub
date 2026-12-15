package io.loghub.loghub_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// null aceito: o campo sdk é opcional em LogEvent.
@Schema(types = {"object", "null"})
public record SdkInfo(
        @Schema(pattern = "\\S")
        @NotBlank(message = "SDK language is required")
        String language,

        @Schema(pattern = "\\S")
        @NotBlank(message = "SDK version is required")
        String version
) {
}

