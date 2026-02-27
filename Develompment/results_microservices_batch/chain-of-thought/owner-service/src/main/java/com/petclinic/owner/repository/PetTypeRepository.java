package com.petclinic.owner.repository;

import java.util.List;

import com.petclinic.owner.model.PetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PetTypeRepository extends JpaRepository<PetType, Integer> {

	@Query("SELECT ptype FROM PetType ptype ORDER BY ptype.name")
	List<PetType> findPetTypes();

	PetType findByName(String name);

}
