package com.dbiq.agents.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "snowflake_connections")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class SnowflakeConnection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String account;

    @Column(nullable = false)
    private String warehouse;

    @Column(name = "database_name", nullable = false)
    private String databaseName;

    @Column(name = "schema_name", nullable = false)
    private String schemaName;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private String username;

    @Column(name = "auth_type", nullable = false)
    private String authType; // PASSWORD, KEYPAIR

    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
