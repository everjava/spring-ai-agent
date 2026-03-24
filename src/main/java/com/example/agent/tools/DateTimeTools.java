package com.example.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                      DATE / TIME TOOLS                              ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Provides date/time tools for the AI agent.
 *
 * LLMs do NOT have access to real-time clocks — their training data has
 * a knowledge cutoff and they have no concept of "now" without external
 * input. These tools bridge that gap by giving the agent access to the
 * actual system clock and timezone database.
 *
 * Why this matters for Agents:
 * ─────────────────────────────
 * A user asking "What day is it?" or "Is today a weekday?" would otherwise
 * get a hallucinated or incorrect answer. With these tools the agent can
 * call getCurrentDateTime() and provide an accurate, grounded response.
 */
@Component
public class DateTimeTools {

    /**
     * Formatter for displaying full date-time in a human-readable format.
     * Example: "Monday, 24 March 2026 at 14:30:45"
     */
    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy 'at' HH:mm:ss", Locale.ENGLISH);

    /**
     * Formatter for ISO date input (YYYY-MM-DD) used in getDayOfWeek().
     */
    private static final DateTimeFormatter ISO_DATE =
            DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * City → ZoneId mapping for common cities.
     * This simulates a timezone lookup service.
     */
    private static final Map<String, String> CITY_TIMEZONES = Map.ofEntries(
            Map.entry("São Paulo",       "America/Sao_Paulo"),
            Map.entry("Rio de Janeiro",  "America/Sao_Paulo"),
            Map.entry("Florianópolis",   "America/Sao_Paulo"),
            Map.entry("Brasília",        "America/Sao_Paulo"),
            Map.entry("Recife",          "America/Recife"),
            Map.entry("Manaus",          "America/Manaus"),
            Map.entry("New York",        "America/New_York"),
            Map.entry("Los Angeles",     "America/Los_Angeles"),
            Map.entry("Chicago",         "America/Chicago"),
            Map.entry("London",          "Europe/London"),
            Map.entry("Paris",           "Europe/Paris"),
            Map.entry("Berlin",          "Europe/Berlin"),
            Map.entry("Tokyo",           "Asia/Tokyo"),
            Map.entry("Sydney",          "Australia/Sydney"),
            Map.entry("Toronto",         "America/Toronto"),
            Map.entry("Dubai",           "Asia/Dubai"),
            Map.entry("Reykjavik",       "Atlantic/Reykjavik"),
            Map.entry("Beijing",         "Asia/Shanghai"),
            Map.entry("Moscow",          "Europe/Moscow"),
            Map.entry("Singapore",       "Asia/Singapore")
    );

    /**
     * Returns the current date AND time on the server.
     *
     * This is the most frequently needed date/time tool. The agent calls
     * this whenever the user asks "what time is it", "what's today's date",
     * "what day of the week is it", etc.
     *
     * @return a human-readable string with current date, time, and day of week
     */
    @Tool(description = """
            Get the current date and time (server local time).
            Returns the full date, time, day of week, and ISO week number.
            Use this when the user asks about: current time, today's date,
            what day it is, current year/month/day, or 'what time is it now'.
            """)
    public String getCurrentDateTime() {
        // Capture the current moment from the system clock
        LocalDateTime now = LocalDateTime.now();

        // Extract useful components for the response
        String formatted = now.format(DISPLAY_FORMATTER);
        int weekOfYear  = now.getDayOfYear() / 7 + 1;      // approximate ISO week
        boolean isWeekend = now.getDayOfWeek() == DayOfWeek.SATURDAY
                         || now.getDayOfWeek() == DayOfWeek.SUNDAY;

        return String.format(
                "Current date and time: %s%n" +
                "ISO format: %s%n" +
                "Day of year: %d | Approximate week: %d%n" +
                "Is weekend: %s",
                formatted,
                now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                now.getDayOfYear(),
                weekOfYear,
                isWeekend ? "Yes ✓" : "No (weekday)"
        );
    }

    /**
     * Returns just the current date (no time component).
     *
     * @return current date as "Monday, 24 March 2026"
     */
    @Tool(description = """
            Get only the current date (no time). Returns the date with day name.
            Use this when the user only needs the date and not the time.
            """)
    public String getCurrentDate() {
        // LocalDate.now() is lighter than LocalDateTime.now() when time is not needed
        LocalDate today = LocalDate.now();

        // getDisplayName gives the full English name of the day (e.g., "Monday")
        String dayName = today.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

        return String.format("Today is %s, %s",
                dayName,
                today.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH)));
    }

    /**
     * Returns the day of the week for any given date in ISO format (YYYY-MM-DD).
     *
     * Example: getDayOfWeek("2026-01-01") → "Thursday, 01 January 2026"
     *
     * @param date the date in ISO 8601 format (YYYY-MM-DD), e.g., "2026-03-24"
     * @return full day name and formatted date, or an error message for invalid input
     */
    @Tool(description = """
            Find the day of the week for a specific date.
            The date parameter must be in ISO 8601 format: YYYY-MM-DD.
            Examples: "2026-03-24", "2025-12-25", "1969-07-20"
            Use this when the user asks "what day of the week was [date]"
            or "what day of the week is [date]".
            """)
    public String getDayOfWeek(String date) {
        try {
            // Parse the ISO date string into a LocalDate object
            LocalDate parsedDate = LocalDate.parse(date, ISO_DATE);

            // getDayOfWeek() returns a DayOfWeek enum (MONDAY, TUESDAY, etc.)
            String dayName = parsedDate.getDayOfWeek()
                    .getDisplayName(TextStyle.FULL, Locale.ENGLISH);

            // Compute how many days away from today (past = negative, future = positive)
            long daysFromToday = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), parsedDate);
            String relative;
            if (daysFromToday == 0) relative = " (today)";
            else if (daysFromToday == 1) relative = " (tomorrow)";
            else if (daysFromToday == -1) relative = " (yesterday)";
            else if (daysFromToday > 0) relative = String.format(" (%d days from now)", daysFromToday);
            else relative = String.format(" (%d days ago)", Math.abs(daysFromToday));

            return String.format("%s is a %s%s",
                    parsedDate.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH)),
                    dayName,
                    relative);

        } catch (DateTimeParseException e) {
            // The user (or LLM) passed an invalid date format
            return String.format(
                    "Error: '%s' is not a valid date. Please use ISO format: YYYY-MM-DD (e.g., 2026-03-24).",
                    date);
        }
    }

    /**
     * Returns the current time for a given city's timezone.
     *
     * @param city the name of the city (e.g., "Tokyo", "New York")
     * @return the current local time in that city's timezone
     */
    @Tool(description = """
            Get the current date and time in a specific city's timezone.
            Useful for answering "what time is it in [city] right now?"
            Supports major world cities including: São Paulo, Rio de Janeiro,
            New York, London, Paris, Tokyo, Sydney, Dubai, and more.
            """)
    public String getTimeInCity(String city) {
        // Look up the IANA timezone ID for the requested city
        String timezoneId = CITY_TIMEZONES.get(city);

        if (timezoneId == null) {
            // City not found — try a case-insensitive fallback search
            timezoneId = CITY_TIMEZONES.entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase(city))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);
        }

        if (timezoneId == null) {
            return String.format(
                    "Timezone for '%s' not found in our database. " +
                    "Known cities: %s",
                    city,
                    String.join(", ", CITY_TIMEZONES.keySet())
            );
        }

        // Convert the current UTC instant to the target timezone
        ZoneId zone = ZoneId.of(timezoneId);
        ZonedDateTime cityTime = ZonedDateTime.now(zone);

        return String.format(
                "Current time in %s (%s):%n%s%n(UTC offset: %s)",
                city,
                timezoneId,
                cityTime.format(DISPLAY_FORMATTER),
                cityTime.getOffset().toString()
        );
    }

    /**
     * Returns the timezone identifier for a given city.
     *
     * @param city the city name
     * @return the IANA timezone string (e.g., "America/Sao_Paulo")
     */
    @Tool(description = """
            Get the IANA timezone identifier for a city.
            Returns the timezone string like "America/Sao_Paulo" or "Asia/Tokyo".
            Use this when the user asks about the timezone of a city.
            """)
    public String getTimezone(String city) {
        // Case-sensitive lookup first
        String tz = CITY_TIMEZONES.get(city);

        if (tz == null) {
            // Case-insensitive fallback
            tz = CITY_TIMEZONES.entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase(city))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);
        }

        if (tz == null) {
            return String.format("Timezone for '%s' is not in our database.", city);
        }

        ZoneId zoneId = ZoneId.of(tz);
        ZonedDateTime now = ZonedDateTime.now(zoneId);

        return String.format(
                "Timezone for %s: %s (currently UTC%s)",
                city, tz, now.getOffset().toString()
        );
    }
}
