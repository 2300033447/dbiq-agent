-- Seed Admin User (password is 'admin' hashed with BCrypt)
INSERT INTO users (name, email, password_hash, role) 
VALUES ('Admin User', 'admin@dbiq.com', '$2a$10$tZ2cRz1U4O9w0lH4q8L1OehjOzHuyf/qgjOfzpRTZ/NYl6zySE3yz', 'ADMIN');

-- Seed a Mock Snowflake Connection
INSERT INTO snowflake_connections (account, warehouse, database_name, schema_name, role, username, auth_type)
VALUES ('xy12345.us-east-1', 'COMPUTE_WH', 'DBIQ_DB', 'PUBLIC', 'SYSADMIN', 'SVC_DBIQ', 'PASSWORD');

-- Enable Monitoring for a Warehouse
INSERT INTO monitored_warehouses (connection_id, warehouse_name, enabled, thresholds_json)
VALUES (1, 'COMPUTE_WH', TRUE, '{"spill_bytes_threshold": 1048576, "long_query_mins": 5, "queue_threshold": 10}');

-- Mock Query Event
INSERT INTO query_events (connection_id, query_id, user_name, warehouse, start_time, end_time, duration_ms, status, rows_scanned, bytes_spilled_local, bytes_spilled_remote, credits_estimate, sql_text_hash, sql_text_preview)
VALUES (1, '01ab-23cd-45ef', 'JOHN_DOE', 'COMPUTE_WH', DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_SUB(NOW(), INTERVAL 9 MINUTE), 60000, 'SUCCESS', 15000000, 5000000, 0, 0.05, 'hash1', 'SELECT * FROM sales a CROSS JOIN users b;');

-- Mock Incident for the above event
INSERT INTO incidents (connection_id, type, severity, title, description, query_id, status)
VALUES (1, 'CROSS_JOIN_EXPLOSION', 'HIGH', 'Massive Cross Join Detected', 'Query ID 01ab-23cd-45ef caused a 5MB local spill due to a cross join without filters.', '01ab-23cd-45ef', 'OPEN');

-- Mock Recommendation for the above incident
INSERT INTO recommendations (incident_id, recommendation_type, original_sql, optimized_sql, explanation, confidence)
VALUES (1, 'OPTIMIZATION', 'SELECT * FROM sales a CROSS JOIN users b;', 'SELECT s.id, s.amount, u.name FROM sales s JOIN users u ON s.user_id = u.id;', 'Replaced CROSS JOIN with an INNER JOIN on user_id, and removed SELECT * to project only needed columns. This prevents cartesian explosion.', 95);

-- Mock Audit Log
INSERT INTO audit_logs (user_id, action, metadata_json)
VALUES (1, 'CREATE_CONNECTION', '{"connection_id": 1}');
