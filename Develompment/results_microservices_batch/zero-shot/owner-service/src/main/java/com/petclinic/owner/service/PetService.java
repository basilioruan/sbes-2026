package com.petclinic.owner.service;

import com.petclinic.owner.dto.PetRequest;
import com.petclinic.owner.dto.PetResponse;
import com.petclinic.owner.exception.ResourceNotFoundException;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.PetType;
import com.petclinic.owner.repository.OwnerRepository;
import com.petclinic.owner.repository.PetRepository;
import com.petclinic.owner.repository.PetTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PetService {

    private final PetRepository petRepository;
    private final OwnerRepository ownerRepository;
    private final PetTypeRepository petTypeRepository;
    private final OwnerService ownerService; // Reusing mapping logic

    public PetService(PetRepository petRepository, OwnerRepository ownerRepository, PetTypeRepository petTypeRepository, OwnerService ownerService) {
        this.petRepository = petRepository;
        this.ownerRepository = ownerRepository;
        this.petTypeRepository = petTypeRepository;
        this.ownerService = ownerService;
    }

    @Transactional
    public PetResponse createPet(Integer ownerId, PetRequest petRequest) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        PetType petType = petTypeRepository.findById(petRequest.getTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("PetType not found with ID: " + petRequest.getTypeId()));

        if (petRequest.getBirthDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }

        // Check for duplicate pet name for the owner
        if (owner.getPet(petRequest.getName(), true) != null) {
            throw new IllegalArgumentException("Pet with name '" + petRequest.getName() + "' already exists for owner " + ownerId);
        }

        Pet pet = new Pet();
        mapRequestToPet(petRequest, pet, petType, owner);

        owner.addPet(pet); // Link pet to owner, handles bidirectionality
        ownerRepository.save(owner); // Save owner which cascades to pet
        return ownerService.mapPetToResponse(pet);
    }

    @Transactional
    public PetResponse updatePet(Integer ownerId, Integer petId, PetRequest petRequest) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet existingPet = owner.getPet(petId);
        if (existingPet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }

        PetType petType = petTypeRepository.findById(petRequest.getTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("PetType not found with ID: " + petRequest.getTypeId()));

        if (petRequest.getBirthDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }

        // Check for duplicate pet name, excluding the current pet being updated
        if (owner.getPet(petRequest.getName(), false) != null && !Objects.equals(owner.getPet(petRequest.getName(), false).getId(), petId)) {
            throw new IllegalArgumentException("Pet with name '" + petRequest.getName() + "' already exists for owner " + ownerId);
        }

        mapRequestToPet(petRequest, existingPet, petType, owner);
        petRepository.save(existingPet); // Save the pet directly
        return ownerService.mapPetToResponse(existingPet);
    }

    @Transactional(readOnly = true)
    public PetResponse getPetById(Integer ownerId, Integer petId) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        Pet pet = owner.getPet(petId);
        if (pet == null) {
            throw new ResourceNotFoundException("Pet not found with ID: " + petId + " for owner ID: " + ownerId);
        }
        return ownerService.mapPetToResponse(pet);
    }

    @Transactional(readOnly = true)
    public List<PetResponse> getAllPetsForOwner(Integer ownerId) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        return owner.getPets().stream()
                .map(ownerService::mapPetToResponse)
                .collect(Collectors.toList());
    }

    private void mapRequestToPet(PetRequest request, Pet pet, PetType petType, Owner owner) {
        pet.setName(request.getName());
        pet.setBirthDate(request.getBirthDate());
        pet.setType(petType);
        pet.setOwner(owner);
    }
}
