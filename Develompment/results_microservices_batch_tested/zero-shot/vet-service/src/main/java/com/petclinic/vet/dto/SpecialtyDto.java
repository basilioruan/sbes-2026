package com.petclinic.vet.dto;

import com.petclinic.vet.model.Specialty;

import java.io.Serializable;

public class SpecialtyDto implements Serializable {
    private Integer id;
    private String name;

    public SpecialtyDto() {
    }

    public SpecialtyDto(Specialty specialty) {
        this.id = specialty.getId();
        this.name = specialty.getName();
    }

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
}
