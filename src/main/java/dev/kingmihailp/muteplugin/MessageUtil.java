package dev.kingmihailp.muteplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MessageUtil {

    // Matches &#RRGGBB hex color codes
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private MessageUtil() {}

    /**
     * Converts a string with {@code &#RRGGBB} hex codes and {@code &X} legacy codes
     * into an Adventure {@link Component}.
     *
     * <p>Example: {@code "&#FF5500Hello &aWorld"} → orange "Hello" + green "World"
     */
    public static Component colorize(String text) {
        if (text == null || text.isEmpty()) return Component.empty();

        // Convert &#RRGGBB → §x§R§R§G§G§B§B (Minecraft legacy hex format)
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("\u00A7x");
            for (char c : hex.toCharArray()) {
                replacement.append('\u00A7').append(c);
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(buffer);

        // Convert & codes → § codes
        String result = buffer.toString().replace('&', '\u00A7');

        return LEGACY.deserialize(result);
    }
}
