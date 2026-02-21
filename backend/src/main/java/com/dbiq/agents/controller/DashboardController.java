package com.dbiq.agents.controller;

import com.dbiq.agents.repository.IncidentRepository;
import com.dbiq.agents.repository.QueryEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final IncidentRepository incidentRepository;
    private final QueryEventRepository queryEventRepository;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        long openIncidents = incidentRepository.findByStatus("OPEN").size();
        long totalQueries = queryEventRepository.count();

        Map<String, Object> summary = new HashMap<>();
        summary.put("openIncidents", openIncidents);
        summary.put("totalQueriesMonitored", totalQueries);
        summary.put("activeWarehouses", 1); // Mocked for now
        summary.put("costEstimate", 42.50); // Mocked for now

        return ResponseEntity.ok(summary);
    }
}
