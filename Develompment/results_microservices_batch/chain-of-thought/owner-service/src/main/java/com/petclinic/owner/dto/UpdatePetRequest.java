package com.petclinic.owner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

public class UpdatePetRequest {
    @NotBlank
    private String name;
    @NotNull
    @PastOrPresent(message = "Birth date must be in the past or present")
    private LocalDate birthDate;
    @NotNull(message = "Pet type cannot be null")
    private PetTypeDto type; // Should include ID for existing type

    // Getters and Setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public PetTypeDto getType() {
        return type;
    }

    public void setType(PetTypeDto type) {
        this.type = type;
    }
}
