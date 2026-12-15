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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LogEventService {

    private static final Logger log = LoggerFactory.getLogger(LogEventService.class);

    private final LogEventRepository repository;
    private final LogEventMapper mapper;
    private final int retentionDays;

    public LogEventService(LogEventRepository repository, LogEventMapper mapper,
                           @Value("${loghub.retention.days}") int retentionDays) {
        this.repository = repository;
        this.mapper = mapper;
        this.retentionDays = retentionDays;
    }

    /** Apaga eventos com timestamp mais antigo que LOGHUB_RETENTION_DAYS (0 desliga). */
    @Scheduled(cron = "${loghub.retention.cron}")
    @Transactional
    public void purgeExpired() {
        if (retentionDays <= 0) {
            return;
        }
        int deleted = repository.deleteOlderThan(Instant.now().minus(retentionDays, ChronoUnit.DAYS));
        log.info("Retention: deleted {} log events older than {} days", deleted, retentionDays);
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

