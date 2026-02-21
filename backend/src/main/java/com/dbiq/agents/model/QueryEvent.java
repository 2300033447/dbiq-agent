package com.dbiq.agents.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "query_events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class QueryEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "connection_id", nullable = false)
    private Long connectionId;

    @Column(name = "query_id", nullable = false)
    private String queryId;

    @Column(name = "user_name", nullable = false)
    private String userName;

    @Column(nullable = false)
    private String warehouse;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "duration_ms")
    private Long durationMs;

    private String status;

    @Column(name = "rows_scanned")
    private Long rowsScanned;

    @Column(name = "bytes_spilled_local")
    private Long bytesSpilledLocal;

    @Column(name = "bytes_spilled_remote")
    private Long bytesSpilledRemote;

    @Column(name = "credits_estimate")
    private Double creditsEstimate;

    @Column(name = "sql_text_hash")
    private String sqlTextHash;

    @Column(name = "sql_text_preview", columnDefinition = "TEXT")
    private String sqlTextPreview;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
