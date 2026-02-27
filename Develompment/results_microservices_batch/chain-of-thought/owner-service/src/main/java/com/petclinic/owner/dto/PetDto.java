package com.petclinic.owner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import java.util.Set;

public class PetDto {
    private Integer id;
    @NotBlank
    private String name;
    @NotNull
    @PastOrPresent
    private LocalDate birthDate;
    @NotNull
    private PetTypeDto type;
    private Set<VisitDto> visits;

    // Getters and Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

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

    public Set<VisitDto> getVisits() {
        return visits;
    }

    public void setVisits(Set<VisitDto> visits) {
        this.visits = visits;
    }
}
