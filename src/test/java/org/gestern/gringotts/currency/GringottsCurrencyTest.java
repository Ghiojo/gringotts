package org.gestern.gringotts.currency;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that the test setup (JUnit 5 and MockBukkit on Paper 1.21.11) works,
 * with the currency arithmetic that does not depend on plugin configuration.
 */
class GringottsCurrencyTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void centValueUsesConfiguredDigits() {
        GringottsCurrency currency = new GringottsCurrency("Coin", "Coins", 2, false);

        assertEquals(100, currency.getUnit());
        assertEquals(1050, currency.getCentValue(10.5));
        assertEquals(0.1, currency.getDisplayValue(10));
    }

    @Test
    void denominationsAreSortedByDescendingValue() {
        GringottsCurrency currency = new GringottsCurrency("Coin", "Coins", 1, false);

        currency.addDenomination(new ItemStack(Material.GOLD_NUGGET), 0.1, "Copper", "Copper");
        currency.addDenomination(new ItemStack(Material.GOLD_BLOCK), 10, "Gold", "Gold");
        currency.addDenomination(new ItemStack(Material.GOLD_INGOT), 1, "Silver", "Silver");

        assertEquals(100, currency.getDenominations().get(0).getValue());
        assertEquals(10, currency.getDenominations().get(1).getValue());
        assertEquals(1, currency.getDenominations().get(2).getValue());
    }
}
