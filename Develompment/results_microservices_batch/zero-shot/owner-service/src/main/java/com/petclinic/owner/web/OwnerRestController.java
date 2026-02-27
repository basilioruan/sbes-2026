package com.petclinic.owner.web;

import com.petclinic.owner.dto.OwnerRequest;
import com.petclinic.owner.dto.OwnerResponse;
import com.petclinic.owner.service.OwnerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/owners")
public class OwnerRestController {

    private final OwnerService ownerService;

    public OwnerRestController(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @PostMapping
    public ResponseEntity<OwnerResponse> createOwner(@Valid @RequestBody OwnerRequest ownerRequest) {
        OwnerResponse newOwner = ownerService.createOwner(ownerRequest);
        return new ResponseEntity<>(newOwner, HttpStatus.CREATED);
    }

    @PutMapping("/{ownerId}")
    public ResponseEntity<OwnerResponse> updateOwner(@PathVariable("ownerId") Integer ownerId,
                                                     @Valid @RequestBody OwnerRequest ownerRequest) {
        OwnerResponse updatedOwner = ownerService.updateOwner(ownerId, ownerRequest);
        return new ResponseEntity<>(updatedOwner, HttpStatus.OK);
    }

    @GetMapping("/{ownerId}")
    public ResponseEntity<OwnerResponse> getOwnerById(@PathVariable("ownerId") Integer ownerId) {
        OwnerResponse owner = ownerService.getOwnerById(ownerId);
        return new ResponseEntity<>(owner, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> findOwners(
            @RequestParam(defaultValue = "") String lastName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) { // Default page size as in monolith's findPaginatedForOwnersLastName

        Page<OwnerResponse> ownersPage = ownerService.findOwnersByLastName(lastName, page, size);

        if (ownersPage.isEmpty() && !lastName.isEmpty()) {
            return new ResponseEntity<>(Collections.singletonMap("message", "No owners found with last name starting with '" + lastName + "'."), HttpStatus.NOT_FOUND);
        }

        if (ownersPage.getTotalElements() == 1 && !lastName.isEmpty()) {
            // Original UI redirected to details if only one found. For API, return a list containing the single owner.
            // Or return the single owner directly
            // For now, consistent with Page<OwnerResponse> contract
        }

        Map<String, Object> response = Map.of(
                "currentPage", ownersPage.getNumber(),
                "totalPages", ownersPage.getTotalPages(),
                "totalItems", ownersPage.getTotalElements(),
                "owners", ownersPage.getContent()
        );
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/pettypes")
    public ResponseEntity<List<String>> getAllPetTypes() {
        List<String> petTypeNames = ownerService.findAllPetTypes().stream()
                .map(type -> type.getName())
                .toList();
        return new ResponseEntity<>(petTypeNames, HttpStatus.OK);
    }
}
