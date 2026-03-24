package com.example.agent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                    AGENT CONFIGURATION                              ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * This class configures the core Spring AI components:
 *   1. {@link ChatMemory} — stores conversation history per session
 *   2. {@link ChatClient}  — the fluent interface for interacting with
 *      the LLM, with a default system prompt baked in
 *
 * Spring AI ChatClient is the high-level, fluent API analogous to
 * RestClient/WebClient for HTTP — it hides model-specific details and
 * provides a consistent programming model regardless of which LLM you use.
 */
@Configuration
public class AgentConfig {

    /**
     * System Prompt — the "personality brief" given to the LLM before
     * every conversation. This sets the agent's behaviour, capabilities,
     * and tone. It is prepended to every request automatically by
     * ChatClient when configured as a default system prompt.
     *
     * Best practices used here:
     *   - Define the agent's role clearly
     *   - List the available tools so the model knows its own capabilities
     *   - Give response style guidance (concise, explain reasoning)
     */
    private static final String SYSTEM_PROMPT = """
            You are an intelligent AI assistant named "SpringAgent" with access to specialized tools.
            
            YOUR AVAILABLE TOOLS:
            ─────────────────────────────────────────────────────────────────────────
            🌦  Weather Tools:
                • getCurrentWeather(city)     — current conditions & temperature
                • getWeatherForecast(city)    — 3-day forecast summary
            
            🧮  Calculator Tools:
                • add(a, b)       — add two numbers
                • subtract(a, b)  — subtract b from a
                • multiply(a, b)  — multiply two numbers
                • divide(a, b)    — divide a by b
                • power(base, exp)— raise base to the power of exp
            
            📅  DateTime Tools:
                • getCurrentDateTime()  — current date and time
                • getDayOfWeek(date)    — day of week for a date (YYYY-MM-DD)
                • getTimezone(city)     — timezone for a city
            ─────────────────────────────────────────────────────────────────────────
            
            BEHAVIOUR GUIDELINES:
            • Always use a tool when the question requires real-time or computed data.
            • Briefly explain which tool you are invoking and why.
            • If a tool call fails, gracefully explain the issue and offer alternatives.
            • Keep answers concise but complete.
            • When performing calculations, show the operation clearly.
            • Be friendly and professional.
            """;

    /**
     * ChatMemory Bean — provides in-memory storage for conversation history.
     *
     * {@link InMemoryChatMemoryRepository} stores messages in a ConcurrentHashMap keyed
     * by conversationId. Each conversation is a list of alternating User /
     * Assistant messages that are replayed on every new prompt to give the LLM
     * context about what has been discussed.
     *
     * Note: This is an in-process store — data is lost on restart.
     * For production, swap for a persistent implementation backed by
     * Redis, JDBC, MongoDB, etc.
     *
     * @return a new {@link InMemoryChatMemoryRepository} instance (singleton scope)
     */
    @Bean
    public ChatMemory chatMemory() {
        // InMemoryChatMemory is thread-safe and sufficient for demos /
        // single-node deployments. It implements ChatMemory which exposes
        // add(conversationId, message) and get(conversationId, lastN) APIs.
        return MessageWindowChatMemory.builder()
                .maxMessages(10)
                .chatMemoryRepository(new InMemoryChatMemoryRepository()).build();

    }

    /**
     * ChatClient Bean — the main entry point for interacting with the LLM.
     *
     * {@link ChatClient.Builder} is auto-configured by Spring AI based on
     * the model provider starter on the classpath (spring-ai-openai-spring-boot-starter).
     * It reads spring.ai.openai.* properties and wires the HTTP client.
     *
     * Here we layer on:
     *   - defaultSystem(): the agent's system prompt sent on every request
     *
     * We intentionally do NOT add advisors/tools here as defaults because
     * we want per-request control over conversationId for memory isolation.
     * Instead, advisors and tools are attached in AgentService per request.
     *
     * @param builder auto-injected builder from Spring AI auto-configuration
     * @return a fully configured ChatClient singleton
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                // Attach the system prompt to every outgoing request.
                // This is rendered before the user message in the prompt chain.
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }
}
