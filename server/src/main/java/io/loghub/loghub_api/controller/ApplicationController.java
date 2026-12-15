package io.loghub.loghub_api.controller;

import io.loghub.loghub_api.entity.ApplicationEntity;
import io.loghub.loghub_api.repository.ApplicationRepository;
import io.loghub.loghub_api.service.ApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/** Aplicações e chaves de ingestão. Exige a sessão do admin (AuthFilter). */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    public record ApplicationResponse(Long id, String name, Instant createdAt, Instant revokedAt) {
        static ApplicationResponse of(ApplicationEntity app) {
            return new ApplicationResponse(app.getId(), app.getName(), app.getCreatedAt(), app.getRevokedAt());
        }
    }

    public record CreateRequest(@NotBlank @Size(max = 255) String name) {}

    /** A chave em claro só aparece nesta resposta. */
    public record CreatedResponse(String name, String key) {}

    private final ApplicationRepository repository;
    private final ApplicationService service;

    public ApplicationController(ApplicationRepository repository, ApplicationService service) {
        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public List<ApplicationResponse> list() {
        return repository.findAll(Sort.by("name")).stream().map(ApplicationResponse::of).toList();
    }

    @PostMapping
    public ResponseEntity<CreatedResponse> create(@Valid @RequestBody CreateRequest body) {
        String name = body.name().trim();
        if (repository.existsByName(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Application " + name + " already exists");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedResponse(name, service.create(name)));
    }

    @PostMapping("/{id}/revoke")
    @Transactional
    public ResponseEntity<Void> revoke(@PathVariable Long id) {
        ApplicationEntity app = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (app.getRevokedAt() == null) {
            app.setRevokedAt(Instant.now());
        }
        return ResponseEntity.noContent().build();
    }
}
