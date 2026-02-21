package com.dbiq.agents.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "connection_id", nullable = false)
    private Long connectionId;

    @Column(nullable = false)
    private String type; // SPILL, LONG_RUNNING, BLOCKING, INEFFICIENT

    @Column(nullable = false)
    private String severity; // LOW, MEDIUM, HIGH, CRITICAL

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "query_id")
    private String queryId;

    @Column(name = "detected_at")
    private LocalDateTime detectedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(nullable = false)
    private String status = "OPEN"; // OPEN, RESOLVED, IGNORED

    @Column(name = "mitigation_action")
    private String mitigationAction;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @PrePersist
    protected void onCreate() {
        detectedAt = LocalDateTime.now();
    }
}
