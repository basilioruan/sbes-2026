package com.petclinic.owner.web;

import com.petclinic.owner.dto.PetRequest;
import com.petclinic.owner.dto.PetResponse;
import com.petclinic.owner.dto.PetTypeResponse;
import com.petclinic.owner.model.PetType;
import com.petclinic.owner.service.OwnerService; // For PetType population
import com.petclinic.owner.service.PetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/owners/{ownerId}/pets")
public class PetRestController {

    private final PetService petService;
    private final OwnerService ownerService; // To get pet types

    public PetRestController(PetService petService, OwnerService ownerService) {
        this.petService = petService;
        this.ownerService = ownerService;
    }

    @GetMapping("/types")
    public ResponseEntity<List<PetTypeResponse>> getPetTypes() {
        List<PetTypeResponse> types = ownerService.findAllPetTypes().stream()
                .map(type -> {
                    PetTypeResponse response = new PetTypeResponse();
                    response.setId(type.getId());
                    response.setName(type.getName());
                    return response;
                })
                .collect(Collectors.toList());
        return new ResponseEntity<>(types, HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<PetResponse> createPet(@PathVariable("ownerId") Integer ownerId,
                                                 @Valid @RequestBody PetRequest petRequest) {
        PetResponse newPet = petService.createPet(ownerId, petRequest);
        return new ResponseEntity<>(newPet, HttpStatus.CREATED);
    }

    @PutMapping("/{petId}")
    public ResponseEntity<PetResponse> updatePet(@PathVariable("ownerId") Integer ownerId,
                                                 @PathVariable("petId") Integer petId,
                                                 @Valid @RequestBody PetRequest petRequest) {
        // Ensure ID in request body matches path variable, if provided.
        // For consistency, we might enforce petRequest.id == petId, but not strictly required
        // as the path variable is the canonical ID.
        petRequest.setId(petId);
        PetResponse updatedPet = petService.updatePet(ownerId, petId, petRequest);
        return new ResponseEntity<>(updatedPet, HttpStatus.OK);
    }

    @GetMapping("/{petId}")
    public ResponseEntity<PetResponse> getPetById(@PathVariable("ownerId") Integer ownerId,
                                                  @PathVariable("petId") Integer petId) {
        PetResponse pet = petService.getPetById(ownerId, petId);
        return new ResponseEntity<>(pet, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<List<PetResponse>> getAllPetsForOwner(@PathVariable("ownerId") Integer ownerId) {
        List<PetResponse> pets = petService.getAllPetsForOwner(ownerId);
        return new ResponseEntity<>(pets, HttpStatus.OK);
    }
}
