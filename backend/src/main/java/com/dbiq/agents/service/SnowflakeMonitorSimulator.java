package com.dbiq.agents.service;

import com.dbiq.agents.model.Incident;
import com.dbiq.agents.model.QueryEvent;
import com.dbiq.agents.repository.IncidentRepository;
import com.dbiq.agents.repository.QueryEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "simulator.enabled", havingValue = "true")
public class SnowflakeMonitorSimulator {

    private final QueryEventRepository queryEventRepository;
    private final IncidentRepository incidentRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Scheduled(fixedRateString = "${simulator.interval-ms:30000}")
    public void generateMockMetrics() {
        // Randomly generate a query event
        boolean generateSpill = ThreadLocalRandom.current().nextInt(100) < 30; // 30% chance for an issue

        QueryEvent event = new QueryEvent();
        event.setConnectionId(1L); // Using seeded connection
        event.setQueryId(UUID.randomUUID().toString());
        event.setUserName(generateSpill ? "DATA_SCIENTIST_1" : "ETL_USER");
        event.setWarehouse("COMPUTE_WH");
        event.setStartTime(LocalDateTime.now().minusMinutes(generateSpill ? 7 : 1));
        event.setEndTime(LocalDateTime.now());
        event.setDurationMs(generateSpill ? 420000L : 1500L);
        event.setStatus("SUCCESS");
        event.setRowsScanned(generateSpill ? 150000000L : 1200L);
        event.setBytesSpilledLocal(generateSpill ? 10485760L : 0L); // 10MB
        event.setBytesSpilledRemote(0L);
        event.setCreditsEstimate(generateSpill ? 0.8 : 0.01);
        
        if (generateSpill) {
            event.setSqlTextPreview("SELECT * FROM fact_sales LEFT JOIN dim_users ON fact_sales.id = dim_users.sales_id WHERE dim_users.status = 'ACTIVE';");
        } else {
            event.setSqlTextPreview("SELECT count(*) FROM users WHERE created_at > CURRENT_DATE;");
        }

        queryEventRepository.save(event);

        if (generateSpill) {
            Incident incident = new Incident();
            incident.setConnectionId(1L);
            incident.setType("HIGH_SPILL");
            incident.setSeverity("HIGH");
            incident.setTitle("Excessive Local Spill Detected");
            incident.setDescription("Query " + event.getQueryId() + " generated 10MB of local spill. Consider scaling the warehouse or optimizing the join condition.");
            incident.setQueryId(event.getQueryId());
            incident.setAiSummary("The query performs a massive hash join causing local disk spill. Recommended to add pruning filters or cluster the tables.");
            
            incidentRepository.save(incident);
            
            // Broadcast live incident creation to connected clients
            messagingTemplate.convertAndSend("/topic/incidents", incident);
        }
    }
}
