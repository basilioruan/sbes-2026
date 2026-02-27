package com.petclinic.vet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching // Enable caching for @Cacheable on repository methods
public class VetServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(VetServiceApplication.class, args);
    }
}
