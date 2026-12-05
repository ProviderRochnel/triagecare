package com.triagecare.triage.consultation;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consultations (F-04) et évaluation par les règles de danger (F-05). */
@RestController
@RequestMapping("/api/consultations")
class ConsultationController {

    private final ConsultationService service;

    ConsultationController(ConsultationService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<ConsultationResponse> create(@Valid @RequestBody CreateConsultationRequest request) {
        ConsultationResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/consultations/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    ConsultationResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/evaluate")
    ConsultationResponse evaluate(@PathVariable UUID id) {
        return service.evaluate(id);
    }
}
