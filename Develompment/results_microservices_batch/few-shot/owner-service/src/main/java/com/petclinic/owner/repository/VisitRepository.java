package com.petclinic.owner.repository;

import com.petclinic.owner.model.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VisitRepository extends JpaRepository<Visit, Integer> {
    List<Visit> findByPetId(Integer petId);
}
