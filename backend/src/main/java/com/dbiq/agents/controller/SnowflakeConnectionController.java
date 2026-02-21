package com.dbiq.agents.controller;

import com.dbiq.agents.exception.ResourceNotFoundException;
import com.dbiq.agents.model.SnowflakeConnection;
import com.dbiq.agents.repository.SnowflakeConnectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/snowflake/connections")
@RequiredArgsConstructor
public class SnowflakeConnectionController {

    private final SnowflakeConnectionRepository connectionRepository;

    @GetMapping
    public List<SnowflakeConnection> getAllConnections() {
        return connectionRepository.findAll();
    }

    @PostMapping
    public SnowflakeConnection createConnection(@RequestBody SnowflakeConnection connection) {
        return connectionRepository.save(connection);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SnowflakeConnection> updateConnection(@PathVariable Long id, @RequestBody SnowflakeConnection connectionDetails) {
        SnowflakeConnection connection = connectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Connection not found with id: " + id));

        connection.setAccount(connectionDetails.getAccount());
        connection.setWarehouse(connectionDetails.getWarehouse());
        connection.setDatabaseName(connectionDetails.getDatabaseName());
        connection.setSchemaName(connectionDetails.getSchemaName());
        connection.setRole(connectionDetails.getRole());
        connection.setUsername(connectionDetails.getUsername());
        connection.setAuthType(connectionDetails.getAuthType());

        return ResponseEntity.ok(connectionRepository.save(connection));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteConnection(@PathVariable Long id) {
        SnowflakeConnection connection = connectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Connection not found with id: " + id));

        connectionRepository.delete(connection);
        return ResponseEntity.ok().build();
    }
}
