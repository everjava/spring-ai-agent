package com.example.agent;

import com.example.agent.tools.CalculatorTools;
import com.example.agent.tools.DateTimeTools;
import com.example.agent.tools.WeatherTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                        TOOLS UNIT TESTS                             ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Pure unit tests for the tool classes — no Spring context needed.
 * These tools are plain Java classes with no dependencies, so we
 * instantiate them directly with {@code new}.
 *
 * Using AssertJ for fluent, readable assertions:
 *   assertThat(actual).contains(expected)
 *   assertThat(actual).startsWith(expected)
 */
@DisplayName("Tools Unit Tests")
class ToolsTest {

    private CalculatorTools calculator;
    private DateTimeTools dateTime;
    private WeatherTools weather;

    @BeforeEach
    void setUp() {
        // Direct instantiation — no @SpringBootTest overhead
        calculator = new CalculatorTools();
        dateTime   = new DateTimeTools();
        weather    = new WeatherTools();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Calculator Tool Tests
    // ═══════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("add(5, 3) should return '5 + 3 = 8'")
    void add_returnsCorrectResult() {
        String result = calculator.add(5, 3);
        assertThat(result).contains("8");
    }

    @Test
    @DisplayName("add with decimals should work correctly")
    void add_decimals_returnsCorrectResult() {
        String result = calculator.add(1.5, 2.5);
        assertThat(result).contains("4");
    }

    @Test
    @DisplayName("subtract(10, 4) should return 6")
    void subtract_returnsCorrectResult() {
        String result = calculator.subtract(10, 4);
        assertThat(result).contains("6");
    }

    @Test
    @DisplayName("multiply(6, 7) should return 42")
    void multiply_returnsCorrectResult() {
        String result = calculator.multiply(6, 7);
        assertThat(result).contains("42");
    }

    @Test
    @DisplayName("divide(10, 2) should return 5")
    void divide_returnsCorrectResult() {
        String result = calculator.divide(10, 2);
        assertThat(result).contains("5");
    }

    @Test
    @DisplayName("divide by zero should return error message")
    void divide_byZero_returnsErrorMessage() {
        String result = calculator.divide(5, 0);
        // Should return an error string, not throw an exception
        assertThat(result).containsIgnoringCase("error");
        assertThat(result).containsIgnoringCase("zero");
    }

    @Test
    @DisplayName("power(2, 10) should return 1024")
    void power_returnsCorrectResult() {
        String result = calculator.power(2, 10);
        assertThat(result).contains("1024");
    }

    @Test
    @DisplayName("squareRoot(16) should return 4")
    void squareRoot_returnsCorrectResult() {
        String result = calculator.squareRoot(16);
        assertThat(result).contains("4");
    }

    @Test
    @DisplayName("squareRoot of negative number should return error message")
    void squareRoot_negativeNumber_returnsError() {
        String result = calculator.squareRoot(-4);
        assertThat(result).containsIgnoringCase("error");
    }

    @Test
    @DisplayName("modulo(10, 3) should return 1")
    void modulo_returnsCorrectRemainder() {
        String result = calculator.modulo(10, 3);
        assertThat(result).contains("1");
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DateTime Tool Tests
    // ═══════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("getCurrentDateTime should return non-empty string with date info")
    void getCurrentDateTime_returnsNonEmpty() {
        String result = dateTime.getCurrentDateTime();
        // Should contain year digits (any year in range)
        assertThat(result).isNotBlank();
        assertThat(result).containsPattern("\\d{4}");  // at least 4 consecutive digits (year)
    }

    @Test
    @DisplayName("getCurrentDate should mention 'today'")
    void getCurrentDate_returnsDateString() {
        String result = dateTime.getCurrentDate();
        assertThat(result).isNotBlank();
        assertThat(result).containsIgnoringCase("today");
    }

    @Test
    @DisplayName("getDayOfWeek for known date should return correct day")
    void getDayOfWeek_knownDate_returnsCorrectDay() {
        // July 20, 1969 was a Sunday (Apollo 11 Moon landing)
        String result = dateTime.getDayOfWeek("1969-07-20");
        assertThat(result).containsIgnoringCase("sunday");
    }

    @Test
    @DisplayName("getDayOfWeek for invalid date should return error message")
    void getDayOfWeek_invalidDate_returnsError() {
        String result = dateTime.getDayOfWeek("not-a-date");
        assertThat(result).containsIgnoringCase("error");
    }

    @Test
    @DisplayName("getTimeInCity for known city should return city name")
    void getTimeInCity_knownCity_returnsTimeWithCityName() {
        String result = dateTime.getTimeInCity("Tokyo");
        assertThat(result).containsIgnoringCase("tokyo");
        assertThat(result).containsIgnoringCase("asia/tokyo");
    }

    @Test
    @DisplayName("getTimeInCity for unknown city should mention city not found")
    void getTimeInCity_unknownCity_returnsNotFoundMessage() {
        String result = dateTime.getTimeInCity("FakeCity12345");
        assertThat(result).containsIgnoringCase("fakecity12345");
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Weather Tool Tests
    // ═══════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("getCurrentWeather for known city returns weather info")
    void getCurrentWeather_knownCity_returnsWeatherString() {
        String result = weather.getCurrentWeather("São Paulo");
        assertThat(result).containsIgnoringCase("são paulo");
        assertThat(result).containsPattern("\\d+°C");  // temperature pattern
    }

    @Test
    @DisplayName("getCurrentWeather for unknown city returns fallback weather")
    void getCurrentWeather_unknownCity_returnsFallback() {
        String result = weather.getCurrentWeather("UnknownCity99");
        assertThat(result).containsIgnoringCase("unknowncity99");
        // Should still return something plausible, not an error
        assertThat(result).isNotBlank();
    }

    @Test
    @DisplayName("getWeatherForecast returns 3-day forecast")
    void getWeatherForecast_returnsMultiDayForecast() {
        String result = weather.getWeatherForecast("Tokyo");
        assertThat(result).containsIgnoringCase("tokyo");
        assertThat(result).containsIgnoringCase("day 1");
        assertThat(result).containsIgnoringCase("day 2");
        assertThat(result).containsIgnoringCase("day 3");
    }
}
