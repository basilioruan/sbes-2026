/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.petclinic.vet;

import java.util.List;
import java.util.stream.Collectors;

import com.petclinic.vet.dto.VetDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Juergen Hoeller
 * @author Mark Fisher
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@RestController // Changed from @Controller to @RestController
class VetController {

	private final VetRepository vetRepository;

	public VetController(VetRepository vetRepository) {
		this.vetRepository = vetRepository;
	}

	@GetMapping("/vets") // Consolidated endpoints, returns JSON
	public ResponseEntity<Page<VetDto>> showPaginatedVetList(
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "5") int size) { // Added size parameter for pagination
		
		Page<Vet> paginated = findPaginated(page, size);
		List<VetDto> vetDtos = paginated.getContent().stream()
				.map(VetDto::new)
				.collect(Collectors.toList());
		
		Page<VetDto> vetDtoPage = new PageImpl<>(vetDtos, paginated.getPageable(), paginated.getTotalElements());
		return ResponseEntity.ok(vetDtoPage);
	}

	private Page<Vet> findPaginated(int page, int pageSize) {
		Pageable pageable = PageRequest.of(page - 1, pageSize);
		return vetRepository.findAll(pageable);
	}

	// The original @GetMapping("/vets") returning Vets object is replaced and consolidated
	// into the paginated /vets endpoint. If an unpaginated list is strictly needed,
	// a separate endpoint like /vets/all could be added, or clients could request page=1 and size=MAX_INT.
	// For simplicity, the paginated endpoint serves as the primary way to get vets.

}
