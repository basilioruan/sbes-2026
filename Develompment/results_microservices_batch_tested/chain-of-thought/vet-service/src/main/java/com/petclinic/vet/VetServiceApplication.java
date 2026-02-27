package com.petclinic.vet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/** CHAIN OF THOUGHT ANALYSIS:
 * 1. **Inventory Analysis**:
 *    - `VetController`: Controller. Handles web requests.
 *    - `Vet`: Entity. Represents a veterinarian, extends `Person`.
 *    - `Specialty`: Entity. Represents a vet's specialty, extends `NamedEntity`.
 *    - `Vets`: Other. Helper class for XML/JSON list wrapping, will be replaced by DTOs.
 *    - `VetRepository`: Repository. Data access for `Vet`.
 *    - `CacheConfiguration`: Configuration. System-level cache setup for "vets".
 *    - `BaseEntity`: Other. Base class for entities with an ID.
 *    - `NamedEntity`: Other. Base class for entities with a name, extends `BaseEntity`.
 *    - `Person`: (Inferred) Other. Base class for entities with first/last name, extends `BaseEntity`.
 *
 * 2. **Dependency Mapping**:
 *    - `VetController`: Internal dependencies on `VetRepository`, `Vet`, `Specialty`. Framework dependencies on Spring Data `Page`, `Pageable`.
 *    - `Vet`: Internal dependency on `Specialty`. Base class dependencies on `Person`, `NamedEntity`, `BaseEntity`. Framework dependencies on JPA.
 *    - `Specialty`: Base class dependencies on `NamedEntity`, `BaseEntity`. Framework dependencies on JPA.
 *    - `Vets`: Internal dependency on `Vet`. Will be removed.
 *    - `VetRepository`: Internal dependency on `Vet`. Framework dependencies on Spring Data.
 *    - `CacheConfiguration`: Framework dependencies on Spring Boot Cache, JCache.
 *    - `BaseEntity`, `NamedEntity`, `Person`: Self-contained base classes.
 *    - **External Dependencies**: None. `vet-service` is self-contained regarding its core domain objects.
 *
 * 3. **Data Model Transformation**:
 *    - `Vet`: Keep `@ManyToMany` relationship with `Specialty` as `Specialty` is within the same microservice domain. Will copy `BaseEntity`, `NamedEntity`, and create `Person` within `com.petclinic.vet.model`.
 *    - `Specialty`: Keep as is. Will copy `BaseEntity`, `NamedEntity` within `com.petclinic.vet.model`.
 *    - `BaseEntity`, `NamedEntity`, `Person`: Will be placed in `com.petclinic.vet.model` package.
 *
 * 4. **API Design**:
 *    - Convert `@Controller` to `@RestController` for `VetController`.
 *    - `GET /vets.html` (Thymeleaf) will be replaced by `GET /vets` (REST), returning `Page<VetDto>`.
 *    - `GET /vets` (`@ResponseBody Vets`): This existing REST endpoint will be enhanced to return `Page<VetDto>`, consolidating with the paginated endpoint.
 *    - **DTOs Needed**:
 *      - `SpecialtyDto`: For `Specialty` representation in responses.
 *      - `VetDto`: For `Vet` representation, including `List<SpecialtyDto>`.
 *
 * 5. **Infrastructure Planning**:
 *    - **Database**: Dedicated H2 in-memory.
 *      - `schema.sql`: Will only contain `vets`, `specialties`, `vet_specialties` tables.
 *      - `data.sql`: Will only contain seed data for `vets`, `specialties`, `vet_specialties`.
 *    - **`application.properties`**:
 *      - `server.port=8082`
 *      - `spring.datasource.url=jdbc:h2:mem:vetdb;DB_CLOSE_DELAY=-1`
 *      - `spring.datasource.*` for H2.
 *      - `spring.jpa.hibernate.ddl-auto=none` (schema.sql handles DDL).
 *      - `spring.sql.init.mode=always` (to run schema.sql/data.sql).
 *    - **`pom.xml`**:
 *      - `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `h2`, `spring-boot-starter-validation`, `spring-boot-starter-cache`, `ehcache`.
 *      - Remove Thymeleaf dependencies.
 *
 * 6. **Inter-Service Communication**:
 *    - No direct inter-service communication (e.g., `RestTemplate`/`WebClient` calls) is required for `vet-service` based on the provided classes. This service is fully self-contained.
 */
@SpringBootApplication
@EnableCaching
public class VetServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(VetServiceApplication.class, args);
	}

}
