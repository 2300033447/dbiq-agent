package com.dbiq.agents.repository;

import com.dbiq.agents.model.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {
    List<Recommendation> findByIncidentId(Long incidentId);
}
