package com.petclinic.vet.dto;

import com.petclinic.vet.Vet;

import java.io.Serializable;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class VetDto implements Serializable {
    private Integer id;
    private String firstName;
    private String lastName;
    private List<SpecialtyDto> specialties;

    public VetDto() {
    }

    public VetDto(Vet vet) {
        this.id = vet.getId();
        this.firstName = vet.getFirstName();
        this.lastName = vet.getLastName();
        this.specialties = vet.getSpecialties().stream()
                .map(SpecialtyDto::new)
                .sorted(Comparator.comparing(SpecialtyDto::getName))
                .collect(Collectors.toList());
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public List<SpecialtyDto> getSpecialties() {
        return specialties;
    }

    public void setSpecialties(List<SpecialtyDto> specialties) {
        this.specialties = specialties;
    }
}
