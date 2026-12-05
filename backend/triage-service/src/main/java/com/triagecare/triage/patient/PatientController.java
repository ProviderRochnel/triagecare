package com.triagecare.triage.patient;

import com.triagecare.triage.common.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Fiches patients (F-03). */
@RestController
@RequestMapping("/api/patients")
class PatientController {

    private final PatientService service;

    PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<PatientResponse> create(@Valid @RequestBody CreatePatientRequest request) {
        PatientResponse created = service.create(request);
        // URI relative : reste valide derrière la passerelle.
        return ResponseEntity.created(URI.create("/api/patients/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    PatientResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping
    PageResponse<PatientResponse> search(
            @RequestParam(required = false) String code,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageResponse.DEFAULT_SIZE) int size) {
        return service.search(code, page, size);
    }
}
