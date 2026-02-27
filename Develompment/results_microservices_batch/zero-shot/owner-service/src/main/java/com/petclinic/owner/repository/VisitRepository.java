package com.petclinic.owner.repository;

import com.petclinic.owner.model.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Set;

@Repository
public interface VisitRepository extends JpaRepository<Visit, Integer> {
    Set<Visit> findByPetId(Integer petId);
}
