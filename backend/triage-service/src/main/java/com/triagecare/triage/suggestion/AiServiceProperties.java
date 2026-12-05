package com.triagecare.triage.suggestion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Accès à l'ai-service. Le délai de lecture couvre la recherche et la génération : le cahier des
 * charges vise une suggestion en moins de 20 s, au-delà l'IA est considérée indisponible.
 */
@Validated
@ConfigurationProperties("triagecare.ai-service")
public record AiServiceProperties(
        @NotBlank String baseUrl,
        @NotNull @DefaultValue("2s") Duration connectTimeout,
        @NotNull @DefaultValue("25s") Duration readTimeout) {}
