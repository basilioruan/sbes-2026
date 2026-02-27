package com.petclinic.system.web;

import com.petclinic.system.dto.WelcomeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WelcomeController {

	@GetMapping("/")
	public WelcomeResponse welcome() {
		return new WelcomeResponse("Welcome to the PetClinic System Service!");
	}

}
