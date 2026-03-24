package com.example.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║              SPRING AI AGENT — Entry Point                          ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * This is the main entry point of the Spring AI Agent application.
 *
 * What is an AI Agent?
 * --------------------
 * An AI Agent is a Large Language Model (LLM) that can:
 *   1. Understand natural language instructions
 *   2. Decide WHICH tools to call and WHEN (autonomous decision-making)
 *   3. Remember context across a multi-turn conversation
 *   4. Reason about tool results and compose final answers
 *
 * This agent demonstrates:
 *   - Tool Calling (Function Calling): The LLM decides at runtime which
 *     Java methods to invoke (weather, calculator, date/time tools)
 *   - Conversation Memory: Each conversation retains history across
 *     multiple HTTP requests using InMemoryChatMemory
 *   - REST API: Stateless HTTP interface to the agent
 *   - Swagger UI: Interactive API documentation at /swagger-ui.html
 *
 * Prerequisites:
 * --------------
 *   Set the OPENAI_API_KEY environment variable before running:
 *     export OPENAI_API_KEY=sk-...
 *   Or add it to application.properties / application.yml.
 *
 * Running:
 * --------
 *   mvn spring-boot:run
 *   Then open: http://localhost:8080
 *
 * @author  Spring AI Agent Demo
 * @version 1.0.0
 * @since   Java 25 / Spring AI 1.1.3
 */
@SpringBootApplication
// @SpringBootApplication is a convenience annotation that combines:
//   @Configuration  — marks this class as a source of bean definitions
//   @EnableAutoConfiguration — tells Spring Boot to auto-configure beans
//   @ComponentScan — scans this package and sub-packages for @Component, etc.
public class AgentApplication {

    public static void main(String[] args) {
        // SpringApplication.run() bootstraps the Spring IoC container,
        // starts the embedded Tomcat server, and wires all beans together.
        SpringApplication.run(AgentApplication.class, args);
    }
}
