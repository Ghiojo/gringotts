package org.gestern.gringotts.skysong;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.gestern.gringotts.currency.Denomination;
import org.gestern.gringotts.currency.GringottsCurrency;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongitems.api.ItemTemplates;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SkysongDenominationsTest {

    private final List<LogRecord> logged = new ArrayList<>();
    private ItemTemplates templates;
    private GringottsCurrency currency;
    private SkysongDenominations denominations;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();

        Logger logger = Logger.getLogger("SkysongDenominationsTest");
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

        templates = mock(ItemTemplates.class);
        currency = new GringottsCurrency("Coin", "Coins", 1, false);
        denominations = new SkysongDenominations(logger, item -> item.getType().name().toLowerCase());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemStack coin(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void savedItemsBecomeDenominationsWithTheirValues() {
        ItemStack copper = coin(Material.COPPER_INGOT, "Copper coin");
        ItemStack silver = coin(Material.IRON_INGOT, "Silver coin");
        ItemStack gold = coin(Material.GOLD_INGOT, "Gold coin");
        when(templates.create("coins/copper")).thenReturn(Optional.of(copper));
        when(templates.create("coins/silver")).thenReturn(Optional.of(silver));
        when(templates.create("coins/gold")).thenReturn(Optional.of(gold));

        int added = denominations.addTo(currency, templates, List.of(
                new SkysongDenomination("coins/copper", 0.1, null, null),
                new SkysongDenomination("coins/silver", 1, null, null),
                new SkysongDenomination("coins/gold", 10, null, null)));

        assertEquals(3, added);
        assertEquals(100, currency.getValue(gold));
        assertEquals(10, currency.getValue(silver));
        assertEquals(1, currency.getValue(copper));
    }

    @Test
    void onlyAnExactCopyOfTheSavedItemMatches() {
        ItemStack gold = coin(Material.GOLD_INGOT, "Gold coin");
        when(templates.create("coins/gold")).thenReturn(Optional.of(gold));
        denominations.addTo(currency, templates, List.of(new SkysongDenomination("coins/gold", 10, null, null)));

        assertEquals(0, currency.getValue(coin(Material.GOLD_INGOT, "Edited coin")));
        assertEquals(0, currency.getValue(new ItemStack(Material.GOLD_INGOT)));
    }

    @Test
    void unknownSavedItemIsSkippedWithAnError() {
        when(templates.create("coins/missing")).thenReturn(Optional.empty());
        when(templates.create("coins/gold")).thenReturn(Optional.of(coin(Material.GOLD_INGOT, "Gold coin")));

        int added = denominations.addTo(currency, templates, List.of(
                new SkysongDenomination("coins/missing", 1, null, null),
                new SkysongDenomination("coins/gold", 10, null, null)));

        assertEquals(1, added);
        assertEquals(1, currency.getDenominations().size());
        assertEquals(1, logged.size());
        assertEquals(Level.SEVERE, logged.get(0).getLevel());
        assertTrue(logged.get(0).getMessage().contains("coins/missing"));
    }

    @Test
    void unitNamesComeFromTheEntryOrTheItem() {
        when(templates.create("a")).thenReturn(Optional.of(new ItemStack(Material.GOLD_INGOT)));
        when(templates.create("b")).thenReturn(Optional.of(new ItemStack(Material.IRON_INGOT)));

        denominations.addTo(currency, templates, List.of(
                new SkysongDenomination("a", 10, "Crown", "Crowns"),
                new SkysongDenomination("b", 1, null, null)));

        Denomination crown = currency.getDenominations().get(0);
        Denomination derived = currency.getDenominations().get(1);
        assertTrue(crown.getUnitName().startsWith("Crown"));
        assertTrue(crown.getUnitNamePlural().startsWith("Crowns"));
        assertTrue(derived.getUnitName().startsWith("iron_ingot"));
        assertTrue(derived.getUnitNamePlural().startsWith("iron_ingots"));
    }
}
