package com.example.agent.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                       CHAT REQUEST MODEL                            ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Represents an incoming chat request from the client.
 *
 * Using a Java {@code record} (introduced in Java 16, finalized in Java 21):
 *   - Immutable data carrier — all fields are final
 *   - Compact syntax — constructor, getters, equals, hashCode, toString auto-generated
 *   - Perfect for DTOs (Data Transfer Objects) where no mutation is needed
 *
 * Fields:
 * ───────
 * {@code conversationId} — Identifies the conversation session.
 *   - The client generates a UUID on first message and reuses it for
 *     all subsequent turns in the same conversation.
 *   - Spring AI uses this ID to store/retrieve conversation history
 *     from the ChatMemory store.
 *   - If null/blank, the AgentService will generate a new ID.
 *
 * {@code message} — The user's input text (required, 1–4000 characters).
 */
public record ChatRequest(

        /**
         * Unique identifier for the conversation session.
         * Generate a UUID on the client side and reuse it across turns.
         * If omitted, the agent starts a fresh conversation each time.
         *
         * Example: "550e8400-e29b-41d4-a716-446655440000"
         */
        String conversationId,

        /**
         * The user's message or question to the agent.
         * Must not be blank and must be between 1 and 4000 characters.
         */
        @NotBlank(message = "Message must not be blank")
        @Size(min = 1, max = 4000, message = "Message must be between 1 and 4000 characters")
        String message

) {}
