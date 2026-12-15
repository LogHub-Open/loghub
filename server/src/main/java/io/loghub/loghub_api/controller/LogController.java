package io.loghub.loghub_api.controller;

import io.loghub.loghub_api.dto.*;
import io.loghub.loghub_api.filter.AuthFilter;
import io.loghub.loghub_api.service.LogEventService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Validated
@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final LogEventService service;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public LogController(LogEventService service, ObjectMapper objectMapper, Validator validator) {
        this.service = service;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    static final int MAX_BYTES = 1024 * 1024;
    static final int MAX_EVENTS = 1000;

    /** Um evento (201 com o evento criado) ou um array de até 1.000 (200 com aceitos e rejeitados). */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> ingest(
            HttpServletRequest request,
            @RequestAttribute(AuthFilter.APPLICATION_ATTRIBUTE) String application
    ) throws IOException {
        // Lê no máximo 1 MB + 1 byte: barra também corpo chunked, sem Content-Length.
        byte[] body = request.getInputStream().readNBytes(MAX_BYTES + 1);
        if (body.length > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Request body must be at most 1 MB");
        }
        JsonNode json;
        try {
            json = objectMapper.readTree(body);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Malformed JSON");
        }

        if (json != null && json.isObject()) {
            LogEvent event;
            try {
                event = parse(json);
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            }
            Set<ConstraintViolation<LogEvent>> violations = validator.validate(event);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
            String mismatch = mismatch(event, application);
            if (mismatch != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mismatch);
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(service.ingest(event, application));
        }
        if (json == null || !json.isArray() || json.isEmpty() || json.size() > MAX_EVENTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Body must be an event or an array of 1 to " + MAX_EVENTS + " events");
        }

        // Rejeição é por evento: um evento ruim (inclusive application divergente) não derruba o lote.
        List<LogEvent> valid = new ArrayList<>();
        List<BatchResponse.Rejected> rejected = new ArrayList<>();
        for (int i = 0; i < json.size(); i++) {
            String reason;
            try {
                LogEvent event = parse(json.get(i));
                reason = validator.validate(event).stream()
                        .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                        .sorted()
                        .collect(Collectors.joining("; "));
                if (reason.isEmpty()) {
                    reason = mismatch(event, application);
                }
                if (reason == null) {
                    valid.add(event);
                }
            } catch (IllegalArgumentException e) {
                reason = e.getMessage();
            }
            if (reason != null) {
                rejected.add(new BatchResponse.Rejected(i, reason));
            }
        }
        service.ingestAll(valid, application);
        return ResponseEntity.ok(new BatchResponse(valid.size(), rejected));
    }

    private LogEvent parse(JsonNode node) {
        if (!node.isObject()) {
            throw new IllegalArgumentException("Event must be a JSON object");
        }
        try {
            return objectMapper.treeToValue(node, LogEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid event: " + e.getOriginalMessage());
        }
    }

    private static String mismatch(LogEvent event, String application) {
        return event.application() == null || event.application().equals(application) ? null
                : "Field application must match the API key's application (" + application + ")";
    }

    @GetMapping
    public ResponseEntity<PageResponse<LogEventResponse>> search(
            @RequestParam(required = false) String application,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) LogLevel level,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        PageResponse<LogEventResponse> response = service.search(
                application,
                environment,
                level,
                from,
                to,
                page,
                size
        );
        return ResponseEntity.ok(response);
    }
}

