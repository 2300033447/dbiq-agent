package com.dbiq.agents.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "recommendations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Recommendation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_id", nullable = false)
    private Long incidentId;

    @Column(name = "recommendation_type")
    private String recommendationType;

    @Column(name = "original_sql", columnDefinition = "TEXT")
    private String originalSql;

    @Column(name = "optimized_sql", columnDefinition = "TEXT")
    private String optimizedSql;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private Integer confidence;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
