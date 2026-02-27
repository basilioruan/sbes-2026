package com.petclinic.owner.controller;

import com.petclinic.owner.dto.VisitDto;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.Visit;
import com.petclinic.owner.repository.PetRepository;
import com.petclinic.owner.repository.VisitRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api")
public class VisitRestController {

    private final VisitRepository visits;
    private final PetRepository pets;

    public VisitRestController(VisitRepository visits, PetRepository pets) {
        this.visits = visits;
        this.pets = pets;
    }

    @GetMapping("/pets/{petId}/visits")
    public ResponseEntity<List<Visit>> getVisitsByPetId(@PathVariable Integer petId) {
        if (!pets.existsById(petId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId);
        }
        return ResponseEntity.ok(visits.findByPetId(petId));
    }

    @GetMapping("/visits/{visitId}")
    public ResponseEntity<Visit> getVisitById(@PathVariable Integer visitId) {
        return visits.findById(visitId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found with id: " + visitId));
    }

    @PostMapping("/pets/{petId}/visits")
    public ResponseEntity<Visit> createVisit(@PathVariable Integer petId, @Valid @RequestBody VisitDto visitDto) {
        if (!Objects.equals(petId, visitDto.getPetId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet ID in path and request body must match.");
        }

        Pet pet = pets.findById(petId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId));

        Visit visit = new Visit();
        visit.setDate(visitDto.getDate());
        visit.setDescription(visitDto.getDescription());
        visit.setPet(pet);

        visits.save(visit);
        return ResponseEntity.status(HttpStatus.CREATED).body(visit);
    }

    @PutMapping("/visits/{visitId}")
    public ResponseEntity<Visit> updateVisit(@PathVariable Integer visitId, @Valid @RequestBody VisitDto visitDto) {
        if (!Objects.equals(visitId, visitDto.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Visit ID in path and request body must match.");
        }

        return visits.findById(visitId).map(existingVisit -> {
            Pet pet = pets.findById(visitDto.getPetId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + visitDto.getPetId()));

            existingVisit.setDate(visitDto.getDate());
            existingVisit.setDescription(visitDto.getDescription());
            existingVisit.setPet(pet); // Pet can theoretically be changed

            visits.save(existingVisit);
            return ResponseEntity.ok(existingVisit);
        }).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found with id: " + visitId));
    }

    @DeleteMapping("/visits/{visitId}")
    public ResponseEntity<Void> deleteVisit(@PathVariable Integer visitId) {
        if (!visits.existsById(visitId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found with id: " + visitId);
        }
        visits.deleteById(visitId);
        return ResponseEntity.noContent().build();
    }
}
