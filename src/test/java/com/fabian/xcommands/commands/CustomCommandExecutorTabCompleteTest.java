package com.fabian.xcommands.commands;

import com.fabian.xcommands.utils.TabCompleteProxy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Resolution of the tab-complete proxy target. The plugin reference is
 * unused on this path, so a null plugin is safe here (no server needed).
 */
class CustomCommandExecutorTabCompleteTest {

    private static CustomCommandExecutor executor(String name, List<String> aliases, List<String> actions) {
        return new CustomCommandExecutor(null, name, aliases, "", "", actions,
                "PAPER", "", "", true, 0, 0, 0);
    }

    @Test
    void autoDetectsForwardingAction() {
        CustomCommandExecutor co = executor("co", new ArrayList<>(),
                Arrays.asList("[CONSOLE] spt {args}"));
        TabCompleteProxy.Target target = co.resolveTabCompleteTarget();
        assertEquals("spt", target.getLabel());
    }

    @Test
    void explicitTargetWinsOverActions() {
        CustomCommandExecutor co = executor("co", new ArrayList<>(),
                Arrays.asList("[MESSAGE] hi"));
        co.setTabCompleteTarget("/StellarProtect:SPT");
        assertEquals("stellarprotect:spt", co.resolveTabCompleteTarget().getLabel());
    }

    @Test
    void noneDisablesMirroring() {
        CustomCommandExecutor co = executor("co", new ArrayList<>(),
                Arrays.asList("[CONSOLE] spt {args}"));
        co.setTabCompleteTarget("none");
        assertNull(co.resolveTabCompleteTarget());
    }

    @Test
    void selfTargetByNameIsRejected() {
        CustomCommandExecutor spt = executor("spt", new ArrayList<>(),
                Arrays.asList("[CONSOLE] spt {args}"));
        assertNull(spt.resolveTabCompleteTarget());
    }

    @Test
    void selfTargetByAliasIsRejected() {
        CustomCommandExecutor co = executor("co", Arrays.asList("cp"),
                Arrays.asList("[MESSAGE] hi"));
        co.setTabCompleteTarget("cp");
        assertNull(co.resolveTabCompleteTarget());
    }

    @Test
    void namespacedSelfTargetIsRejected() {
        CustomCommandExecutor co = executor("co", new ArrayList<>(),
                Arrays.asList("[MESSAGE] hi"));
        co.setTabCompleteTarget("otherplugin:co");
        assertNull(co.resolveTabCompleteTarget());
    }
}
