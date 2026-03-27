package dev.kingmihailp.muteplugin;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeParser {

    // "mo" must be checked before "m" — regex alternation is left-to-right so order matters
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d+)(y|mo|w|d|h|m|s)");

    private TimeParser() {}

    /**
     * Parses a time string like "1y2mo3w4d5h6m7s" into milliseconds.
     * Returns -1 for permanent ("perm" / "permanent" / "forever" / "0").
     *
     * @throws IllegalArgumentException if the string contains no valid time units
     */
    public static long parse(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Empty time string");
        }

        String lower = input.toLowerCase();
        if (lower.equals("perm") || lower.equals("permanent") || lower.equals("forever")) {
            return -1;
        }

        Matcher matcher = TIME_PATTERN.matcher(lower);
        long totalMillis = 0;
        boolean found = false;

        while (matcher.find()) {
            found = true;
            long value = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2);

            totalMillis += switch (unit) {
                case "y"  -> value * 365L * 24 * 60 * 60 * 1000;
                case "mo" -> value * 30L  * 24 * 60 * 60 * 1000;
                case "w"  -> value * 7L   * 24 * 60 * 60 * 1000;
                case "d"  -> value        * 24 * 60 * 60 * 1000;
                case "h"  -> value              * 60 * 60 * 1000;
                case "m"  -> value                   * 60 * 1000;
                case "s"  -> value                        * 1000;
                default   -> 0L;
            };
        }

        if (!found) {
            throw new IllegalArgumentException("No valid time unit found in: " + input);
        }

        return totalMillis;
    }

    /**
     * Formats a duration in milliseconds to a human-readable string,
     * e.g. "1г. 2д. 3ч. 30м. 5с."
     */
    public static String format(long millis) {
        if (millis <= 0) return "0с.";

        long totalSeconds = millis / 1000;

        long seconds = totalSeconds % 60;
        long minutes = (totalSeconds / 60) % 60;
        long hours   = (totalSeconds / 3600) % 24;
        long days    = (totalSeconds / 86400) % 365;
        long years   = totalSeconds / (86400L * 365);

        StringBuilder sb = new StringBuilder();
        if (years   > 0) sb.append(years).append("г. ");
        if (days    > 0) sb.append(days).append("д. ");
        if (hours   > 0) sb.append(hours).append("ч. ");
        if (minutes > 0) sb.append(minutes).append("м. ");
        if (seconds > 0) sb.append(seconds).append("с.");

        return sb.toString().trim();
    }
}
