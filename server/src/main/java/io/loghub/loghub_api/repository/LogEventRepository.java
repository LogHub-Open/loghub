package io.loghub.loghub_api.repository;

import io.loghub.loghub_api.entity.LogEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface LogEventRepository extends JpaRepository<LogEventEntity, Long>, JpaSpecificationExecutor<LogEventEntity> {

    /** DELETE em massa pelo índice de timestamp, sem carregar as entidades. */
    @Modifying
    @Query("delete from LogEventEntity e where e.timestamp < :cutoff")
    int deleteOlderThan(Instant cutoff);
}
