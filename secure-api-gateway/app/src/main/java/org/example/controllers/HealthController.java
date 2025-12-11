package org.example.controllers;

import java.util.HashMap;
import java.util.Map;

import org.example.services.UserServiceClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/health")
public class HealthController {

    @Autowired
    private UserServiceClient userServiceClient;

    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("gateway", "UP");
        health.put("userService", userServiceClient.isServiceAvailable() ? "UP" : "DOWN");

        return userServiceClient.checkServiceHealth()
                .then(Mono.defer(() -> {
                    health.put("userService", userServiceClient.isServiceAvailable() ? "UP" : "DOWN");
                    return Mono.just(ResponseEntity.ok(health));
                }))
                .onErrorResume(e -> {
                    health.put("userService", "DOWN");
                    health.put("error", e.getMessage());
                    return Mono.just(ResponseEntity.status(503).body(health));
                });
    }
}
