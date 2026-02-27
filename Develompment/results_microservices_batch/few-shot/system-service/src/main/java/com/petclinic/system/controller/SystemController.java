package com.petclinic.system.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api")
public class SystemController {

    private final RestTemplate restTemplate;

    public SystemController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public ResponseEntity<String> welcome() {
        // This endpoint could be used as a simple health check or gateway landing page.
        // TODO: In a real scenario, this might aggregate data from other services
        // Example: String ownerServiceStatus = restTemplate.getForObject("http://owner-service:8081/api/health", String.class);
        return ResponseEntity.ok("Welcome to PetClinic System Service!");
    }

    @GetMapping("/oups")
    public ResponseEntity<String> triggerException() {
        throw new RuntimeException(
                "Expected: controller used to showcase what " + "happens when an exception is thrown");
    }
}
