package com.triagecare.ai.suggestion;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Repère toute posologie dans un texte produit par l'IA (RG-05, CA-03) : quantité avec unité
 * (« 250 mg », « 5 ml », « 1 comprimé »), dose rapportée au poids, fréquence ou intervalle de prise.
 * Les mesures cliniques (37,5 °C, 50/min, 90 %, 0,6 g/L, 12 kg) ne sont pas visées.
 * Le contrôle est volontairement strict : en cas de doute, la suggestion est écartée.
 */
public final class DosageDetector {

    private static final int FLAGS =
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;

    private static final String NUMBER = "(?:\\d+(?:[\\s.,]\\d+)*|[½¼¾])";
    private static final String DOSE_FORM = "comprim[ée]s?|g[ée]lules?|sachets?|cuill[eè]res?|suppositoires?"
            + "|ampoules?|gouttes?|doses?|bouff[ée]es?|injections?";
    private static final String UNIT = "(?:mg|mcg|µg|μg|ug|g(?!\\s*/\\s*d?l\\b)|ml|cl|l|litres?|ui|iu"
            + "|mmol(?!\\s*/)|meq|cps?|unit[ée]s?|" + DOSE_FORM + ")";

    private static final List<Pattern> PATTERNS = List.of(
            // Quantité chiffrée suivie d'une unité : 250 mg, 5 ml, 100 000 UI, ½ comprimé.
            Pattern.compile("(?<!\\w)" + NUMBER + "\\s*" + UNIT + "\\b", FLAGS),
            // Quantité en toutes lettres : un comprimé, une demi-cuillère.
            Pattern.compile("\\b(?:un|une|deux|trois|quatre|cinq|demi|moitié)[\\s-]+(?:demi[\\s-]+)?(?:"
                    + DOSE_FORM + ")\\b", FLAGS),
            // Dose rapportée au poids : mg/kg, ml/kg, par kg.
            Pattern.compile("(?:mg|ml|µg|μg|mcg|g|ui)\\s*/\\s*kg\\b|\\bpar\\s+kg\\b", FLAGS),
            // Fréquence de prise : 2 fois par jour, 3 x/j.
            Pattern.compile("\\b\\d+\\s*(?:fois|x)\\s*(?:par|/)\\s*(?:jour|j|24\\s*h)\\b", FLAGS),
            // Intervalle de prise : toutes les 6 heures.
            Pattern.compile("\\btoutes\\s+les\\s+\\d+\\s*(?:h|heures?)\\b", FLAGS));

    private DosageDetector() {}

    /** Premier fragment ressemblant à une posologie, s'il y en a un. */
    public static Optional<String> find(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        for (Pattern pattern : PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                return Optional.of(matcher.group());
            }
        }
        return Optional.empty();
    }
}
