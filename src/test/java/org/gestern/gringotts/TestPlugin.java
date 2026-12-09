package org.gestern.gringotts;

import java.util.logging.Logger;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Stands in for the Gringotts plugin instance in unit tests, so code that reads
 * {@link Configuration#CONF} can run without starting the plugin and its database.
 */
public final class TestPlugin {

    private TestPlugin() {
    }

    /**
     * Sets {@link Gringotts#instance} to a mock with a working logger, once per test JVM.
     */
    public static void install() {
        if (Gringotts.instance == null) {
            Gringotts plugin = mock(Gringotts.class);
            when(plugin.getLogger()).thenReturn(Logger.getLogger("Gringotts-test"));
            Gringotts.instance = plugin;
        }
    }
}
