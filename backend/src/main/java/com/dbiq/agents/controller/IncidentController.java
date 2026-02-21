package com.dbiq.agents.controller;

import com.dbiq.agents.exception.ResourceNotFoundException;
import com.dbiq.agents.model.Incident;
import com.dbiq.agents.model.Recommendation;
import com.dbiq.agents.repository.IncidentRepository;
import com.dbiq.agents.repository.RecommendationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentRepository incidentRepository;
    private final RecommendationRepository recommendationRepository;

    @GetMapping
    public List<Incident> getIncidents(@RequestParam(required = false) String status) {
        if (status != null && !status.isEmpty()) {
            return incidentRepository.findByStatus(status);
        }
        return incidentRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getIncidentById(@PathVariable Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));
        
        List<Recommendation> recommendations = recommendationRepository.findByIncidentId(id);

        Map<String, Object> response = new HashMap<>();
        response.put("incident", incident);
        response.put("recommendations", recommendations);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<Incident> resolveIncident(@PathVariable Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));
        
        incident.setStatus("RESOLVED");
        incident.setResolvedAt(LocalDateTime.now());
        
        return ResponseEntity.ok(incidentRepository.save(incident));
    }
}
