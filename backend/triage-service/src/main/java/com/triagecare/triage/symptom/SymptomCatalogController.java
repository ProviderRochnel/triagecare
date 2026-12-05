package com.triagecare.triage.symptom;

import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue des symptômes pour la saisie guidée (F-04), signes généraux de danger en premier. */
@RestController
@RequestMapping("/api/symptoms")
class SymptomCatalogController {

    public record SymptomItem(SymptomCode code, String label) {}

    public record CategoryResponse(SymptomCategory category, String label, List<SymptomItem> symptoms) {}

    private static final List<CategoryResponse> CATALOG = Arrays.stream(SymptomCategory.values())
            .map(category -> new CategoryResponse(category, category.label(), Arrays.stream(SymptomCode.values())
                    .filter(code -> code.category() == category)
                    .map(code -> new SymptomItem(code, code.label()))
                    .toList()))
            .filter(category -> !category.symptoms().isEmpty())
            .toList();

    @GetMapping
    List<CategoryResponse> catalog() {
        return CATALOG;
    }
}
