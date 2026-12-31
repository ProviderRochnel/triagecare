package com.triagecare.ai.protocol;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Import et liste des protocoles indexés (F-12). Réservé à l'administrateur à partir du J5. */
@RestController
@RequestMapping("/api/protocols")
class ProtocolController {

    private final ProtocolService service;

    ProtocolController(ProtocolService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<ProtocolSummary> importProtocol(@Valid @RequestBody ImportProtocolRequest request) {
        ProtocolSummary imported = service.importProtocol(request.toDocument());
        return ResponseEntity.created(URI.create("/api/protocols/" + imported.id())).body(imported);
    }

    @GetMapping
    List<ProtocolSummary> list() {
        return service.list();
    }
}
