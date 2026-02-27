package com.petclinic.owner.util;

import com.petclinic.owner.model.PetType;
import com.petclinic.owner.repository.PetTypeRepository;
import org.springframework.format.Formatter;
import org.springframework.stereotype.Component;

import java.text.ParseException;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;

// This formatter is primarily for web forms (Thymeleaf, etc.)
// For REST APIs, we typically handle PetType by ID or a nested DTO,
// so this formatter is not directly used by the REST controller.
// Keeping it for completeness as part of the domain, but it won't be wired into WebDataBinder.
@Component
public class PetTypeFormatter implements Formatter<PetType> {

	private final PetTypeRepository types;

	public PetTypeFormatter(PetTypeRepository types) {
		this.types = types;
	}

	@Override
	public String print(PetType petType, Locale locale) {
		String name = petType.getName();
		return (name != null) ? name : "<null>";
	}

	@Override
	public PetType parse(String text, Locale locale) throws ParseException {
		Collection<PetType> findPetTypes = this.types.findPetTypes();
		for (PetType type : findPetTypes) {
			if (Objects.equals(type.getName(), text)) {
				return type;
			}
		}
		throw new ParseException("type not found: " + text, 0);
	}

}
