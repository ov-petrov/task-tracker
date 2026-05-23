package com.oleg.demo.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiAssistantServiceTest {

    @Mock
    private AiPromptRepository promptRepository;

    @Mock
    private AiInteractionRepository interactionRepository;

    @Mock
    private AiChatGateway aiChatGateway;

    @Mock
    private AiContextService aiContextService;

    @Test
    void askRejectsBlankMessage() {
        AiAssistantService aiAssistantService = serviceAt("2026-04-21T10:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> aiAssistantService.ask(1L, "   "));
    }

    @Test
    void askCallsModelAndStoresInteraction() {
        AiAssistantService aiAssistantService = serviceAt("2026-04-21T10:00:00Z");
        when(promptRepository.findByCodeAndActiveTrue("TASK_ASSISTANT")).thenReturn(Optional.empty());
        when(aiContextService.buildContext(1L)).thenReturn("context");
        when(aiChatGateway.ask(any(String.class), any(String.class), any(String.class))).thenReturn("answer");

        String answer = aiAssistantService.ask(1L, "plan my day");

        assertEquals("answer", answer);
        verify(interactionRepository).save(any(AiInteraction.class));
        verify(aiChatGateway).ask(any(String.class), any(String.class), any(String.class));
    }

    private AiAssistantService serviceAt(String timestamp) {
        Clock clock = Clock.fixed(Instant.parse(timestamp), ZoneOffset.UTC);
        return new AiAssistantService(promptRepository, interactionRepository, aiChatGateway, aiContextService, clock);
    }
}
