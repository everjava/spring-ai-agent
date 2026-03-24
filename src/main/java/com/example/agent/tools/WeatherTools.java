package com.example.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                        WEATHER TOOLS                                ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * This class defines weather-related tools that the AI agent can call.
 *
 * How Tool Calling Works in Spring AI:
 * ─────────────────────────────────────
 * 1. You annotate a method with {@code @Tool(description = "...")}
 * 2. Spring AI inspects the method signature at startup and generates
 *    a JSON Schema (function descriptor) for it
 * 3. This schema is sent to the LLM alongside the user's message
 * 4. The LLM decides IF and WHEN to call the tool (it returns a
 *    JSON tool-call request, not a text answer)
 * 5. Spring AI intercepts that response, invokes the Java method,
 *    and sends the result back to the LLM as a "tool result" message
 * 6. The LLM then formulates a final human-readable answer
 *
 * The data here is simulated (no real API calls) to keep the demo
 * self-contained and runnable without additional credentials.
 */
@Component  // Marks this as a Spring-managed bean so it can be @Autowired
public class WeatherTools {

    /**
     * Pre-loaded simulated weather data.
     * Key = city name (case-sensitive), Value = current conditions string.
     * In a real implementation this would call a weather API (e.g., OpenWeather).
     */
    private static final Map<String, String> CURRENT_WEATHER = Map.ofEntries(
            Map.entry("São Paulo",      "⛅ Partly cloudy | 26°C / 79°F | Humidity: 72% | Wind: 15 km/h SE"),
            Map.entry("Rio de Janeiro", "☀️  Sunny        | 32°C / 90°F | Humidity: 65% | Wind: 20 km/h NE"),
            Map.entry("Florianópolis",  "🌤 Mostly sunny  | 28°C / 82°F | Humidity: 68% | Wind: 25 km/h S"),
            Map.entry("New York",       "🌥 Overcast      | 14°C / 57°F | Humidity: 58% | Wind: 18 km/h NW"),
            Map.entry("London",         "🌧 Rainy         |  9°C / 48°F | Humidity: 85% | Wind: 22 km/h W"),
            Map.entry("Tokyo",          "🌸 Clear         | 18°C / 64°F | Humidity: 55% | Wind: 10 km/h N"),
            Map.entry("Sydney",         "☀️  Sunny        | 24°C / 75°F | Humidity: 50% | Wind: 12 km/h SW"),
            Map.entry("Paris",          "⛅ Partly cloudy | 12°C / 54°F | Humidity: 70% | Wind: 15 km/h W"),
            Map.entry("Berlin",         "🌩 Thunderstorm  |  8°C / 46°F | Humidity: 90% | Wind: 30 km/h NE"),
            Map.entry("Toronto",        "❄️  Snow showers  | -2°C / 28°F | Humidity: 80% | Wind: 20 km/h NW"),
            Map.entry("Dubai",          "☀️  Sunny        | 38°C / 100°F| Humidity: 30% | Wind:  8 km/h E"),
            Map.entry("Reykjavik",      "🌬 Windy         |  4°C / 39°F | Humidity: 75% | Wind: 45 km/h NW"),
            Map.entry("Curitiba",       "🌧 Light rain    | 17°C / 63°F | Humidity: 80% | Wind: 12 km/h S")
    );

    /**
     * 3-day forecast data per city.
     * Each entry is a multi-line string summarising 3 days.
     */
    private static final Map<String, String> FORECAST_DATA = Map.ofEntries(
            Map.entry("São Paulo",      "Day 1: Partly cloudy 26°C | Day 2: Rain showers 22°C | Day 3: Clear 29°C"),
            Map.entry("Rio de Janeiro", "Day 1: Sunny 32°C | Day 2: Sunny 34°C | Day 3: Partly cloudy 30°C"),
            Map.entry("Florianópolis",  "Day 1: Mostly sunny 28°C | Day 2: Partly cloudy 26°C | Day 3: Clear 30°C"),
            Map.entry("New York",       "Day 1: Overcast 14°C | Day 2: Rain 11°C | Day 3: Sunny 17°C"),
            Map.entry("London",         "Day 1: Rain 9°C | Day 2: Drizzle 10°C | Day 3: Overcast 12°C"),
            Map.entry("Tokyo",          "Day 1: Clear 18°C | Day 2: Partly cloudy 20°C | Day 3: Sunny 22°C"),
            Map.entry("Sydney",         "Day 1: Sunny 24°C | Day 2: Sunny 26°C | Day 3: Partly cloudy 23°C"),
            Map.entry("Paris",          "Day 1: Overcast 12°C | Day 2: Rain 10°C | Day 3: Cloudy 13°C")
    );

    /**
     * Returns the current weather conditions for the given city.
     *
     * The {@code @Tool} annotation is the key — it tells Spring AI to:
     *   - Generate a JSON schema for this method
     *   - Register it as a callable tool for the LLM
     *   - The "description" is sent to the LLM to help it decide when to use this tool
     *
     * The parameter name "city" is preserved by the -parameters compiler flag
     * and included in the JSON schema so the LLM knows what to pass.
     *
     * @param city the name of the city (e.g., "São Paulo", "London")
     * @return a string describing current weather conditions
     */
    @Tool(description = """
            Get the current real-time weather conditions for a specified city.
            Returns temperature (Celsius and Fahrenheit), weather condition,
            humidity percentage, and wind speed/direction.
            Use this when the user asks about current weather in any city.
            """)
    public String getCurrentWeather(String city) {
        // Look up the city in our simulated data map
        String weather = CURRENT_WEATHER.get(city);

        if (weather != null) {
            // City found in our database — return formatted weather string
            return String.format("Current weather in %s: %s", city, weather);
        }

        // City not in our pre-loaded data — return a generic (but plausible) response
        // In a real app you'd throw an exception or call a fallback API
        return String.format(
                "Current weather in %s: ☁️ Partly cloudy | 20°C / 68°F | Humidity: 60%% | Wind: 15 km/h " +
                "(Note: Using estimated data — city not in local database)",
                city
        );
    }

    /**
     * Returns a 3-day weather forecast for the given city.
     *
     * @param city the name of the city
     * @return a multi-line forecast string
     */
    @Tool(description = """
            Get a 3-day weather forecast for a specified city.
            Returns a day-by-day summary with expected conditions and temperatures.
            Use this when the user asks about upcoming or future weather.
            """)
    public String getWeatherForecast(String city) {
        // Retrieve forecast from simulated data
        String forecast = FORECAST_DATA.get(city);

        if (forecast != null) {
            return String.format("3-day forecast for %s:\n%s", city, forecast);
        }

        // Generic forecast for unknown cities
        return String.format(
                "3-day forecast for %s:\nDay 1: Partly cloudy 21°C | Day 2: Sunny 23°C | Day 3: Cloudy 19°C " +
                "(Note: Using estimated data)",
                city
        );
    }
}
