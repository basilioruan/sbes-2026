package com.petclinic.owner.controller;

import com.petclinic.owner.dto.*;
import com.petclinic.owner.model.Owner;
import com.petclinic.owner.model.Pet;
import com.petclinic.owner.model.PetType;
import com.petclinic.owner.model.Visit;
import com.petclinic.owner.repository.OwnerRepository;
import com.petclinic.owner.repository.PetTypeRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/owners")
public class OwnerController {

	private final OwnerRepository owners;
	private final PetTypeRepository types;

	public OwnerController(OwnerRepository owners, PetTypeRepository types) {
		this.owners = owners;
		this.types = types;
	}

	// --- Helper methods for conversion (simplified, can use MapStruct) ---
	private OwnerDto toOwnerDto(Owner owner) {
		OwnerDto dto = new OwnerDto();
		dto.setId(owner.getId());
		dto.setFirstName(owner.getFirstName());
		dto.setLastName(owner.getLastName());
		dto.setAddress(owner.getAddress());
		dto.setCity(owner.getCity());
		dto.setTelephone(owner.getTelephone());
		if (owner.getPets() != null) {
			dto.setPets(owner.getPets().stream().map(this::toPetDto).collect(Collectors.toSet()));
		}
		return dto;
	}

	private PetDto toPetDto(Pet pet) {
		PetDto dto = new PetDto();
		dto.setId(pet.getId());
		dto.setName(pet.getName());
		dto.setBirthDate(pet.getBirthDate());
		if (pet.getType() != null) {
			dto.setType(toPetTypeDto(pet.getType()));
		}
		if (pet.getVisits() != null) {
			dto.setVisits(pet.getVisits().stream().map(this::toVisitDto).collect(Collectors.toSet()));
		}
		return dto;
	}

	private PetTypeDto toPetTypeDto(PetType petType) {
		PetTypeDto dto = new PetTypeDto();
		dto.setId(petType.getId());
		dto.setName(petType.getName());
		return dto;
	}

	private VisitDto toVisitDto(Visit visit) {
		VisitDto dto = new VisitDto();
		dto.setId(visit.getId());
		dto.setDate(visit.getDate());
		dto.setDescription(visit.getDescription());
		return dto;
	}

	// --- Owner Endpoints ---

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OwnerDto createOwner(@Valid @RequestBody CreateOwnerRequest request) {
		Owner owner = new Owner();
		owner.setFirstName(request.getFirstName());
		owner.setLastName(request.getLastName());
		owner.setAddress(request.getAddress());
		owner.setCity(request.getCity());
		owner.setTelephone(request.getTelephone());
		return toOwnerDto(owners.save(owner));
	}

	@GetMapping("/{ownerId}")
	public OwnerDto findOwner(@PathVariable("ownerId") int ownerId) {
		return owners.findById(ownerId)
				.map(this::toOwnerDto)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));
	}

	@PutMapping("/{ownerId}")
	public OwnerDto updateOwner(@PathVariable("ownerId") int ownerId, @Valid @RequestBody UpdateOwnerRequest request) {
		Owner owner = owners.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));

		owner.setFirstName(request.getFirstName());
		owner.setLastName(request.getLastName());
		owner.setAddress(request.getAddress());
		owner.setCity(request.getCity());
		owner.setTelephone(request.getTelephone());
		return toOwnerDto(owners.save(owner));
	}

	@GetMapping
	public ResponseEntity<PaginatedOwnersResponse> processFindForm(
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(required = false, defaultValue = "") String lastName) {

		int pageSize = 5;
		Pageable pageable = PageRequest.of(page - 1, pageSize);
		Page<Owner> ownersPage = owners.findByLastNameStartingWith(lastName, pageable);

		List<OwnerDto> ownerDtos = ownersPage.getContent().stream()
				.map(this::toOwnerDto)
				.sorted(Comparator.comparing(OwnerDto::getLastName)) // Ensure consistent order
				.collect(Collectors.toList());

		PaginatedOwnersResponse response = new PaginatedOwnersResponse();
		response.setOwners(ownerDtos);
		response.setCurrentPage(page);
		response.setTotalPages(ownersPage.getTotalPages());
		response.setTotalItems(ownersPage.getTotalElements());

		return ResponseEntity.ok(response);
	}

	// --- Pet Endpoints ---

	@GetMapping("/petTypes")
	public List<PetTypeDto> getPetTypes() {
		return types.findPetTypes().stream()
				.map(this::toPetTypeDto)
				.collect(Collectors.toList());
	}


	@PostMapping("/{ownerId}/pets")
	@ResponseStatus(HttpStatus.CREATED)
	public PetDto createPet(@PathVariable("ownerId") int ownerId, @Valid @RequestBody CreatePetRequest request) {
		Owner owner = owners.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));

		if (owner.getPet(request.getName(), true) != null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet with name '" + request.getName() + "' already exists for this owner.");
		}

		if (request.getBirthDate().isAfter(LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birth date cannot be in the future.");
		}

		PetType petType = types.findById(request.getType().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "PetType not found with id: " + request.getType().getId()));

		Pet pet = new Pet();
		pet.setName(request.getName());
		pet.setBirthDate(request.getBirthDate());
		pet.setType(petType);

		owner.addPet(pet); // This sets the pet as not new within the owner's collection
		owners.save(owner); // Persist the owner and the new pet

		return toPetDto(owner.getPet(pet.getName(), false)); // Retrieve the managed pet with ID
	}

	@PutMapping("/{ownerId}/pets/{petId}")
	public PetDto updatePet(@PathVariable("ownerId") int ownerId, @PathVariable("petId") int petId, @Valid @RequestBody UpdatePetRequest request) {
		Owner owner = owners.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));

		Pet existingPet = owner.getPet(petId);
		if (existingPet == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId + " for owner: " + ownerId);
		}

		// Check for duplicate name if name changed
		if (!existingPet.getName().equalsIgnoreCase(request.getName())) {
			Pet petWithSameName = owner.getPet(request.getName(), false);
			if (petWithSameName != null && !petWithSameName.getId().equals(petId)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Another pet with name '" + request.getName() + "' already exists for this owner.");
			}
		}

		if (request.getBirthDate().isAfter(LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birth date cannot be in the future.");
		}

		PetType petType = types.findById(request.getType().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "PetType not found with id: " + request.getType().getId()));

		existingPet.setName(request.getName());
		existingPet.setBirthDate(request.getBirthDate());
		existingPet.setType(petType);

		owners.save(owner); // Save owner, which cascades to pet
		return toPetDto(existingPet);
	}


	// --- Visit Endpoints ---

	@PostMapping("/{ownerId}/pets/{petId}/visits")
	@ResponseStatus(HttpStatus.CREATED)
	public VisitDto createVisit(@PathVariable("ownerId") int ownerId, @PathVariable("petId") int petId, @Valid @RequestBody CreateVisitRequest request) {
		Owner owner = owners.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found with id: " + ownerId));

		Pet pet = owner.getPets().stream()
				.filter(p -> p.getId().equals(petId))
				.findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found with id: " + petId + " for owner: " + ownerId));

		if (request.getDate().isAfter(LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Visit date cannot be in the future.");
		}

		Visit visit = new Visit();
		visit.setDate(request.getDate());
		visit.setDescription(request.getDescription());

		pet.addVisit(visit);
		owners.save(owner); // Save owner, which cascades to pet and visit

		return toVisitDto(visit); // The visit will have an ID after save
	}
}
