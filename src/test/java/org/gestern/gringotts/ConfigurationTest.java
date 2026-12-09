package org.gestern.gringotts;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.gestern.gringotts.skysong.SkysongDenomination;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfigurationTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        TestPlugin.install();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static void read(String... lines) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(String.join("\n", lines));
        Configuration.CONF.readConfig(config);
    }

    @Test
    void valueTagDefaultsToAuValue() {
        assertEquals("au_value", Configuration.parseSkysongValueTag(null));
        assertEquals("au_value", Configuration.parseSkysongValueTag("  "));
    }

    @Test
    void valueTagIsTrimmedAndLowercased() {
        assertEquals("gold_value", Configuration.parseSkysongValueTag(" Gold_Value "));
    }

    @Test
    void valueTagIsReadFromTheSkysongSection() throws InvalidConfigurationException {
        read("currency:",
                "  denominations:",
                "    - material: emerald",
                "      value: 1",
                "skysong:",
                "  value-tag: gold_value");

        assertEquals("gold_value", Configuration.CONF.skysongValueTag);
    }

    @Test
    void skysongItemEntriesAreDeclaredBesideMaterialEntries() throws InvalidConfigurationException {
        read("currency:",
                "  digits: 1",
                "  denominations:",
                "    - skysong-item: coins/copper",
                "      value: 0.1",
                "    - material: emerald",
                "      value: 1",
                "    - skysong-item: coins/gold",
                "      value: 10",
                "      unit-name: Crown",
                "      unit-name-plural: Crowns");

        assertEquals(List.of(
                        new SkysongDenomination("coins/copper", 0.1, null, null),
                        new SkysongDenomination("coins/gold", 10, "Crown", "Crowns")),
                Configuration.CONF.getSkysongDenominations());
        assertEquals(1, Configuration.CONF.getCurrency().getDenominations().size());
    }

    @Test
    void reloadingReplacesTheDeclaredItems() throws InvalidConfigurationException {
        read("currency:",
                "  denominations:",
                "    - skysong-item: coins/gold",
                "      value: 10");
        read("currency:",
                "  denominations:",
                "    - skysong-item: coins/silver",
                "      value: 1");

        assertEquals(List.of(new SkysongDenomination("coins/silver", 1, null, null)),
                Configuration.CONF.getSkysongDenominations());
    }

    @Test
    void entryWithBothMaterialAndSkysongItemIsRefused() {
        assertThrows(GringottsConfigurationException.class, () -> read("currency:",
                "  denominations:",
                "    - skysong-item: coins/gold",
                "      material: gold_ingot",
                "      value: 10"));
    }
}
