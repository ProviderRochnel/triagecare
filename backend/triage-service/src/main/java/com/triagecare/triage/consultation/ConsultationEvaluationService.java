package com.triagecare.triage.consultation;

import com.triagecare.triage.suggestion.AiSuggestionService;
import com.triagecare.triage.suggestion.ClinicalSummary;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Évaluation d'une consultation (F-05 puis F-06), en trois temps volontairement séparés :
 * <ol>
 *   <li>les règles de danger sont appliquées et enregistrées dans leur propre transaction ;</li>
 *   <li>l'IA est interrogée hors transaction, sans retenir de connexion à la base ;</li>
 *   <li>la suggestion est enregistrée, puis la consultation relue.</li>
 * </ol>
 * Les alertes sont donc acquises avant tout appel à l'IA : une IA lente ou en panne ne peut ni les
 * retarder ni les perdre (RG-01). Pas de {@code @Transactional} ici, à dessein.
 */
@Service
public class ConsultationEvaluationService {

    private static final Logger LOG = LoggerFactory.getLogger(ConsultationEvaluationService.class);

    private final ConsultationService consultations;
    private final AiSuggestionService suggestions;

    ConsultationEvaluationService(ConsultationService consultations, AiSuggestionService suggestions) {
        this.consultations = consultations;
        this.suggestions = suggestions;
    }

    public ConsultationResponse evaluate(UUID id) {
        ClinicalSummary summary = consultations.applyDangerRules(id);
        try {
            suggestions.request(id, summary);
        } catch (RuntimeException e) {
            // Les alertes sont déjà enregistrées : on les renvoie même si la suggestion n'a pas pu l'être.
            LOG.error("Suggestion non enregistrée pour la consultation {}", id, e);
        }
        return consultations.get(id);
    }

    /** Nouvelle demande de suggestion, par exemple après une indisponibilité de l'IA. */
    public ConsultationResponse requestNewSuggestion(UUID id) {
        ClinicalSummary summary = consultations.summaryForNewSuggestion(id);
        suggestions.request(id, summary);
        return consultations.get(id);
    }
}
