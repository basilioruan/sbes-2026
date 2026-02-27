package com.petclinic.owner.controller;

import com.petclinic.owner.dto.OwnerDto;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.repository.OwnerRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/owners")
public class OwnerRestController {

    private final OwnerRepository owners;

    public OwnerRestController(OwnerRepository owners) {
        this.owners = owners;
    }

    @GetMapping
    public ResponseEntity<List<Owner>> findAllOwners(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String lastName) {

        int pageSize = 5;
        Pageable pageable = PageRequest.of(page - 1, pageSize);

        Page<Owner> ownersPage;
        if (lastName != null && !lastName.isEmpty()) {
            ownersPage = owners.findByLastNameStartingWith(lastName, pageable);
        } else {
            ownersPage = owners.findAll(pageable);
        }

        if (ownersPage.isEmpty() && lastName != null && !lastName.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No owners found with last name starting with: " + lastName);
        }

        return ResponseEntity.ok(ownersPage.getContent());
    }

    @GetMapping("/{ownerId}")
    public ResponseEntity<Owner> getOwnerById(@PathVariable("ownerId") Integer ownerId) {
        return owners.findById(ownerId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));
    }

    @PostMapping
    public ResponseEntity<Owner> createOwner(@Valid @RequestBody OwnerDto ownerDto) {
        Owner owner = new Owner();
        owner.setFirstName(ownerDto.getFirstName());
        owner.setLastName(ownerDto.getLastName());
        owner.setAddress(ownerDto.getAddress());
        owner.setCity(ownerDto.getCity());
        owner.setTelephone(ownerDto.getTelephone());
        this.owners.save(owner);
        return ResponseEntity.status(HttpStatus.CREATED).body(owner);
    }

    @PutMapping("/{ownerId}")
    public ResponseEntity<Owner> updateOwner(@PathVariable("ownerId") Integer ownerId, @Valid @RequestBody OwnerDto ownerDto) {
        return owners.findById(ownerId).map(existingOwner -> {
            existingOwner.setFirstName(ownerDto.getFirstName());
            existingOwner.setLastName(ownerDto.getLastName());
            existingOwner.setAddress(ownerDto.getAddress());
            existingOwner.setCity(ownerDto.getCity());
            existingOwner.setTelephone(ownerDto.getTelephone());
            this.owners.save(existingOwner);
            return ResponseEntity.ok(existingOwner);
        }).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));
    }

    @DeleteMapping("/{ownerId}")
    public ResponseEntity<Void> deleteOwner(@PathVariable("ownerId") Integer ownerId) {
        if (!owners.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId);
        }
        owners.deleteById(ownerId);
        return ResponseEntity.noContent().build();
    }
}
