CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE snowflake_connections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account VARCHAR(255) NOT NULL,
    warehouse VARCHAR(255) NOT NULL,
    database_name VARCHAR(255) NOT NULL,
    schema_name VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    username VARCHAR(255) NOT NULL,
    auth_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE monitored_warehouses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    connection_id BIGINT NOT NULL,
    warehouse_name VARCHAR(255) NOT NULL,
    enabled BOOLEAN DEFAULT TRUE,
    thresholds_json JSON,
    FOREIGN KEY (connection_id) REFERENCES snowflake_connections(id) ON DELETE CASCADE
);

CREATE TABLE query_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    connection_id BIGINT NOT NULL,
    query_id VARCHAR(255) NOT NULL,
    user_name VARCHAR(255) NOT NULL,
    warehouse VARCHAR(255) NOT NULL,
    start_time TIMESTAMP,
    end_time TIMESTAMP,
    duration_ms BIGINT,
    status VARCHAR(50),
    rows_scanned BIGINT,
    bytes_spilled_local BIGINT,
    bytes_spilled_remote BIGINT,
    credits_estimate DOUBLE,
    sql_text_hash VARCHAR(64),
    sql_text_preview TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (connection_id) REFERENCES snowflake_connections(id) ON DELETE CASCADE
);

CREATE TABLE incidents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    connection_id BIGINT NOT NULL,
    type VARCHAR(100) NOT NULL,
    severity VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    query_id VARCHAR(255),
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL,
    status VARCHAR(50) DEFAULT 'OPEN',
    mitigation_action VARCHAR(255),
    ai_summary TEXT,
    FOREIGN KEY (connection_id) REFERENCES snowflake_connections(id) ON DELETE CASCADE
);

CREATE TABLE recommendations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    recommendation_type VARCHAR(100),
    original_sql TEXT,
    optimized_sql TEXT,
    explanation TEXT,
    confidence INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (incident_id) REFERENCES incidents(id) ON DELETE CASCADE
);

CREATE TABLE blocked_queries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    connection_id BIGINT NOT NULL,
    blocking_query_id VARCHAR(255) NOT NULL,
    blocked_query_id VARCHAR(255) NOT NULL,
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (connection_id) REFERENCES snowflake_connections(id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    action VARCHAR(255) NOT NULL,
    metadata_json JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
