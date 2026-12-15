package io.loghub.loghub_api.service;

import io.loghub.loghub_api.dto.*;
import io.loghub.loghub_api.entity.LogEventEntity;
import io.loghub.loghub_api.mapper.LogEventMapper;
import io.loghub.loghub_api.repository.LogEventRepository;
import io.loghub.loghub_api.repository.LogEventSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class LogEventService {

    private final LogEventRepository repository;
    private final LogEventMapper mapper;

    public LogEventService(LogEventRepository repository, LogEventMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public LogEventResponse ingest(LogEvent logEvent, String application) {
        LogEventEntity entity = mapper.toEntity(logEvent);
        entity.setApplication(application);
        LogEventEntity saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    /** Um commit por lote: no SQLite é isso que pesa, não o número de INSERTs. */
    @Transactional
    public void ingestAll(List<LogEvent> events, String application) {
        // ponytail: IDENTITY desliga o batch de JDBC do Hibernate; JdbcTemplate.batchUpdate se o volume pedir.
        repository.saveAll(events.stream().map(e -> {
            LogEventEntity entity = mapper.toEntity(e);
            entity.setApplication(application);
            return entity;
        }).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<LogEventResponse> search(
            String application,
            String environment,
            LogLevel level,
            Instant from,
            Instant to,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        Page<LogEventEntity> result = repository.findAll(
                LogEventSpecifications.withFilters(application, environment, level, from, to),
                pageable
        );

        return new PageResponse<>(
                result.getContent().stream()
                        .map(mapper::toResponse)
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }
}

