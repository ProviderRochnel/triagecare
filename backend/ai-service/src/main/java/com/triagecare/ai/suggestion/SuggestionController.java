package com.triagecare.ai.suggestion;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Appel interne du triage-service (cahier des charges, § 8). Non exposé par la gateway,
 * qui ne route que {@code /api/**}.
 */
@RestController
@RequestMapping("/internal/suggestions")
class SuggestionController {

    private final SuggestionService service;

    SuggestionController(SuggestionService service) {
        this.service = service;
    }

    @PostMapping
    SuggestionResponse suggest(@Valid @RequestBody SuggestionRequest request) {
        return service.suggest(request);
    }
}
