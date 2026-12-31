package com.triagecare.ai.suggestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.triagecare.ai.common.DomainException;
import com.triagecare.ai.common.ErrorCode;
import com.triagecare.ai.protocol.ProtocolService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

class SuggestionServiceTest {

    private static final SuggestionRequest REQUEST = new SuggestionRequest(30, SuggestionRequest.Sex.FEMALE, null,
            1, null, List.of(new SuggestionRequest.Symptom("RASH", "Éruption cutanée", null)), List.of());

    private final ProtocolService protocols = mock(ProtocolService.class);
    private final ChatModel chatModel = mock(ChatModel.class);
    private final SuggestionService service = new SuggestionService(protocols, Optional.of(chatModel),
            new SuggestionPrompts(), Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC), "gemini-test");

    @Test
    void withoutRelevantPassageAnswersInsufficientInformationWithoutCallingTheLlm() {
        when(protocols.search(anyList())).thenReturn(List.of());

        SuggestionResponse response = service.suggest(REQUEST);

        assertThat(response.status()).isEqualTo(SuggestionStatus.INSUFFICIENT_INFORMATION);
        assertThat(response.message()).startsWith("Information insuffisante");
        assertThat(response.suggestion()).isNull();
        assertThat(response.model()).isNull();
        assertThat(response.promptVersion()).isEqualTo(SuggestionPrompts.VERSION);
        assertThat(response.generatedAt()).isEqualTo(Instant.parse("2026-12-05T10:00:00Z"));
        verifyNoInteractions(chatModel);
    }

    @Test
    void aSearchFailureMeansTheAiIsUnavailable() {
        when(protocols.search(anyList())).thenThrow(new IllegalStateException("quota dépassé"));

        assertThatThrownBy(() -> service.suggest(REQUEST))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_UNAVAILABLE));
        verifyNoInteractions(chatModel);
    }
}
