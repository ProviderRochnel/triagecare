package com.triagecare.triage.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Page de résultats au format stable de l'API (indépendant de la sérialisation de Spring Data). */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    /** Numéro de page ramené à zéro s'il est négatif. */
    public static int boundedPage(int page) {
        return Math.max(0, page);
    }

    /** Taille de page bornée entre 1 et {@link #MAX_SIZE}. */
    public static int boundedSize(int size) {
        return Math.clamp(size, 1, MAX_SIZE);
    }
}
