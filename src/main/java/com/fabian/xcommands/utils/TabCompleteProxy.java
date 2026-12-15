package com.fabian.xcommands.utils;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves tab-completion proxy targets for custom commands that forward
 * their arguments to another command.
 *
 * <p>Typical use: an alias such as {@code /co} whose only action is
 * {@code [CONSOLE] spt {args}} should show {@code /spt}'s subcommands when
 * the player tab-completes {@code /co}.
 *
 * <p>This class is intentionally free of Bukkit types so the parsing logic
 * can be exercised outside a running server.
 */
public final class TabCompleteProxy {

    private TabCompleteProxy() {
    }

    /**
     * A tab-completion target: the label of the command to ask for
     * completions, plus any static argument tokens that sit between that
     * label and {@code {args}} in the forwarding action
     * (e.g. {@code [CONSOLE] spt lookup {args}} -&gt; prefix {@code ["lookup"]}).
     */
    public static final class Target {
        private final String label;
        private final String[] prefixArgs;

        public Target(String label, String[] prefixArgs) {
            this.label = label;
            this.prefixArgs = prefixArgs != null ? prefixArgs.clone() : new String[0];
        }

        public String getLabel() {
            return label;
        }

        public String[] getPrefixArgs() {
            return prefixArgs.clone();
        }
    }

    // [CONSOLE]/[PLAYER] <label> [static tokens...] {args}
    // The tag is case-insensitive (ActionManager upper-cases it), the
    // {args} placeholder is matched literally (PlaceholderUtils replaces
    // only the lowercase form), and static tokens may not contain braces
    // so placeholders such as {0} never count as static prefix tokens.
    private static final Pattern PROXY_ACTION = Pattern.compile(
            "(?i:\\[(?:CONSOLE|PLAYER)\\])\\s*/?([A-Za-z0-9_:\\-]+)((?:\\s+[^\\s{}]+)*)\\s+\\{args\\}\\s*");

    /**
     * Normalizes a configured command label: trims whitespace, strips a
     * leading {@code /} and lower-cases it. Namespaces ({@code plugin:cmd})
     * are preserved. Returns an empty string for null/blank input.
     */
    public static String normalizeLabel(String raw) {
        if (raw == null) {
            return "";
        }
        String label = raw.trim();
        while (label.startsWith("/")) {
            label = label.substring(1).trim();
        }
        return label.toLowerCase(Locale.ROOT);
    }

    /**
     * Returns the label without any namespace prefix
     * ({@code stellarprotect:spt} -&gt; {@code spt}).
     */
    public static String bareLabel(String label) {
        if (label == null) {
            return "";
        }
        int colon = label.lastIndexOf(':');
        return colon >= 0 ? label.substring(colon + 1) : label;
    }

    /**
     * Auto-detects a proxy target from a command's actions. Only a single
     * {@code [CONSOLE]}/{@code [PLAYER]} action that ends with {@code {args}}
     * qualifies, mirroring how the command will actually execute: anything
     * more complex (multiple actions, {@code {0}} placeholders, trailing
     * static tokens after {@code {args}}) is left to the explicit
     * {@code tabcomplete:} setting.
     *
     * @return the detected target, or {@code null} if the actions do not
     *         form a simple forward
     */
    public static Target detect(List<String> actions) {
        if (actions == null || actions.size() != 1) {
            return null;
        }
        String action = actions.get(0);
        if (action == null) {
            return null;
        }
        Matcher matcher = PROXY_ACTION.matcher(action.trim());
        if (!matcher.matches()) {
            return null;
        }
        String label = normalizeLabel(matcher.group(1));
        if (label.isEmpty()) {
            return null;
        }
        String prefix = matcher.group(2) != null ? matcher.group(2).trim() : "";
        String[] prefixArgs = prefix.isEmpty() ? new String[0] : prefix.split("\\s+");
        return new Target(label, prefixArgs);
    }
}
