package com.example.agent.service;

import com.example.agent.model.ChatRequest;
import com.example.agent.model.ChatResponse;
import com.example.agent.tools.CalculatorTools;
import com.example.agent.tools.DateTimeTools;
import com.example.agent.tools.WeatherTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                         AGENT SERVICE                               ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * This is the heart of the AI agent — it orchestrates:
 *   1. Conversation memory (per-session message history)
 *   2. Tool registration (which tools the agent can use)
 *   3. Prompt construction and LLM invocation
 *   4. Response processing
 *
 * Agentic Loop (what happens on each chat() call):
 * ─────────────────────────────────────────────────
 *   User message
 *       │
 *       ▼
 *   [MessageChatMemoryAdvisor] — prepends conversation history to the prompt
 *       │
 *       ▼
 *   [ChatClient] sends prompt + system message + tools to LLM (OpenAI API)
 *       │
 *       ▼
 *   LLM decides: direct answer OR tool call?
 *       │
 *       ├── Direct answer → return text to user
 *       │
 *       └── Tool call → Spring AI invokes the Java method → result sent back to LLM
 *                            │
 *                            └── LLM incorporates result → final answer → user
 *
 * The loop repeats until the LLM produces a final text answer (no more tool calls).
 */
@Service  // @Service is a specialisation of @Component — marks this as a business logic bean
public class AgentService {

    // SLF4J logger — logs to the console with timestamps, class name, and level
    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    // ─── Injected Dependencies ────────────────────────────────────────────

    // ChatClient: the Spring AI high-level interface to the LLM
    // (configured in AgentConfig with default system prompt)
    private final ChatClient chatClient;

    // ChatMemory: stores message history keyed by conversationId
    // (InMemoryChatMemory bean from AgentConfig)
    private final ChatMemory chatMemory;

    // The three tool sets the agent can invoke:
    private final WeatherTools weatherTools;
    private final CalculatorTools calculatorTools;
    private final DateTimeTools dateTimeTools;

    /**
     * Constructor injection — preferred over @Autowired field injection because:
     *   - Makes dependencies explicit and visible
     *   - Enables immutability (final fields)
     *   - Simplifies unit testing (no reflection needed)
     */
    public AgentService(
            ChatClient chatClient,
            ChatMemory chatMemory,
            WeatherTools weatherTools,
            CalculatorTools calculatorTools,
            DateTimeTools dateTimeTools) {
        this.chatClient      = chatClient;
        this.chatMemory      = chatMemory;
        this.weatherTools    = weatherTools;
        this.calculatorTools = calculatorTools;
        this.dateTimeTools   = dateTimeTools;
    }

    /**
     * Process a chat message through the AI agent.
     *
     * This is the main entry point called by the controller.
     * It handles:
     *   - Generating a conversationId if none is provided
     *   - Building the per-request memory advisor
     *   - Calling the LLM with tools
     *   - Measuring processing time
     *
     * @param request the user's chat request (message + optional conversationId)
     * @return {@link ChatResponse} containing the agent's answer and metadata
     */
    public ChatResponse chat(ChatRequest request) {
        // ── Step 1: Resolve conversation ID ──────────────────────────────
        // If the client didn't provide an ID, generate a new UUID.
        // The client should reuse this ID for subsequent turns in the same conversation.
        String conversationId = (request.conversationId() == null || request.conversationId().isBlank())
                ? UUID.randomUUID().toString()
                : request.conversationId();

        log.info("Processing chat request [conversationId={}]: {}", conversationId,
                truncate(request.message(), 80));

        // ── Step 2: Record the start time for latency measurement ─────────
        long startTime = System.currentTimeMillis();

        try {
            // ── Step 3: Build the per-request memory advisor ─────────────
            // MessageChatMemoryAdvisor is an "around" advisor that:
            //   BEFORE the LLM call: loads the last N messages from ChatMemory
            //     and prepends them to the prompt as context
            //   AFTER the LLM call: saves both the user message and the
            //     assistant response to ChatMemory for future turns
            //
            // We create a new advisor per request with the specific conversationId
            // so each conversation has isolated, independent history.
            MessageChatMemoryAdvisor memoryAdvisor = MessageChatMemoryAdvisor
                    .builder(chatMemory)          // bind to our InMemoryChatMemory bean
                    .conversationId(conversationId) // isolate this conversation
                    .build();

            // ── Step 4: Build and execute the prompt ─────────────────────
            // The ChatClient fluent API builds the request:
            //   .prompt()           → start building a prompt
            //   .user(message)      → add the user's message
            //   .advisors(...)      → attach the memory advisor (pre/post hooks)
            //   .tools(...)         → register available tools for this request
            //   .call()             → send to the LLM (blocking call)
            //   .content()          → extract the final text response
            //
            // Spring AI handles the agentic tool-call loop automatically:
            // If the LLM returns a tool call, Spring AI invokes the method,
            // sends the result back, and loops until a final text answer arrives.
            String agentResponse = chatClient
                    .prompt()
                    .user(request.message())           // the user's question
                    .advisors(memoryAdvisor)            // attach memory (history) advisor
                    .tools(                             // register tool instances for this call
                            weatherTools,              //  → weather queries
                            calculatorTools,           //  → arithmetic operations
                            dateTimeTools              //  → date/time lookups
                    )
                    .call()                            // execute (blocks until LLM responds)
                    .content();                        // extract the text content

            // ── Step 5: Compute processing time ──────────────────────────
            long processingTimeMs = System.currentTimeMillis() - startTime;

            log.info("Chat request completed [conversationId={}] in {}ms",
                    conversationId, processingTimeMs);

            // ── Step 6: Build and return the response DTO ─────────────────
            return ChatResponse.of(conversationId, agentResponse, request.message(), processingTimeMs);

        } catch (Exception e) {
            // Log the full stack trace for debugging but propagate a clean exception
            // The GlobalExceptionHandler will translate this into an HTTP 500 response
            log.error("Error processing chat request [conversationId={}]: {}",
                    conversationId, e.getMessage(), e);
            throw new RuntimeException("Failed to process chat request: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieve the conversation history for a given session.
     *
     * Returns the raw list of Message objects (UserMessage + AssistantMessage
     * alternating). Each message has a type and content.
     *
     * @param conversationId the session ID
     * @param maxMessages    maximum number of messages to return (most recent first)
     * @return list of messages, empty list if conversation not found
     */
    public List<Message> getConversationHistory(String conversationId, int maxMessages) {
        log.debug("Fetching conversation history [conversationId={}, maxMessages={}]",
                conversationId, maxMessages);

        // ChatMemory.get() returns messages in chronological order (oldest first)
        // The maxMessages parameter limits how many we retrieve
        return chatMemory.get(conversationId);
    }

    /**
     * Clear all messages from a conversation session.
     *
     * Useful for "New Chat" functionality — the client sends the current
     * conversationId and the history is wiped from memory.
     *
     * @param conversationId the session ID to clear
     */
    public void clearConversation(String conversationId) {
        log.info("Clearing conversation history [conversationId={}]", conversationId);
        // ChatMemory.clear() removes all messages for this conversationId
        chatMemory.clear(conversationId);
    }

    // ─── Private Utilities ───────────────────────────────────────────────

    /**
     * Truncates a string for log output so we don't flood logs with huge messages.
     *
     * @param text      the string to truncate
     * @param maxLength maximum characters before truncation
     * @return truncated string with "..." suffix if truncated
     */
    private String truncate(String text, int maxLength) {
        if (text == null) return "(null)";
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }
}
