package com.petclinic.owner.service;

import com.petclinic.owner.dto.VisitRequest;
import com.petclinic.owner.dto.VisitResponse;
import com.petclinic.owner.exception.ResourceNotFoundException;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.Visit;
import com.petclinic.owner.repository.OwnerRepository;
import com.petclinic.owner.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class VisitService {

    private final VisitRepository visitRepository;
    private final OwnerRepository ownerRepository; // Used to fetch Owner and Pet
    private final OwnerService ownerService; // Reusing mapping logic

    public VisitService(VisitRepository visitRepository, OwnerRepository ownerRepository, OwnerService ownerService) {
        this.visitRepository = visitRepository;
        this.ownerRepository = ownerRepository;
        this.ownerService = ownerService;
    }

    @Transactional
    public VisitResponse createVisit(Integer ownerId, Integer petId, VisitRequest visitRequest) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }

        Visit visit = new Visit();
        mapRequestToVisit(visitRequest, visit, pet);

        pet.addVisit(visit); // Handles bidirectional relationship
        // Saving the pet will cascade save the visit
        ownerRepository.save(owner); // Save owner which cascades to pet and then visit
        return ownerService.mapVisitToResponse(visit);
    }

    @Transactional
    public VisitResponse updateVisit(Integer ownerId, Integer petId, Integer visitId, VisitRequest visitRequest) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }

        Visit existingVisit = pet.getVisits().stream()
                .filter(v -> v.getId().equals(visitId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found with ID: " + visitId + " for pet ID: " + petId));

        mapRequestToVisit(visitRequest, existingVisit, pet);
        visitRepository.save(existingVisit); // Save the visit directly
        return ownerService.mapVisitToResponse(existingVisit);
    }

    @Transactional(readOnly = true)
    public VisitResponse getVisitById(Integer ownerId, Integer petId, Integer visitId) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }

        Visit visit = pet.getVisits().stream()
                .filter(v -> v.getId().equals(visitId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Visit not found with ID: " + visitId + " for pet ID: " + petId));

        return ownerService.mapVisitToResponse(visit);
    }

    @Transactional(readOnly = true)
    public List<VisitResponse> getAllVisitsForPet(Integer ownerId, Integer petId) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }

        return pet.getVisits().stream()
                .map(ownerService::mapVisitToResponse)
                .collect(Collectors.toList());
    }

    private void mapRequestToVisit(VisitRequest request, Visit visit, Pet pet) {
        visit.setDate(request.getDate());
        visit.setDescription(request.getDescription());
        visit.setPet(pet);
    }
}
