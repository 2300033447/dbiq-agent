package com.dbiq.agents.repository;

import com.dbiq.agents.model.MonitoredWarehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MonitoredWarehouseRepository extends JpaRepository<MonitoredWarehouse, Long> {
    List<MonitoredWarehouse> findByEnabledTrue();
}
