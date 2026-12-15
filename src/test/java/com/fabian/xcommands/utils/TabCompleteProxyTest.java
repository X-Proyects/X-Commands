package com.fabian.xcommands.utils;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TabCompleteProxyTest {

    private static List<String> actions(String... actions) {
        return Arrays.asList(actions);
    }

    @Test
    void detectsConsoleForward() {
        TabCompleteProxy.Target target = TabCompleteProxy.detect(actions("[CONSOLE] spt {args}"));
        assertEquals("spt", target.getLabel());
        assertArrayEquals(new String[0], target.getPrefixArgs());
    }

    @Test
    void detectsPlayerForwardWithSlashAndNamespace() {
        TabCompleteProxy.Target target = TabCompleteProxy.detect(actions("[PLAYER] /CoreProtect:co {args}"));
        assertEquals("coreprotect:co", target.getLabel());
    }

    @Test
    void detectsStaticPrefixTokens() {
        TabCompleteProxy.Target target = TabCompleteProxy.detect(actions("[CONSOLE] spt lookup {args}"));
        assertEquals("spt", target.getLabel());
        assertArrayEquals(new String[] { "lookup" }, target.getPrefixArgs());
    }

    @Test
    void tagIsCaseInsensitive() {
        TabCompleteProxy.Target target = TabCompleteProxy.detect(actions("[console] spt {args}"));
        assertEquals("spt", target.getLabel());
    }

    @Test
    void rejectsTrailingTokensAfterArgs() {
        assertNull(TabCompleteProxy.detect(actions("[CONSOLE] spt {args} extra")));
    }

    @Test
    void rejectsIndexedPlaceholders() {
        assertNull(TabCompleteProxy.detect(actions("[CONSOLE] spt {0}")));
    }

    @Test
    void rejectsMultipleActions() {
        assertNull(TabCompleteProxy.detect(actions("[CONSOLE] spt {args}", "[MESSAGE] hi")));
    }

    @Test
    void rejectsNonDispatchActions() {
        assertNull(TabCompleteProxy.detect(actions("[MESSAGE] hi")));
        assertNull(TabCompleteProxy.detect(actions("[CONSOLE] spt")));
    }

    @Test
    void rejectsPlaceholderLabels() {
        assertNull(TabCompleteProxy.detect(actions("[CONSOLE] %player% {args}")));
    }

    @Test
    void rejectsEmptyAndNull() {
        assertNull(TabCompleteProxy.detect(Collections.<String>emptyList()));
        assertNull(TabCompleteProxy.detect(null));
    }

    @Test
    void normalizesLabels() {
        assertEquals("spt", TabCompleteProxy.normalizeLabel(" /SPT "));
        assertEquals("stellarprotect:spt", TabCompleteProxy.normalizeLabel("/StellarProtect:SPT"));
        assertEquals("", TabCompleteProxy.normalizeLabel(null));
        assertEquals("", TabCompleteProxy.normalizeLabel("  "));
    }

    @Test
    void stripsNamespace() {
        assertEquals("spt", TabCompleteProxy.bareLabel("stellarprotect:spt"));
        assertEquals("spt", TabCompleteProxy.bareLabel("spt"));
    }
}
