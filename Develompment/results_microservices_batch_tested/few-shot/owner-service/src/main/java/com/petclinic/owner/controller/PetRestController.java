package com.petclinic.owner.controller;

import com.petclinic.owner.dto.PetDto;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.PetType;
import com.petclinic.owner.repository.OwnerRepository;
import com.petclinic.owner.repository.PetRepository;
import com.petclinic.owner.repository.PetTypeRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class PetRestController {

    private final PetRepository pets;
    private final OwnerRepository owners;
    private final PetTypeRepository petTypes;

    public PetRestController(PetRepository pets, OwnerRepository owners, PetTypeRepository petTypes) {
        this.pets = pets;
        this.owners = owners;
        this.petTypes = petTypes;
    }

    @GetMapping("/owners/{ownerId}/pets")
    public ResponseEntity<List<Pet>> getPetsByOwnerId(@PathVariable Integer ownerId) {
        if (!owners.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId);
        }
        return ResponseEntity.ok(pets.findByOwnerId(ownerId));
    }

    @GetMapping("/pets/{petId}")
    public ResponseEntity<Pet> getPetById(@PathVariable Integer petId) {
        return pets.findByIdWithVisits(petId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId));
    }

    @PostMapping("/owners/{ownerId}/pets")
    public ResponseEntity<Pet> createPet(@PathVariable Integer ownerId, @Valid @RequestBody PetDto petDto) {
        if (!Objects.equals(ownerId, petDto.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID in path and request body must match.");
        }

        Owner owner = owners.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));

        PetType petType = petTypes.findById(petDto.getTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "PetType not found with id: " + petDto.getTypeId()));

        if (pets.findByOwnerIdAndName(ownerId, petDto.getName()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet with name '" + petDto.getName() + "' already exists for owner " + ownerId);
        }

        Pet pet = new Pet();
        pet.setName(petDto.getName());
        pet.setBirthDate(petDto.getBirthDate());
        pet.setType(petType);
        pet.setOwner(owner);

        pets.save(pet);
        return ResponseEntity.status(HttpStatus.CREATED).body(pet);
    }

    @PutMapping("/pets/{petId}")
    public ResponseEntity<Pet> updatePet(@PathVariable Integer petId, @Valid @RequestBody PetDto petDto) {
        if (!Objects.equals(petId, petDto.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet ID in path and request body must match.");
        }

        return pets.findById(petId).map(existingPet -> {
            Owner owner = owners.findById(petDto.getOwnerId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + petDto.getOwnerId()));

            PetType petType = petTypes.findById(petDto.getTypeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "PetType not found with id: " + petDto.getTypeId()));

            // Check for duplicate name for the same owner, excluding the current pet
            Optional<Pet> petWithSameName = pets.findByOwnerIdAndName(owner.getId(), petDto.getName());
            if (petWithSameName.isPresent() && !Objects.equals(petWithSameName.get().getId(), petId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet with name '" + petDto.getName() + "' already exists for owner " + owner.getId());
            }

            existingPet.setName(petDto.getName());
            existingPet.setBirthDate(petDto.getBirthDate());
            existingPet.setType(petType);
            existingPet.setOwner(owner); // Owner can theoretically be changed

            pets.save(existingPet);
            return ResponseEntity.ok(existingPet);
        }).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId));
    }

    @DeleteMapping("/pets/{petId}")
    public ResponseEntity<Void> deletePet(@PathVariable Integer petId) {
        if (!pets.existsById(petId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId);
        }
        pets.deleteById(petId);
        return ResponseEntity.noContent().build();
    }
}
