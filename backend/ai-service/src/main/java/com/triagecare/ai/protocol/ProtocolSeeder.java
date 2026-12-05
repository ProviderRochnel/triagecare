package com.triagecare.ai.protocol;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Indexe au démarrage les protocoles de démonstration fournis avec l'application
 * ({@code classpath:protocols/*.md}) s'ils ne le sont pas déjà. Un échec (clé d'API absente,
 * quota atteint) est journalisé sans empêcher le service de démarrer.
 */
@Component
@ConditionalOnBooleanProperty(name = "triagecare.protocols.seed", matchIfMissing = true)
class ProtocolSeeder implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ProtocolSeeder.class);
    private static final String LOCATION = "classpath*:protocols/*.md";

    private final ProtocolService service;

    ProtocolSeeder(ProtocolService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        for (Resource resource : new PathMatchingResourcePatternResolver().getResources(LOCATION)) {
            try {
                ProtocolDocument document = ProtocolFileParser.parse(resource.getContentAsString(StandardCharsets.UTF_8));
                if (!service.isImported(document.title(), document.version())) {
                    service.importProtocol(document);
                }
            } catch (RuntimeException e) {
                LOG.warn("Protocole {} non indexé : {}", resource.getFilename(), e.getMessage());
            }
        }
    }
}
