package com.triagecare.ai.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.triagecare.ai.embedding.RagProperties;
import com.triagecare.ai.embedding.TextEmbedder;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

/** Sélection des passages quand plusieurs requêtes sont posées (résumé, puis un symptôme par requête). */
class ProtocolSearchTest {

    private static final float[] COUGH = {1f};
    private static final float[] FEVER = {2f};

    private final ProtocolRepository repository = mock(ProtocolRepository.class);
    private final TextEmbedder embedder = mock(TextEmbedder.class);
    private final ProtocolService service = new ProtocolService(repository, embedder, mock(TransactionTemplate.class),
            new RagProperties("modele-test", 768, 3, 0.5, 1200), Clock.systemUTC());

    @Test
    void eachQueryBringsItsBestPassageBeforeAnyQueryBringsASecondOne() {
        when(embedder.embedQueries(List.of("toux", "fièvre"))).thenReturn(List.of(COUGH, FEVER));
        when(repository.findNearest(same(COUGH), eq(3))).thenReturn(List.of(
                passage("Toux", "Évaluer", 0.90), passage("Toux", "Pneumonie", 0.85), passage("Toux", "Orientation", 0.80)));
        when(repository.findNearest(same(FEVER), eq(3))).thenReturn(List.of(
                passage("Fièvre", "Paludisme", 0.62), passage("Fièvre", "Évaluer", 0.58)));

        List<RetrievedPassage> passages = service.search(List.of("toux", "fièvre"));

        // Sans alternance, les trois passages « Toux » l'emporteraient et la fièvre serait ignorée.
        assertThat(passages).extracting(RetrievedPassage::section).containsExactly("Évaluer", "Pneumonie", "Paludisme");
        assertThat(passages).extracting(RetrievedPassage::document).containsExactly("Toux", "Toux", "Fièvre");
    }

    @Test
    void aPassageFoundByTwoQueriesIsKeptOnceWithItsBestSimilarity() {
        when(embedder.embedQueries(List.of("toux", "fièvre"))).thenReturn(List.of(COUGH, FEVER));
        when(repository.findNearest(same(COUGH), eq(3))).thenReturn(List.of(passage("Commun", "Orientation", 0.70)));
        when(repository.findNearest(same(FEVER), eq(3))).thenReturn(List.of(
                passage("Commun", "Orientation", 0.75), passage("Fièvre", "Paludisme", 0.40)));

        List<RetrievedPassage> passages = service.search(List.of("toux", "fièvre"));

        assertThat(passages).singleElement().satisfies(passage -> {
            assertThat(passage.section()).isEqualTo("Orientation");
            assertThat(passage.similarity()).isEqualTo(0.75);
        });
    }

    @Test
    void noQueryMeansNoPassage() {
        assertThat(service.search(List.of())).isEmpty();
        verifyNoInteractions(embedder, repository);
    }

    private static RetrievedPassage passage(String document, String section, double similarity) {
        return new RetrievedPassage(document, "1", section, "Contenu " + document + " " + section, similarity);
    }
}
