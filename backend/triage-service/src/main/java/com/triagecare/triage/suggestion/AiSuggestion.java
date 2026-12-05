package com.triagecare.triage.suggestion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

/**
 * Demande de suggestion enregistrée (RG-06) : résultat, modèle, version du prompt, sources et
 * passages consultés. Immuable : une nouvelle demande crée une nouvelle ligne. Les colonnes JSON
 * contiennent le texte JSON produit par {@link AiSuggestionService}.
 */
@Entity
@Table(name = "ai_suggestion")
public class AiSuggestion {

    private static final String JSONB = "?::jsonb";

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false, updatable = false)
    private UUID consultationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private AiSuggestionStatus status;

    @Column(length = 500, updatable = false)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, updatable = false)
    private Orientation orientation;

    @ColumnTransformer(write = JSONB)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private String hypotheses;

    @ColumnTransformer(write = JSONB)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private String conduct;

    @ColumnTransformer(write = JSONB)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private String sources;

    @ColumnTransformer(write = JSONB)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private String passages;

    @Column(length = 100, updatable = false)
    private String model;

    @Column(name = "prompt_version", length = 50, updatable = false)
    private String promptVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AiSuggestion() {
        // JPA
    }

    AiSuggestion(UUID consultationId, AiSuggestionStatus status, String message, Orientation orientation,
            String hypotheses, String conduct, String sources, String passages, String model, String promptVersion,
            Instant createdAt) {
        this.id = UUID.randomUUID();
        this.consultationId = consultationId;
        this.status = status;
        this.message = truncate(message, 500);
        this.orientation = orientation;
        this.hypotheses = hypotheses;
        this.conduct = conduct;
        this.sources = sources;
        this.passages = passages;
        this.model = truncate(model, 100);
        this.promptVersion = truncate(promptVersion, 50);
        this.createdAt = createdAt;
    }

    private static String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public UUID getId() {
        return id;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public AiSuggestionStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Orientation getOrientation() {
        return orientation;
    }

    String getHypotheses() {
        return hypotheses;
    }

    String getConduct() {
        return conduct;
    }

    String getSources() {
        return sources;
    }

    String getPassages() {
        return passages;
    }

    public String getModel() {
        return model;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
