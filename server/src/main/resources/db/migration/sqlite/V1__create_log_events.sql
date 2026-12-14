-- Espelho de ../postgresql; só o identity muda.
CREATE TABLE log_events (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    application  VARCHAR(255) NOT NULL,
    environment  VARCHAR(255) NOT NULL,
    level        VARCHAR(255) NOT NULL,
    message      TEXT NOT NULL,
    timestamp    TIMESTAMP NOT NULL,
    trace_id     VARCHAR(255),
    metadata     TEXT,
    sdk_language VARCHAR(255),
    sdk_version  VARCHAR(255)
);

CREATE INDEX idx_application ON log_events (application);
CREATE INDEX idx_environment ON log_events (environment);
CREATE INDEX idx_level ON log_events (level);
CREATE INDEX idx_timestamp ON log_events (timestamp);
