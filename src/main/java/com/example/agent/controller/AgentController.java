package com.example.agent.controller;

import com.example.agent.model.ChatRequest;
import com.example.agent.model.ChatResponse;
import com.example.agent.model.ErrorResponse;
import com.example.agent.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                        AGENT REST CONTROLLER                        ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Exposes the AI agent functionality over HTTP using a RESTful API.
 *
 * Endpoints:
 * ──────────
 *   POST   /api/agent/chat                        — send a message to the agent
 *   GET    /api/agent/conversations/{id}/history  — retrieve conversation history
 *   DELETE /api/agent/conversations/{id}          — clear conversation history
 *   GET    /api/agent/health                      — agent liveness check
 *
 * API Documentation:
 * ──────────────────
 *   Swagger UI:   http://localhost:8080/swagger-ui.html
 *   OpenAPI JSON: http://localhost:8080/v3/api-docs
 */
@RestController
// @RestController = @Controller + @ResponseBody on every method
// Automatically serialises return values to JSON

@RequestMapping("/api/agent")
// Base path for all endpoints in this controller

@Tag(name = "AI Agent", description = "Spring AI agent with tool calling and conversation memory")
// Swagger UI tag — groups these endpoints under a labelled section
public class AgentController {

    private static final Logger log = LoggerFactory.getLogger(AgentController.class);

    // AgentService handles all business logic — the controller is thin (just HTTP concerns)
    private final AgentService agentService;

    /**
     * Constructor injection of AgentService.
     * Spring Boot finds the AgentService bean and injects it automatically.
     */
    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    // ═══════════════════════════════════════════════════════════════════
    //  POST /api/agent/chat
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Send a message to the AI agent and receive a response.
     *
     * This is the main endpoint. The agent will:
     *   1. Load conversation history (if conversationId is provided)
     *   2. Decide whether to call any tools based on the message
     *   3. Execute tool calls as needed (weather, calculator, datetime)
     *   4. Return a coherent, context-aware response
     *
     * Multi-turn conversation example:
     *   Turn 1: { "message": "What's the weather in Tokyo?" }
     *           → returns conversationId + weather answer
     *   Turn 2: { "conversationId": "<id from turn 1>", "message": "And in London?" }
     *           → agent remembers context, fetches London weather
     *
     * @param request the user's chat request (validated automatically by @Valid)
     * @return HTTP 200 with ChatResponse on success, HTTP 400 for validation errors,
     *         HTTP 500 for LLM/service errors
     */
    @PostMapping(
            value = "/chat",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Chat with the AI agent",
            description = """
                    Send a message to the AI agent. The agent has access to:
                    - 🌦 Weather tools (getCurrentWeather, getWeatherForecast)
                    - 🧮 Calculator tools (add, subtract, multiply, divide, power, squareRoot, modulo)
                    - 📅 DateTime tools (getCurrentDateTime, getCurrentDate, getDayOfWeek, getTimeInCity)
                    
                    Include conversationId from a previous response to continue a conversation.
                    Omit conversationId (or set to null) to start a new conversation.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agent response generated successfully",
                    content = @Content(schema = @Schema(implementation = ChatResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request (blank message, too long, etc.)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "LLM or internal error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ChatResponse> chat(
            @Valid  // Triggers Bean Validation: @NotBlank, @Size on ChatRequest fields
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Chat message and optional conversation ID",
                    content = @Content(examples = {
                            @ExampleObject(name = "New Conversation",
                                    value = """
                                            {
                                              "message": "What's the weather in São Paulo?"
                                            }
                                            """),
                            @ExampleObject(name = "Continue Conversation",
                                    value = """
                                            {
                                              "conversationId": "550e8400-e29b-41d4-a716-446655440000",
                                              "message": "And what about Tokyo? Also, what's 15 * 7?"
                                            }
                                            """),
                            @ExampleObject(name = "Math + Date",
                                    value = """
                                            {
                                              "message": "What day of the week was July 4, 1776? Also, what is 2^10?"
                                            }
                                            """)
                    })
            )
            @RequestBody ChatRequest request) {

        log.debug("POST /api/agent/chat — message length: {}", request.message().length());

        // Delegate all processing to AgentService — controller stays thin
        ChatResponse response = agentService.chat(request);

        // Return HTTP 200 OK with the response body
        return ResponseEntity.ok(response);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GET /api/agent/conversations/{conversationId}/history
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Retrieve the message history for a conversation.
     *
     * Returns the last {@code limit} messages in chronological order
     * (oldest first). Each message has a type ("USER" or "ASSISTANT")
     * and text content.
     *
     * @param conversationId the UUID of the conversation session
     * @param limit          maximum number of messages to return (default: 20, max: 100)
     * @return list of message objects (possibly empty if conversation doesn't exist)
     */
    @GetMapping("/conversations/{conversationId}/history")
    @Operation(
            summary = "Get conversation history",
            description = "Retrieve the last N messages from a conversation session."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "History retrieved (empty list if not found)"),
            @ApiResponse(responseCode = "400", description = "Invalid limit parameter")
    })
    public ResponseEntity<List<Map<String, String>>> getHistory(
            @Parameter(description = "Conversation session ID", example = "550e8400-e29b-41d4-a716-446655440000")
            @PathVariable String conversationId,

            @Parameter(description = "Maximum number of messages to return (1-100)", example = "20")
            @RequestParam(defaultValue = "20") int limit) {

        // Validate the limit to prevent excessive memory reads
        if (limit < 1 || limit > 100) {
            return ResponseEntity.badRequest().build();
        }

        // Fetch the raw Message objects from memory
        List<Message> messages = agentService.getConversationHistory(conversationId, limit);

        // Map Message objects to simple maps for clean JSON serialisation
        // Message is a Spring AI domain object; we convert it to {"role": "...", "content": "..."}
        List<Map<String, String>> result = messages.stream()
                .map(msg -> Map.of(
                        "role",    msg.getMessageType().getValue(),  // "user" or "assistant"
                        "content", msg.getText()                     // the message text
                ))
                .toList();

        return ResponseEntity.ok(result);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DELETE /api/agent/conversations/{conversationId}
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Clear all messages from a conversation (start fresh).
     *
     * Useful for a "New Chat" button on the frontend.
     * After clearing, the same conversationId can be reused or the
     * client can generate a new one.
     *
     * @param conversationId the conversation session ID to clear
     * @return HTTP 204 No Content on success
     */
    @DeleteMapping("/conversations/{conversationId}")
    @Operation(
            summary = "Clear conversation history",
            description = "Delete all messages from a conversation session. The session ID can be reused."
    )
    @ApiResponse(responseCode = "204", description = "Conversation cleared successfully")
    public ResponseEntity<Void> clearConversation(
            @Parameter(description = "Conversation session ID to clear")
            @PathVariable String conversationId) {

        agentService.clearConversation(conversationId);

        // HTTP 204 No Content: success with no response body
        return ResponseEntity.noContent().build();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GET /api/agent/health
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Simple health check endpoint for the agent.
     *
     * Returns metadata about the running agent configuration.
     * This complements Spring Actuator's /actuator/health endpoint.
     *
     * @return agent info map
     */
    @GetMapping("/health")
    @Operation(summary = "Agent health check", description = "Returns agent status and available tools.")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status",          "UP",
                "agent",           "SpringAgent",
                "version",         "1.0.0",
                "springAiVersion", "1.1.3",
                "javaVersion",     System.getProperty("java.version"),
                "availableTools",  List.of(
                        "getCurrentWeather", "getWeatherForecast",
                        "add", "subtract", "multiply", "divide", "power", "squareRoot", "modulo",
                        "getCurrentDateTime", "getCurrentDate", "getDayOfWeek", "getTimeInCity", "getTimezone"
                )
        ));
    }
}
