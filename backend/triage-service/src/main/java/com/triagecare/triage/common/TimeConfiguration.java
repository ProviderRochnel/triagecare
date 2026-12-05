package com.triagecare.triage.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Horloge unique du service. Son fuseau ({@code triagecare.time-zone}) fixe la date du jour
 * servant au calcul de l'âge des patients.
 */
@Configuration(proxyBeanMethods = false)
class TimeConfiguration {

    @Bean
    Clock clock(@Value("${triagecare.time-zone:UTC}") ZoneId zone) {
        return Clock.system(zone);
    }
}
