package com.triagecare.triage.rules;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble le moteur : signes généraux de danger PCIME, puis seuils de constantes configurés. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DangerRulesProperties.class)
class DangerRulesConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(DangerRulesConfiguration.class);

    @Bean
    DangerRulesEngine dangerRulesEngine(DangerRulesProperties properties) {
        List<DangerRule> rules = new ArrayList<>(PcimeGeneralDangerSignRule.all());
        rules.addAll(properties.vitalThresholds());
        DangerRulesEngine engine = new DangerRulesEngine(rules);
        LOG.info("Moteur de règles de danger : {} règles actives {}", rules.size(),
                rules.stream().map(rule -> rule.id() + "@v" + rule.version()).toList());
        return engine;
    }
}
