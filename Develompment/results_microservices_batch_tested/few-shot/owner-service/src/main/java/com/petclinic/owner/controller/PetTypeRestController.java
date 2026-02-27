package com.petclinic.owner.controller;

import com.petclinic.owner.model.PetType;
import com.petclinic.owner.repository.PetTypeRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pettypes")
public class PetTypeRestController {

    private final PetTypeRepository petTypes;

    public PetTypeRestController(PetTypeRepository petTypes) {
        this.petTypes = petTypes;
    }

    @GetMapping
    public ResponseEntity<List<PetType>> getAllPetTypes() {
        return ResponseEntity.ok(petTypes.findPetTypes());
    }
}
