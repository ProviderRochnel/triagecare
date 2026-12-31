package com.triagecare.triage.audit;

import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    List<AuditEvent> findByConsultationIdOrderByCreatedAtDesc(UUID consultationId);
}
