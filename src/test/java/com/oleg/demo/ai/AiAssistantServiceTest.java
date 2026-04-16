package com.oleg.demo.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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

    @InjectMocks
    private AiAssistantService aiAssistantService;

    @Test
    void askRejectsBlankMessage() {
        assertThrows(IllegalArgumentException.class, () -> aiAssistantService.ask(1L, "   "));
    }

    @Test
    void askCallsModelAndStoresInteraction() {
        when(promptRepository.findByCodeAndActiveTrue("TASK_ASSISTANT")).thenReturn(Optional.empty());
        when(aiChatGateway.ask(any(String.class), any(String.class))).thenReturn("answer");

        String answer = aiAssistantService.ask(1L, "plan my day");

        assertEquals("answer", answer);
        verify(interactionRepository).save(any(AiInteraction.class));
    }
}
