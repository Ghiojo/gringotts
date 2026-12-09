package org.gestern.gringotts.skysong;

import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.OnTransform;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.event.SkysongItemsRegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SkysongTagRegistrarTest {

    private Plugin plugin;
    private SkysongItemsRegisterEvent.Registrar registrar;
    private Logger logger;
    private final List<LogRecord> logged = new ArrayList<>();

    @BeforeEach
    void setUp() {
        plugin = mock(Plugin.class);
        registrar = mock(SkysongItemsRegisterEvent.Registrar.class);

        logger = Logger.getLogger("SkysongTagRegistrarTest");
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                logged.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
    }

    @Test
    void registersValueTagAsFloatKeptOnTransform() {
        when(registrar.registerTag(plugin, "au_value", TagType.FLOAT, OnTransform.KEEP)).thenReturn(true);

        new SkysongTagRegistrar(plugin, logger, () -> "au_value").onRegister(new SkysongItemsRegisterEvent(registrar));

        verify(registrar).registerTag(plugin, "au_value", TagType.FLOAT, OnTransform.KEEP);
        assertTrue(logged.isEmpty());
    }

    @Test
    void registersAgainOnEveryFire() {
        when(registrar.registerTag(any(), any(), any(), any())).thenReturn(true);
        SkysongTagRegistrar tagRegistrar = new SkysongTagRegistrar(plugin, logger, () -> "au_value");

        tagRegistrar.onRegister(new SkysongItemsRegisterEvent(registrar));
        tagRegistrar.onRegister(new SkysongItemsRegisterEvent(registrar));

        verify(registrar, times(2)).registerTag(plugin, "au_value", TagType.FLOAT, OnTransform.KEEP);
    }

    @Test
    void usesTheConfiguredTagId() {
        when(registrar.registerTag(any(), any(), any(), any())).thenReturn(true);

        new SkysongTagRegistrar(plugin, logger, () -> "gold_value").onRegister(new SkysongItemsRegisterEvent(registrar));

        verify(registrar).registerTag(plugin, "gold_value", TagType.FLOAT, OnTransform.KEEP);
    }

    @Test
    void refusedRegistrationLogsAWarningAndContinues() {
        when(registrar.registerTag(any(), any(), any(), any())).thenReturn(false);

        new SkysongTagRegistrar(plugin, logger, () -> "au_value").onRegister(new SkysongItemsRegisterEvent(registrar));

        assertEquals(1, logged.size());
        assertEquals(Level.WARNING, logged.get(0).getLevel());
        assertTrue(logged.get(0).getMessage().contains("au_value"));
    }
}
