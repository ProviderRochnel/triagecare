package com.triagecare.triage.audit;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit-events")
public class AuditController {

    public record AuditEventResponse(
            UUID id,
            UUID consultationId,
            UUID patientId,
            String action,
            String actor,
            java.util.Map<String, Object> details,
            java.time.Instant createdAt) {}

    private final AuditEventRepository events;

    AuditController(AuditEventRepository events) {
        this.events = events;
    }

    @GetMapping("/consultation/{consultationId}")
    List<AuditEventResponse> forConsultation(@PathVariable UUID consultationId) {
        return events.findByConsultationIdOrderByCreatedAtDesc(consultationId).stream()
                .map(event -> new AuditEventResponse(
                        event.getId(),
                        event.getConsultationId(),
                        event.getPatientId(),
                        event.getAction(),
                        event.getActor(),
                        event.getDetails(),
                        event.getCreatedAt()))
                .toList();
    }
}
