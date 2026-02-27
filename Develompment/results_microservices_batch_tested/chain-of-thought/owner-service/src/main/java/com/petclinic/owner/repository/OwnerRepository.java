package com.petclinic.owner.repository;

import java.util.Optional;

import com.petclinic.owner.model.Owner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OwnerRepository extends JpaRepository<Owner, Integer> {

	Page<Owner> findByLastNameStartingWith(String lastName, Pageable pageable);

	@Override
	@Query("SELECT owner FROM Owner owner LEFT JOIN FETCH owner.pets WHERE owner.id = :id")
	Optional<Owner> findById(@Param("id") Integer id);

	List<Owner> findByLastNameContainingIgnoreCase(String lastName);
}
