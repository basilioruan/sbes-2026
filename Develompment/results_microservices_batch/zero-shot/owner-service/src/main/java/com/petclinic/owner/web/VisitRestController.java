package com.petclinic.owner.web;

import com.petclinic.owner.dto.VisitRequest;
import com.petclinic.owner.dto.VisitResponse;
import com.petclinic.owner.service.VisitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/owners/{ownerId}/pets/{petId}/visits")
public class VisitRestController {

    private final VisitService visitService;

    public VisitRestController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping
    public ResponseEntity<VisitResponse> createVisit(@PathVariable("ownerId") Integer ownerId,
                                                     @PathVariable("petId") Integer petId,
                                                     @Valid @RequestBody VisitRequest visitRequest) {
        VisitResponse newVisit = visitService.createVisit(ownerId, petId, visitRequest);
        return new ResponseEntity<>(newVisit, HttpStatus.CREATED);
    }

    @PutMapping("/{visitId}")
    public ResponseEntity<VisitResponse> updateVisit(@PathVariable("ownerId") Integer ownerId,
                                                     @PathVariable("petId") Integer petId,
                                                     @PathVariable("visitId") Integer visitId,
                                                     @Valid @RequestBody VisitRequest visitRequest) {
        visitRequest.setId(visitId); // Ensure ID is set for consistency
        VisitResponse updatedVisit = visitService.updateVisit(ownerId, petId, visitId, visitRequest);
        return new ResponseEntity<>(updatedVisit, HttpStatus.OK);
    }

    @GetMapping("/{visitId}")
    public ResponseEntity<VisitResponse> getVisitById(@PathVariable("ownerId") Integer ownerId,
                                                      @PathVariable("petId") Integer petId,
                                                      @PathVariable("visitId") Integer visitId) {
        VisitResponse visit = visitService.getVisitById(ownerId, petId, visitId);
        return new ResponseEntity<>(visit, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<List<VisitResponse>> getAllVisitsForPet(@PathVariable("ownerId") Integer ownerId,
                                                                  @PathVariable("petId") Integer petId) {
        List<VisitResponse> visits = visitService.getAllVisitsForPet(ownerId, petId);
        return new ResponseEntity<>(visits, HttpStatus.OK);
    }
}
