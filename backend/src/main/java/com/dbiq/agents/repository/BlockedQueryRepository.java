package com.dbiq.agents.repository;

import com.dbiq.agents.model.BlockedQuery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockedQueryRepository extends JpaRepository<BlockedQuery, Long> {
}
