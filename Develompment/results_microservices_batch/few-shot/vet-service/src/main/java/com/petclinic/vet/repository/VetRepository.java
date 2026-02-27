package com.petclinic.vet.repository;

import com.petclinic.vet.model.Vet;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface VetRepository extends JpaRepository<Vet, Integer> {

	@Transactional(readOnly = true)
	@Cacheable("vets")
	List<Vet> findAll() throws DataAccessException;

	@Transactional(readOnly = true)
	@Cacheable("vets")
	Page<Vet> findAll(Pageable pageable) throws DataAccessException;
}
