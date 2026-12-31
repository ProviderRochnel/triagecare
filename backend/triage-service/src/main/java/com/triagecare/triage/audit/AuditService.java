package com.triagecare.triage.audit;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuditService {

    private final AuditEventRepository events;
    private final Clock clock;

    AuditService(AuditEventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    public void record(UUID consultationId, UUID patientId, String action, String actor,
            Map<String, Object> details) {
        events.save(new AuditEvent(
                consultationId,
                patientId,
                action,
                actor == null || actor.isBlank() ? "SYSTEM" : actor.strip(),
                details == null ? Map.of() : details,
                clock.instant()));
    }
}
