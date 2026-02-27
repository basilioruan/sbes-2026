package com.petclinic.vet.controller;

import com.petclinic.vet.dto.SpecialtyDto;
import com.petclinic.vet.dto.VetDto;
import com.petclinic.vet.model.Specialty;
import com.petclinic.vet.model.Vet;
import com.petclinic.vet.repository.VetRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class VetRestController {

    private final VetRepository vetRepository;

    public VetRestController(VetRepository vetRepository) {
        this.vetRepository = vetRepository;
    }

    @GetMapping("/vets")
    public ResponseEntity<List<VetDto>> getAllVets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "false") boolean paginate) {

        List<Vet> vets;
        if (paginate) {
            Pageable pageable = PageRequest.of(page, size);
            Page<Vet> paginatedVets = vetRepository.findAll(pageable);
            vets = paginatedVets.getContent();
        } else {
            vets = vetRepository.findAll();
        }

        List<VetDto> vetDtos = vets.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(vetDtos);
    }

    private VetDto convertToDto(Vet vet) {
        VetDto dto = new VetDto();
        dto.setId(vet.getId());
        dto.setFirstName(vet.getFirstName());
        dto.setLastName(vet.getLastName());
        dto.setSpecialties(vet.getSpecialties().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList()));
        return dto;
    }

    private SpecialtyDto convertToDto(Specialty specialty) {
        SpecialtyDto dto = new SpecialtyDto();
        dto.setId(specialty.getId());
        dto.setName(specialty.getName());
        return dto;
    }
}
