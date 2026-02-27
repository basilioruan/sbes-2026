package com.petclinic.vet.repository;

import com.petclinic.vet.model.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for <code>Specialty</code> domain objects.
 */
@Repository
public interface SpecialtyRepository extends JpaRepository<Specialty, Integer> {
}
