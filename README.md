# 🤖 Spring AI Agent

A complete, production-ready **AI Agent** built with **Spring AI 1.1.3**, **Java 25**, and **Spring Boot 3.5.6**.

Demonstrates autonomous **tool calling**, **multi-turn conversation memory**, a full **REST API**, and an interactive **chat UI** — all in a single self-contained Spring Boot application.

---

## ✨ Features

| Feature | Details |
|---|---|
| **Tool Calling** | Agent autonomously decides which tools to call and when |
| **Conversation Memory** | Per-session history across multiple HTTP requests |
| **3 Tool Sets** | 🌦 Weather · 🧮 Calculator · 📅 DateTime (14 tools total) |
| **REST API** | Clean JSON API with full OpenAPI / Swagger documentation |
| **Chat UI** | Modern dark-mode interface served at `http://localhost:8080` |
| **Input Validation** | Bean Validation on all request DTOs |
| **Error Handling** | Centralised `@RestControllerAdvice` with consistent error responses |
| **Actuator** | Health, metrics, and info endpoints |
| **Unit Tests** | MockMvc controller tests + pure tool unit tests |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Chat UI / REST Client                        │
└────────────────────────────┬────────────────────────────────────────┘
                             │ POST /api/agent/chat
                             ▼
┌─────────────────────────────────────────────────────────────────────┐
│                       AgentController                               │
│  @Valid input validation · delegates to AgentService                │
└────────────────────────────┬────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────────┐
│                        AgentService                                 │
│                                                                     │
│  ┌──────────────────────┐    ┌───────────────────────────────────┐  │
│  │ MessageChatMemory    │    │         ChatClient                │  │
│  │ Advisor              │───▶│  (Spring AI fluent API)           │  │
│  │ (loads + saves       │    │  .user(message)                   │  │
│  │  conversation        │    │  .advisors(memoryAdvisor)         │  │
│  │  history per         │    │  .tools(weather, calc, datetime)  │  │
│  │  conversationId)     │    │  .call().content()                │  │
│  └──────────────────────┘    └──────────────┬────────────────────┘  │
│                                             │                       │
└─────────────────────────────────────────────┼───────────────────────┘
                                              │ OpenAI API
                                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│                     OpenAI (gpt-4o-mini)                            │
│                                                                     │
│  Receives: system prompt + conversation history + user message      │
│            + JSON schemas for all 14 tools                          │
│                                                                     │
│  Decides: direct answer OR tool call(s)                             │
│                                                                     │
│  If tool call → Spring AI invokes Java method → result sent back    │
│  Loop repeats until LLM produces a final text answer                │
└─────────────────────────────────────────────────────────────────────┘
                  │ tool call result ▲
                  ▼                  │
┌─────────────────────────────────────────────────────────────────────┐
│                     Tool Classes (@Component)                       │
│                                                                     │
│  WeatherTools       — getCurrentWeather, getWeatherForecast         │
│  CalculatorTools    — add, subtract, multiply, divide,              │
│                       power, squareRoot, modulo                     │
│  DateTimeTools      — getCurrentDateTime, getCurrentDate,           │
│                       getDayOfWeek, getTimeInCity, getTimezone      │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites

| Tool | Version | Notes                                                         |
|---|---|---------------------------------------------------------------|
| **JDK** | 25 | [Temurin 25](https://adoptium.net/) recommended               |
| **Maven** | 3.9+ | Or use the included `./mvnw` wrapper                          |
| **API Key** | — | Get one at [platform.claude.com](https://platform.claude.com) |

### 1. Set your API key

```bash
# Linux / macOS
export ANTHROPIC_API_KEY=sk-your-key-here

# Windows PowerShell
$env:ANTHROPIC_API_KEY = "sk-your-key-here"

# Windows CMD
set ANTHROPIC_API_KEY=sk-your-key-here
```

### 2. Run the application

```bash
# Clone / unzip the project, then:
cd spring-ai-agent

# Using Maven wrapper (no local Maven needed)
./mvnw spring-boot:run

# Or with local Maven
mvn spring-boot:run
```

### 3. Open the chat UI

```
http://localhost:8080
```

### 4. Explore the API

```
http://localhost:8080/swagger-ui.html
```

---

## 📡 REST API Reference

### `POST /api/agent/chat`

Send a message to the AI agent.

**Request body:**
```json
{
  "conversationId": "optional-uuid-for-multi-turn",
  "message": "What's the weather in São Paulo? Also, what is 15 * 7?"
}
```

**Response:**
```json
{
  "conversationId": "550e8400-e29b-41d4-a716-446655440000",
  "agentResponse": "The weather in São Paulo is ⛅ Partly cloudy | 26°C...\n\nAnd 15 × 7 = 105.",
  "userMessage": "What's the weather in São Paulo? Also, what is 15 * 7?",
  "processingTimeMs": 1243,
  "timestamp": "2026-03-24T14:30:00.123"
}
```

> 💡 **Multi-turn tip:** Save `conversationId` from the first response and include it in subsequent requests to maintain conversation context.

### `GET /api/agent/conversations/{conversationId}/history`

Retrieve conversation history (last 20 messages by default).

```
GET /api/agent/conversations/550e8400-e29b-41d4-a716-446655440000/history?limit=10
```

### `DELETE /api/agent/conversations/{conversationId}`

Clear conversation history (start fresh).

### `GET /api/agent/health`

Agent status and available tools.

---

## 🛠️ Available Tools

### 🌦 Weather Tools (`WeatherTools`)

| Tool | Description |
|---|---|
| `getCurrentWeather(city)` | Current conditions, temperature, humidity, wind |
| `getWeatherForecast(city)` | 3-day day-by-day forecast |

**Supported cities:** São Paulo, Rio de Janeiro, Florianópolis, New York, London, Tokyo, Sydney, Paris, Berlin, Toronto, Dubai, Reykjavik, Curitiba *(simulated data — no real API key needed)*

### 🧮 Calculator Tools (`CalculatorTools`)

| Tool | Description |
|---|---|
| `add(a, b)` | Addition: a + b |
| `subtract(a, b)` | Subtraction: a - b |
| `multiply(a, b)` | Multiplication: a × b |
| `divide(a, b)` | Division: a ÷ b (with zero-guard) |
| `power(base, exp)` | Exponentiation: base^exp |
| `squareRoot(n)` | Square root: √n |
| `modulo(a, b)` | Remainder: a mod b |

### 📅 DateTime Tools (`DateTimeTools`)

| Tool | Description |
|---|---|
| `getCurrentDateTime()` | Full date, time, day of week, week number |
| `getCurrentDate()` | Today's date with day name |
| `getDayOfWeek(date)` | Day of week for any YYYY-MM-DD date |
| `getTimeInCity(city)` | Current time in a city's timezone |
| `getTimezone(city)` | IANA timezone identifier for a city |

---

## 💬 Example Prompts

Try these in the chat UI or via the API:

```
"What's the weather in São Paulo and London right now?"

"What is 2 to the power of 32? And what is the square root of 225?"

"What day of the week was the first Moon landing (July 20, 1969)?
 Also, what time is it right now in Tokyo?"

"Get the 3-day forecast for Rio de Janeiro, then if it rains
 2 out of 3 days, what's the percentage?"

"What's today's date? Calculate how many days are in 3 years."
```

---

## 🗂️ Project Structure

```
spring-ai-agent/
├── pom.xml                                          # Maven build + Spring AI BOM
└── src/
    ├── main/
    │   ├── java/com/example/agent/
    │   │   ├── AgentApplication.java                # Spring Boot entry point
    │   │   ├── config/
    │   │   │   └── AgentConfig.java                 # ChatClient + ChatMemory beans
    │   │   ├── controller/
    │   │   │   ├── AgentController.java             # REST API endpoints
    │   │   │   └── GlobalExceptionHandler.java      # Centralised error handling
    │   │   ├── model/
    │   │   │   ├── ChatRequest.java                 # Request DTO (record)
    │   │   │   ├── ChatResponse.java                # Response DTO (record)
    │   │   │   └── ErrorResponse.java               # Error DTO (record)
    │   │   ├── service/
    │   │   │   └── AgentService.java                # Core agent orchestration
    │   │   └── tools/
    │   │       ├── WeatherTools.java                # @Tool weather methods
    │   │       ├── CalculatorTools.java             # @Tool arithmetic methods
    │   │       └── DateTimeTools.java               # @Tool date/time methods
    │   └── resources/
    │       ├── application.properties               # App + Spring AI configuration
    │       └── static/
    │           └── index.html                       # Chat UI (served by Spring Boot)
    └── test/
        └── java/com/example/agent/
            ├── AgentControllerTest.java             # MockMvc controller tests
            └── ToolsTest.java                       # Pure unit tests for tools
```

---

## ⚙️ Configuration

Key properties in `src/main/resources/application.properties`:

```properties
# OpenAI API key (set via environment variable)
spring.ai.openai.api-key=${OPENAI_API_KEY}

# Model selection
spring.ai.openai.chat.options.model=gpt-4o-mini

# Creativity (0.0 = deterministic, 2.0 = very random)
spring.ai.openai.chat.options.temperature=0.7

# Max tokens per response
spring.ai.openai.chat.options.max-tokens=1024

# Retry config for transient API errors
spring.ai.retry.max-attempts=3
spring.ai.retry.backoff.initial-interval=1000
```

### Switching to a different OpenAI model

```properties
# More capable, better at complex reasoning
spring.ai.openai.chat.options.model=gpt-4o

# Largest context window
spring.ai.openai.chat.options.model=gpt-4-turbo
```

### Switching to a different AI provider

Spring AI supports many providers. To switch to **Anthropic Claude**, replace the dependency in `pom.xml`:

```xml
<!-- Remove: spring-ai-openai-spring-boot-starter -->
<!-- Add: -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-anthropic-spring-boot-starter</artifactId>
</dependency>
```

Then update `application.properties`:
```properties
spring.ai.anthropic.api-key=${ANTHROPIC_API_KEY}
spring.ai.anthropic.chat.options.model=claude-sonnet-4-5-20251001
```

---

## 🧪 Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=ToolsTest

# Run with verbose output
mvn test -pl . --no-transfer-progress
```

Tests are designed to run **without an OpenAI API key** — the controller tests mock the service layer, and the tool tests are pure Java unit tests.

---

## 🔧 Extending the Agent

### Adding a new tool

1. Create a `@Component` class in `com.example.agent.tools`
2. Annotate methods with `@Tool(description = "...")`
3. Add the new bean to `AgentService` constructor and `.tools(...)` call

```java
@Component
public class StockTools {

    @Tool(description = "Get the current stock price for a given ticker symbol")
    public String getStockPrice(String ticker) {
        // call a real stock API here
        return String.format("%s: $150.25 (+1.2%%)", ticker);
    }
}
```

### Switching to persistent memory

Replace `InMemoryChatMemory` in `AgentConfig` with a persistent implementation:

```java
// Redis-backed memory (add spring-ai-redis dependency)
@Bean
public ChatMemory chatMemory(RedisTemplate<String, Object> redisTemplate) {
    return new RedisChatMemory(redisTemplate);
}
```

---

## 📦 Tech Stack

| Technology | Version | Role |
|---|---|---|
| **Java** | 25 | Language + runtime |
| **Spring Boot** | 3.5.6 | Application framework |
| **Spring AI** | 1.1.3 | AI integration framework |
| **OpenAI** | gpt-4o-mini | Language model |
| **Spring Web (Tomcat)** | embedded | HTTP server |
| **Spring Actuator** | — | Monitoring endpoints |
| **SpringDoc OpenAPI** | 2.8.8 | Swagger UI auto-generation |
| **Bean Validation** | 3.0 | Input validation |
| **JUnit 5 + MockMvc** | — | Testing |

---

## 📄 License

MIT — free to use, modify, and distribute.
