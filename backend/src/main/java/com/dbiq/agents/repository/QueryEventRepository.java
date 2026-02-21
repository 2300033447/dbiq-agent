package com.dbiq.agents.repository;

import com.dbiq.agents.model.QueryEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QueryEventRepository extends JpaRepository<QueryEvent, Long> {
    List<QueryEvent> findTop50ByOrderByStartTimeDesc();
}
