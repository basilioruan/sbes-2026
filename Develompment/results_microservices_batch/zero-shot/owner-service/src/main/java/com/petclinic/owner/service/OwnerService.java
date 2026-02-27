package com.petclinic.owner.service;

import com.petclinic.owner.dto.OwnerRequest;
import com.petclinic.owner.dto.OwnerResponse;
import com.petclinic.owner.exception.ResourceNotFoundException;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.PetType;
import com.petclinic.owner.model.Visit;
import com.petclinic.owner.repository.OwnerRepository;
import com.petclinic.owner.repository.PetTypeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OwnerService {

    private final OwnerRepository ownerRepository;
    private final PetTypeRepository petTypeRepository;

    public OwnerService(OwnerRepository ownerRepository, PetTypeRepository petTypeRepository) {
        this.ownerRepository = ownerRepository;
        this.petTypeRepository = petTypeRepository;
    }

    @Transactional
    public OwnerResponse createOwner(OwnerRequest ownerRequest) {
        Owner owner = new Owner();
        mapRequestToOwner(ownerRequest, owner);
        Owner savedOwner = ownerRepository.save(owner);
        return mapOwnerToResponse(savedOwner);
    }

    @Transactional
    public OwnerResponse updateOwner(Integer ownerId, OwnerRequest ownerRequest) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));

        mapRequestToOwner(ownerRequest, owner);
        owner.setId(ownerId); // Ensure ID is set for update
        Owner updatedOwner = ownerRepository.save(owner);
        return mapOwnerToResponse(updatedOwner);
    }

    @Transactional(readOnly = true)
    public OwnerResponse getOwnerById(Integer ownerId) {
        Owner owner = ownerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found with ID: " + ownerId));
        return mapOwnerToResponse(owner);
    }

    @Transactional(readOnly = true)
    public Page<OwnerResponse> findOwnersByLastName(String lastName, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Owner> ownersPage;
        if (StringUtils.hasText(lastName)) {
            ownersPage = ownerRepository.findByLastNameStartingWith(lastName, pageable);
        } else {
            // If lastName is empty, return all owners with pagination
            ownersPage = ownerRepository.findAll(pageable);
        }
        List<OwnerResponse> ownerResponses = ownersPage.getContent().stream()
                .map(this::mapOwnerToResponse)
                .collect(Collectors.toList());
        return new PageImpl<>(ownerResponses, pageable, ownersPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<PetType> findAllPetTypes() {
        return petTypeRepository.findPetTypes();
    }

    // Helper methods for mapping
    private void mapRequestToOwner(OwnerRequest request, Owner owner) {
        owner.setFirstName(request.getFirstName());
        owner.setLastName(request.getLastName());
        owner.setAddress(request.getAddress());
        owner.setCity(request.getCity());
        owner.setTelephone(request.getTelephone());
    }

    public OwnerResponse mapOwnerToResponse(Owner owner) {
        OwnerResponse response = new OwnerResponse();
        response.setId(owner.getId());
        response.setFirstName(owner.getFirstName());
        response.setLastName(owner.getLastName());
        response.setAddress(owner.getAddress());
        response.setCity(owner.getCity());
        response.setTelephone(owner.getTelephone());

        if (owner.getPets() != null && !owner.getPets().isEmpty()) {
            List<PetResponse> petResponses = owner.getPets().stream()
                    .map(this::mapPetToResponse)
                    .collect(Collectors.toList());
            response.setPets(petResponses);

            // Aggregate all visits from all pets for the owner response
            List<VisitResponse> aggregatedVisits = owner.getPets().stream()
                    .flatMap(pet -> pet.getVisits().stream())
                    .map(this::mapVisitToResponse)
                    .sorted(Comparator.comparing(VisitResponse::getDate))
                    .collect(Collectors.toList());
            response.setVisits(aggregatedVisits);
        }
        return response;
    }

    public PetResponse mapPetToResponse(Pet pet) {
        PetResponse response = new PetResponse();
        response.setId(pet.getId());
        response.setName(pet.getName());
        response.setBirthDate(pet.getBirthDate());
        if (pet.getType() != null) {
            PetTypeResponse petTypeResponse = new PetTypeResponse();
            petTypeResponse.setId(pet.getType().getId());
            petTypeResponse.setName(pet.getType().getName());
            response.setType(petTypeResponse);
        }
        if (pet.getVisits() != null && !pet.getVisits().isEmpty()) {
            response.setVisits(pet.getVisits().stream()
                    .map(this::mapVisitToResponse)
                    .sorted(Comparator.comparing(VisitResponse::getDate))
                    .collect(Collectors.toList()));
        }
        return response;
    }

    public VisitResponse mapVisitToResponse(Visit visit) {
        VisitResponse response = new VisitResponse();
        response.setId(visit.getId());
        response.setDate(visit.getDate());
        response.setDescription(visit.getDescription());
        return response;
    }
}
