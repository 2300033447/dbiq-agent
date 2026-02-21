package com.dbiq.agents.repository;

import com.dbiq.agents.model.SnowflakeConnection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SnowflakeConnectionRepository extends JpaRepository<SnowflakeConnection, Long> {
}
