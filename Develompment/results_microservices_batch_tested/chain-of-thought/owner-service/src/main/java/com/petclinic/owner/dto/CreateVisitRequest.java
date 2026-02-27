package com.petclinic.owner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

public class CreateVisitRequest {
    @PastOrPresent(message = "Visit date must be in the past or present")
    private LocalDate date;
    @NotBlank
    private String description;

    public CreateVisitRequest() {
        this.date = LocalDate.now();
    }

    // Getters and Setters
    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
