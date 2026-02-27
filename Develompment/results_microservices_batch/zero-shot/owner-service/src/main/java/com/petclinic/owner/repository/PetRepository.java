package com.petclinic.owner.repository;

import com.petclinic.owner.model.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;

@Repository
public interface PetRepository extends JpaRepository<Pet, Integer> {
    Set<Pet> findByOwnerId(Integer ownerId);
    Optional<Pet> findByIdAndOwnerId(Integer petId, Integer ownerId);
}
