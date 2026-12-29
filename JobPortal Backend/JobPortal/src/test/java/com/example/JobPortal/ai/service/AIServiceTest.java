
package com.example.JobPortal.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIServiceTest {

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    private AIService aiService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.build()).thenReturn(chatClient);
        aiService = new AIService(chatClientBuilder);
    }

    @Test
    void chat_shouldReturnAIResponse_whenPromptIsSuccessful() {

        String prompt = "Explain Java OOP";
        String expectedResponse = "Java OOP has four main principles.";

        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(prompt)).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn(expectedResponse);

        String result = aiService.chat(prompt);

        assertEquals(expectedResponse, result);

        verify(chatClientBuilder).build();
        verify(chatClient).prompt();
        verify(requestSpec).user(prompt);
        verify(requestSpec).call();
        verify(responseSpec).content();
    }

    @Test
    void chat_shouldReturnNull_whenAIResponseIsNull() {

        String prompt = "Explain Java";

        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(prompt)).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn(null);

        String result = aiService.chat(prompt);

        assertNull(result);
    }

    @Test
    void chat_shouldRethrowException_whenAIRequestFails() {

        String prompt = "Explain Java";
        RuntimeException exception =
                new RuntimeException("AI service unavailable");

        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(prompt)).thenReturn(requestSpec);
        when(requestSpec.call()).thenThrow(exception);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> aiService.chat(prompt)
        );

        assertSame(exception, thrown);
    }
}
