package com.dbiq.agents.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "monitored_warehouses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MonitoredWarehouse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "connection_id", nullable = false)
    private Long connectionId;

    @Column(name = "warehouse_name", nullable = false)
    private String warehouseName;

    private Boolean enabled = true;

    @Column(name = "thresholds_json", columnDefinition = "JSON")
    private String thresholdsJson;
}
