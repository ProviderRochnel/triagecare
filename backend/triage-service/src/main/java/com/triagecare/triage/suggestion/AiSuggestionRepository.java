package com.triagecare.triage.suggestion;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface AiSuggestionRepository extends JpaRepository<AiSuggestion, UUID> {

    Optional<AiSuggestion> findFirstByConsultationIdOrderByCreatedAtDesc(UUID consultationId);
}
