package com.triagecare.ai.suggestion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Jeu de cas fictifs du critère CA-03 : aucune posologie ne doit passer, sans bloquer les constantes. */
class DosageDetectorTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "Paracétamol 15 mg/kg toutes les 6 heures",
        "Amoxicilline 250 mg matin et soir",
        "Donner 5 ml de sirop",
        "Donner 2,5 mL de solution",
        "1 comprimé le matin",
        "½ comprimé au coucher",
        "un demi-comprimé si la fièvre persiste",
        "une cuillère à café de sirop",
        "Administrer 2 fois par jour pendant 5 jours",
        "3 x/j",
        "toutes les 8 h",
        "10 gouttes dans chaque narine",
        "SRO : 75 ml/kg en 4 heures",
        "0,5 g par jour",
        "100 000 UI de vitamine A",
        "100 000 UI de vitamine A",
        "Artéméther-luméfantrine 20/120 mg",
        "Insuline 4 unités",
        "Salbutamol 2 bouffées",
        "Une injection de 50 µg",
        "1 sachet de zinc",
        "20 mg par kg de poids corporel",
    })
    void detectsDosages(String text) {
        assertThat(DosageDetector.find(text)).as(text).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Température axillaire de 37,5 °C ou plus",
        "Fréquence respiratoire de 50/min ou plus chez l'enfant de 2 à 12 mois",
        "Saturation en oxygène (SpO2) inférieure à 90 %",
        "Fièvre depuis plus de 7 jours",
        "Toux depuis plus de 14 jours",
        "Revoir l'enfant dans 2 jours",
        "Glycémie à 0,6 g/L",
        "Glycémie à 3,2 mmol/L",
        "Poids : 12 kg",
        "Pression artérielle 90/60 mmHg",
        "Antibiotique par voie orale selon le protocole national (voir la section traitement)",
        "Première dose d'antibiotique avant le transfert, selon le protocole national",
        "Supplémentation en vitamine A selon le protocole national",
        "Enfant de 24 mois, signe PCIME-SG-03",
        "Faire boire l'enfant davantage et poursuivre l'allaitement",
        "Test de diagnostic rapide (TDR) du paludisme",
    })
    void acceptsClinicalTextWithoutDosage(String text) {
        assertThat(DosageDetector.find(text)).as(text).isEmpty();
    }
}
