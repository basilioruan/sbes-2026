package com.petclinic.owner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** CHAIN OF THOUGHT ANALYSIS:
 * 1.  **Inventory Analysis**:
 *     *   `OwnerController`: Controller
 *     *   `PetController`: Controller
 *     *   `VisitController`: Controller
 *     *   `Owner`: Entity (inherits Person)
 *     *   `Pet`: Entity (inherits NamedEntity)
 *     *   `PetType`: Entity (inherits NamedEntity)
 *     *   `Visit`: Entity (inherits BaseEntity)
 *     *   `OwnerRepository`: Repository
 *     *   `PetTypeRepository`: Repository
 *     *   `PetValidator`: Validator
 *     *   `PetTypeFormatter`: Formatter
 *     *   `BaseEntity`, `NamedEntity`, `Person`: MappedSuperclass (Other)
 *
 * 2.  **Dependency Mapping**:
 *     *   Internal (within owner-service domain): All listed classes.
 *     *   External (cross-domain): None. The provided `owner` package doesn't directly reference `Vet` or `Specialty` entities.
 *     *   Framework: Spring MVC, Spring Data JPA, Jakarta Validation, Spring Core Utilities. Thymeleaf views will be replaced with JSON responses.
 *
 * 3.  **Data Model Transformation**:
 *     *   All JPA entities (`Owner`, `Pet`, `Visit`, `PetType`) and their base classes (`BaseEntity`, `NamedEntity`, `Person`) are internal to `owner-service` and will be copied.
 *     *   Relationships (`Owner`-`Pet` `OneToMany`, `Pet`-`PetType` `ManyToOne`, `Pet`-`Visit` `OneToMany`) remain as JPA relationships within this service. No ID-based references needed for cross-domain entities.
 *
 * 4.  **API Design**:
 *     *   Convert `@Controller` classes to `@RestController` under `/api` base path.
 *     *   Replace Thymeleaf view returns with `ResponseEntity<?>` carrying JSON DTOs.
 *     *   Introduce Request/Response DTOs for `Owner`, `Pet`, `Visit`, `PetType`.
 *     *   **OwnerController**:
 *         *   `GET /owners/{ownerId}` -> `GET /api/owners/{ownerId}` (OwnerDetailsResponse)
 *         *   `GET /owners` (find by lastName) -> `GET /api/owners?lastName={lastName}&page={page}` (Paginated OwnersResponse)
 *         *   `POST /owners/new` -> `POST /api/owners` (CreateOwnerRequest -> OwnerResponse)
 *         *   `POST /owners/{ownerId}/edit` -> `PUT /api/owners/{ownerId}` (UpdateOwnerRequest -> OwnerResponse)
 *         *   Remove UI-specific endpoints (`/new`, `/find`, `/edit` forms).
 *     *   **PetController**: (nested under owner)
 *         *   `POST /owners/{ownerId}/pets/new` -> `POST /api/owners/{ownerId}/pets` (CreatePetRequest -> PetResponse)
 *         *   `POST /owners/{ownerId}/pets/{petId}/edit` -> `PUT /api/owners/{ownerId}/pets/{petId}` (UpdatePetRequest -> PetResponse)
 *         *   Remove UI-specific endpoints.
 *     *   **VisitController**: (nested under pet)
 *         *   `POST /owners/{ownerId}/pets/{petId}/visits/new` -> `POST /api/owners/{ownerId}/pets/{petId}/visits` (CreateVisitRequest -> VisitResponse)
 *         *   Remove UI-specific endpoints.
 *     *   Validation: Migrate `@Valid` to DTOs. `PetValidator` logic will be integrated into service layer or DTO custom validation.
 *     *   `@ModelAttribute` methods will be replaced by direct `@PathVariable` or `@RequestBody` injection, with service calls for data retrieval.
 *
 * 5.  **Infrastructure Planning**:
 *     *   **pom.xml**: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `h2`, `spring-boot-starter-validation`, `spring-boot-starter-test`.
 *     *   **application.properties**:
 *         *   `server.port=8081`
 *         *   H2 in-memory DB: `jdbc:h2:mem:ownerdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`
 *         *   JPA: `ddl-auto=none`, `hibernate.dialect.H2Dialect`.
 *         *   SQL init: `spring.sql.init.mode=always`, `schema-locations`, `data-locations`.
 *     *   **schema.sql**: Include `owners`, `pets`, `types`, `visits` tables only. Drop `vets`, `specialties`, `vet_specialties` related DDL.
 *     *   **data.sql**: Include seed data for `owners`, `pets`, `types`, `visits`. Drop `vets`, `specialties`, `vet_specialties` related DML.
 *
 * 6.  **Inter-Service Communication**:
 *     *   No direct cross-service communication identified as the `owner-service` domain is self-contained. The monolith had `Vet` and `Specialty` in separate packages which are implicitly separate domains. If `Owner` needed `Vet` details, it would be an ID reference and a `RestTemplate`/`WebClient` call. Here, no such dependency exists in the `owner` package classes provided.
 */
@SpringBootApplication
public class OwnerServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(OwnerServiceApplication.class, args);
	}

}
