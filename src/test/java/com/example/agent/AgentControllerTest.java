package com.example.agent;

import com.example.agent.controller.AgentController;
import com.example.agent.model.ChatRequest;
import com.example.agent.model.ChatResponse;
import com.example.agent.service.AgentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                   AGENT CONTROLLER TESTS                            ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Unit tests for the REST controller layer.
 *
 * We use {@code @WebMvcTest} (not {@code @SpringBootTest}) to test only
 * the MVC layer in isolation:
 *   - Spring Boot wires up MockMvc, Jackson, and the controller beans
 *   - Service beans are replaced with Mockito mocks (@MockBean)
 *   - No real HTTP server is started (fast tests!)
 *   - No real OpenAI API calls are made
 *
 * Test Strategy:
 * ─────────────
 *   - Verify HTTP status codes and response structure
 *   - Verify input validation works (400 for blank message)
 *   - Verify that the controller delegates to the service correctly
 */
@WebMvcTest(AgentController.class)
// @WebMvcTest slices the context to only web layer beans
@DisplayName("AgentController Tests")
class AgentControllerTest {

    @Autowired
    // MockMvc simulates HTTP requests without a real server
    private MockMvc mockMvc;

    @MockBean
    // Replace AgentService with a Mockito mock — no real AI calls
    private AgentService agentService;

    @Autowired
    // ObjectMapper for serialising request bodies to JSON
    private ObjectMapper objectMapper;

    // ── POST /api/agent/chat ─────────────────────────────────────────────

    @Test
    @DisplayName("POST /chat — valid request returns 200 with agent response")
    void chat_validRequest_returns200() throws Exception {
        // ── ARRANGE ──
        // Create a mock ChatResponse that the AgentService would return
        ChatResponse mockResponse = ChatResponse.of(
                "test-conversation-id",
                "The weather in São Paulo is sunny and warm.",
                "What's the weather in São Paulo?",
                350L
        );

        // Tell Mockito: when agentService.chat(any request) is called, return mockResponse
        when(agentService.chat(any(ChatRequest.class))).thenReturn(mockResponse);

        // ── ACT + ASSERT ──
        // Perform the POST request and verify the response
        mockMvc.perform(
                        post("/api/agent/chat")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new ChatRequest(null, "What's the weather in São Paulo?")
                                ))
                )
                .andExpect(status().isOk())                          // HTTP 200
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // JSON body
                .andExpect(jsonPath("$.conversationId").value("test-conversation-id"))
                .andExpect(jsonPath("$.agentResponse").isNotEmpty())
                .andExpect(jsonPath("$.userMessage").value("What's the weather in São Paulo?"))
                .andExpect(jsonPath("$.processingTimeMs").isNumber());

        // Verify the service was called exactly once
        verify(agentService, times(1)).chat(any(ChatRequest.class));
    }

    @Test
    @DisplayName("POST /chat — blank message returns 400 Bad Request")
    void chat_blankMessage_returns400() throws Exception {
        // ── ACT + ASSERT ──
        // A blank message should fail Bean Validation (@NotBlank) BEFORE the service is called
        mockMvc.perform(
                        post("/api/agent/chat")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new ChatRequest(null, "")  // empty message
                                ))
                )
                .andExpect(status().isBadRequest())       // HTTP 400
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        // Service should NEVER be called if validation fails
        verify(agentService, never()).chat(any());
    }

    @Test
    @DisplayName("POST /chat — with conversationId continues existing conversation")
    void chat_withConversationId_passedToService() throws Exception {
        // ── ARRANGE ──
        String existingConvId = "existing-conv-123";

        ChatResponse mockResponse = ChatResponse.of(
                existingConvId,
                "Based on our previous discussion about São Paulo...",
                "And what about Rio?",
                280L
        );

        when(agentService.chat(any(ChatRequest.class))).thenReturn(mockResponse);

        // ── ACT + ASSERT ──
        mockMvc.perform(
                        post("/api/agent/chat")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new ChatRequest(existingConvId, "And what about Rio?")
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value(existingConvId));
    }

    // ── GET /api/agent/conversations/{id}/history ────────────────────────

    @Test
    @DisplayName("GET /history — returns empty list for unknown conversation")
    void getHistory_unknownId_returnsEmptyList() throws Exception {
        // ── ARRANGE ──
        when(agentService.getConversationHistory(any(), anyInt())).thenReturn(List.of());

        // ── ACT + ASSERT ──
        mockMvc.perform(get("/api/agent/conversations/unknown-id/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("GET /history — invalid limit returns 400")
    void getHistory_invalidLimit_returns400() throws Exception {
        mockMvc.perform(get("/api/agent/conversations/some-id/history?limit=0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/agent/conversations/some-id/history?limit=101"))
                .andExpect(status().isBadRequest());
    }

    // ── DELETE /api/agent/conversations/{id} ─────────────────────────────

    @Test
    @DisplayName("DELETE /conversations/{id} — returns 204 No Content")
    void clearConversation_validId_returns204() throws Exception {
        // clearConversation is a void method — doNothing() is the default for Mockito mocks
        doNothing().when(agentService).clearConversation(any());

        mockMvc.perform(delete("/api/agent/conversations/conv-id-to-clear"))
                .andExpect(status().isNoContent());   // HTTP 204

        verify(agentService, times(1)).clearConversation("conv-id-to-clear");
    }

    // ── GET /api/agent/health ─────────────────────────────────────────────

    @Test
    @DisplayName("GET /health — returns UP status with tool list")
    void health_returnsUpStatus() throws Exception {
        mockMvc.perform(get("/api/agent/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.agent").value("SpringAgent"))
                .andExpect(jsonPath("$.availableTools").isArray());
    }
}
