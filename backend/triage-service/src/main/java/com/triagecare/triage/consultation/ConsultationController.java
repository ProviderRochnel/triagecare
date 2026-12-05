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

/** Consultations (F-04), évaluation par les règles de danger (F-05) et suggestions de l'IA (F-06). */
@RestController
@RequestMapping("/api/consultations")
class ConsultationController {

    private final ConsultationService service;
    private final ConsultationEvaluationService evaluation;

    ConsultationController(ConsultationService service, ConsultationEvaluationService evaluation) {
        this.service = service;
        this.evaluation = evaluation;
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

    /** Applique les règles de danger, puis demande une suggestion à l'IA. */
    @PostMapping("/{id}/evaluate")
    ConsultationResponse evaluate(@PathVariable UUID id) {
        return evaluation.evaluate(id);
    }

    /** Redemande une suggestion à l'IA (consultation évaluée, pas encore validée). */
    @PostMapping("/{id}/suggestions")
    ConsultationResponse requestNewSuggestion(@PathVariable UUID id) {
        return evaluation.requestNewSuggestion(id);
    }
}
