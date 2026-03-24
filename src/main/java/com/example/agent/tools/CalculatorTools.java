package com.example.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                      CALCULATOR TOOLS                               ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Provides arithmetic operation tools for the AI agent.
 *
 * By splitting each operation into its own method, we allow the LLM to:
 *   - Understand exactly what each tool does from its description
 *   - Choose the right tool for the operation
 *   - Chain multiple tool calls for complex expressions
 *     (e.g., "(3 + 5) * 2" → add(3,5) → multiply(8,2))
 *
 * Design Note on Types:
 * ─────────────────────
 * We use {@code double} for all parameters. Spring AI generates a JSON
 * schema with "number" type for doubles, which the LLM correctly uses
 * for both integer and decimal values.
 *
 * All methods return {@code String} for clarity in the conversation —
 * returning a plain double would work too, but a formatted string makes
 * the tool result more readable in the chat context.
 */
@Component
public class CalculatorTools {

    /**
     * Adds two numbers together.
     *
     * @param a the first operand
     * @param b the second operand
     * @return formatted result string
     */
    @Tool(description = """
            Add two numbers together. Returns the sum of a + b.
            Use this for any addition operation.
            Examples: add(5, 3) = 8, add(10.5, 2.3) = 12.8
            """)
    public String add(double a, double b) {
        // Perform the addition and format the result clearly
        double result = a + b;
        return formatResult(a, "+", b, result);
    }

    /**
     * Subtracts b from a.
     *
     * @param a the minuend (number to subtract from)
     * @param b the subtrahend (number being subtracted)
     * @return formatted result string
     */
    @Tool(description = """
            Subtract b from a. Returns the result of a - b.
            Use this for any subtraction operation.
            Examples: subtract(10, 3) = 7, subtract(5.5, 2.2) = 3.3
            """)
    public String subtract(double a, double b) {
        double result = a - b;
        return formatResult(a, "-", b, result);
    }

    /**
     * Multiplies two numbers.
     *
     * @param a the first factor
     * @param b the second factor
     * @return formatted result string
     */
    @Tool(description = """
            Multiply two numbers together. Returns the product of a * b.
            Use this for any multiplication operation.
            Examples: multiply(4, 5) = 20, multiply(2.5, 4) = 10.0
            """)
    public String multiply(double a, double b) {
        double result = a * b;
        return formatResult(a, "×", b, result);
    }

    /**
     * Divides a by b with safe division-by-zero handling.
     *
     * @param a the dividend (number to be divided)
     * @param b the divisor (number to divide by) — must not be 0
     * @return formatted result string or error message
     */
    @Tool(description = """
            Divide a by b. Returns the result of a ÷ b.
            IMPORTANT: b must not be 0 (division by zero is undefined).
            Examples: divide(10, 2) = 5, divide(7, 2) = 3.5
            """)
    public String divide(double a, double b) {
        // Guard clause: division by zero is mathematically undefined
        if (b == 0) {
            return "Error: Division by zero is undefined. Please provide a non-zero divisor.";
        }
        double result = a / b;
        return formatResult(a, "÷", b, result);
    }

    /**
     * Raises a base number to an integer power.
     *
     * @param base     the base number
     * @param exponent the exponent (power to raise to)
     * @return formatted result string
     */
    @Tool(description = """
            Raise a base number to a given power (exponentiation).
            Returns base^exponent.
            Examples: power(2, 10) = 1024, power(3, 3) = 27, power(9, 0.5) = 3.0
            """)
    public String power(double base, double exponent) {
        // Math.pow handles integer and decimal exponents
        double result = Math.pow(base, exponent);

        // Check for special cases (NaN, Infinity) that indicate invalid input
        if (Double.isNaN(result)) {
            return String.format("Error: %s^%s is not a real number (e.g., negative base with fractional exponent).",
                    formatNum(base), formatNum(exponent));
        }
        if (Double.isInfinite(result)) {
            return String.format("Result of %s^%s is Infinity (overflow).", formatNum(base), formatNum(exponent));
        }

        return String.format("%s ^ %s = %s", formatNum(base), formatNum(exponent), formatNum(result));
    }

    /**
     * Computes the square root of a non-negative number.
     *
     * @param number the non-negative number
     * @return formatted result string
     */
    @Tool(description = """
            Calculate the square root of a non-negative number.
            Returns √number.
            Examples: squareRoot(16) = 4.0, squareRoot(2) ≈ 1.4142
            """)
    public String squareRoot(double number) {
        // Square root of negative numbers is not real
        if (number < 0) {
            return String.format("Error: Square root of a negative number (%s) is not defined in real numbers.",
                    formatNum(number));
        }
        double result = Math.sqrt(number);
        return String.format("√%s = %s", formatNum(number), formatNum(result));
    }

    /**
     * Computes the modulo (remainder) of a divided by b.
     *
     * @param a the dividend
     * @param b the divisor (must not be 0)
     * @return formatted result string
     */
    @Tool(description = """
            Calculate the remainder of a divided by b (modulo operation).
            Returns a mod b (a % b).
            Examples: modulo(10, 3) = 1, modulo(7, 2) = 1
            """)
    public String modulo(double a, double b) {
        if (b == 0) {
            return "Error: Modulo by zero is undefined.";
        }
        double result = a % b;
        return String.format("%s mod %s = %s", formatNum(a), formatNum(b), formatNum(result));
    }

    // ─── Private Helpers ────────────────────────────────────────────────

    /**
     * Formats a binary operation result as a readable equation.
     * Shows integer format when there is no fractional part (e.g., "5" not "5.0").
     */
    private String formatResult(double a, String op, double b, double result) {
        return String.format("%s %s %s = %s", formatNum(a), op, formatNum(b), formatNum(result));
    }

    /**
     * Formats a double for display: omits trailing ".0" for whole numbers.
     * E.g.: 5.0 → "5", 3.14 → "3.14"
     */
    private String formatNum(double n) {
        // If the number has no fractional part, display as integer for cleanliness
        if (n == Math.floor(n) && !Double.isInfinite(n) && Math.abs(n) < 1e15) {
            return String.valueOf((long) n);
        }
        // Round to 6 significant digits to avoid floating-point noise
        return String.format("%.6g", n).replaceAll("\\.?0+$", "");
    }
}
