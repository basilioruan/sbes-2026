package com.petclinic.vet.controller;

import com.petclinic.vet.dto.VetDto;
import com.petclinic.vet.model.Vet;
import com.petclinic.vet.repository.VetRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/vets")
public class VetRestController {

    private final VetRepository vetRepository;

    public VetRestController(VetRepository vetRepository) {
        this.vetRepository = vetRepository;
    }

    /**
     * Retrieve all <code>Vet</code>s from the data store.
     * Original endpoint: /vets
     *
     * @return A list of {@link VetDto}
     */
    @GetMapping
    public ResponseEntity<List<VetDto>> getAllVets() {
        List<VetDto> vets = this.vetRepository.findAll()
                .stream()
                .map(VetDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(vets);
    }

    /**
     * Retrieve a paginated list of <code>Vet</code>s from the data store.
     * Original endpoint: /vets.html (Thymeleaf view, converted to REST)
     *
     * @param page The page number (1-based, default 1)
     * @param size The number of items per page (default 5)
     * @return A page of {@link VetDto}
     */
    @GetMapping("/paginated")
    public ResponseEntity<Page<VetDto>> getPaginatedVets(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "5") int size) { // Original page size was 5

        Pageable pageable = PageRequest.of(page - 1, size); // page-1 for 0-based indexing
        Page<Vet> paginatedVets = vetRepository.findAll(pageable);

        Page<VetDto> vetDtoPage = paginatedVets.map(VetDto::new);
        return ResponseEntity.ok(vetDtoPage);
    }
}
