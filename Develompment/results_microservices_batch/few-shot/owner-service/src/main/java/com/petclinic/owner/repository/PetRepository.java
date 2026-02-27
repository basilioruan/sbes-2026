package com.petclinic.owner.repository;

import com.petclinic.owner.model.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PetRepository extends JpaRepository<Pet, Integer> {
    List<Pet> findByOwnerId(Integer ownerId);

    @Query("SELECT p FROM Pet p LEFT JOIN FETCH p.visits WHERE p.id = :id")
    Optional<Pet> findByIdWithVisits(@Param("id") Integer id);

    @Query("SELECT p FROM Pet p LEFT JOIN FETCH p.type WHERE p.owner.id = :ownerId AND p.id = :petId")
    Optional<Pet> findByOwnerIdAndIdWithPetType(@Param("ownerId") Integer ownerId, @Param("petId") Integer petId);

    @Query("SELECT p FROM Pet p WHERE p.owner.id = :ownerId AND p.name = :name")
    Optional<Pet> findByOwnerIdAndName(@Param("ownerId") Integer ownerId, @Param("name") String name);
}
