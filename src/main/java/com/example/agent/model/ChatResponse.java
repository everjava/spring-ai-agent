package com.example.agent.model;

import java.time.LocalDateTime;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                      CHAT RESPONSE MODEL                            ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Represents the agent's response returned to the client after processing
 * a chat message.
 *
 * The client should:
 *   1. Store the returned {@code conversationId} and send it with every
 *      subsequent request to maintain conversation continuity.
 *   2. Display {@code agentResponse} to the user.
 *   3. Optionally show {@code processingTimeMs} for debugging/UX.
 *
 * Using nested records for a clean, self-documenting API model structure.
 */
public record ChatResponse(

        /**
         * The conversation session ID.
         * Echo back the conversationId from the request,
         * or the newly generated one if none was provided.
         * The client MUST reuse this for the next message.
         */
        String conversationId,

        /**
         * The agent's reply to the user's message.
         * This is the final, human-readable answer after any tool calls
         * have been made and their results incorporated.
         */
        String agentResponse,

        /**
         * The original user message (echoed for client-side display).
         * Useful for building chat UI without maintaining local state.
         */
        String userMessage,

        /**
         * Time taken to process the request in milliseconds.
         * Includes LLM API call time and any tool execution overhead.
         */
        long processingTimeMs,

        /**
         * Timestamp of when the response was generated (ISO-8601).
         */
        LocalDateTime timestamp

) {
    /**
     * Factory method — convenient static constructor for success responses.
     *
     * @param conversationId  the session ID
     * @param agentResponse   the LLM's answer
     * @param userMessage     the original user question
     * @param processingTimeMs elapsed time in ms
     * @return a fully populated ChatResponse
     */
    public static ChatResponse of(
            String conversationId,
            String agentResponse,
            String userMessage,
            long processingTimeMs) {
        return new ChatResponse(
                conversationId,
                agentResponse,
                userMessage,
                processingTimeMs,
                LocalDateTime.now()
        );
    }
}
