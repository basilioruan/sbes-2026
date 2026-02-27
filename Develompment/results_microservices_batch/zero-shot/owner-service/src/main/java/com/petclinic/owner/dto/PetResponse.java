package com.petclinic.owner.dto;

import java.time.LocalDate;
import java.util.List;

public class PetResponse {
    private Integer id;
    private String name;
    private LocalDate birthDate;
    private PetTypeResponse type;
    private List<VisitResponse> visits;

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

    public PetTypeResponse getType() {
        return type;
    }

    public void setType(PetTypeResponse type) {
        this.type = type;
    }

    public List<VisitResponse> getVisits() {
        return visits;
    }

    public void setVisits(List<VisitResponse> visits) {
        this.visits = visits;
    }
}
