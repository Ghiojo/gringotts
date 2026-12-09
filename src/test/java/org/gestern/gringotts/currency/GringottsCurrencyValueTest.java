package org.gestern.gringotts.currency;

import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.gestern.gringotts.TestPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Value of stacks made of denominations, of items the item valuation values, and of both.
 */
class GringottsCurrencyValueTest {

    /**
     * Values diamonds at 2.5 currency units each, in cents of a 2-digit currency.
     */
    private static final long DIAMOND_CENTS = 250;

    private GringottsCurrency currency;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        TestPlugin.install();

        currency = new GringottsCurrency("Coin", "Coins", 2, false);
        currency.addDenomination(new ItemStack(Material.EMERALD), 1, "Emerald", "Emeralds");
        currency.setItemValuation(item -> item.getType() == Material.DIAMOND
                || item.getType() == Material.EMERALD ? DIAMOND_CENTS : 0);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void denominationValueWinsOverItemValuation() {
        assertEquals(300, currency.getValue(new ItemStack(Material.EMERALD, 3)));
    }

    @Test
    void valuedItemsCountPerItem() {
        assertEquals(4 * DIAMOND_CENTS, currency.getValue(new ItemStack(Material.DIAMOND, 4)));
    }

    @Test
    void itemsWithoutValueCountAsZero() {
        assertEquals(0, currency.getValue(new ItemStack(Material.DIRT, 64)));
        assertEquals(0, currency.getValue(null));
    }

    @Test
    void withoutValuationOnlyDenominationsCount() {
        currency.setItemValuation(null);

        assertEquals(0, currency.getValue(new ItemStack(Material.DIAMOND, 4)));
        assertEquals(100, currency.getValue(new ItemStack(Material.EMERALD)));
    }

    @Test
    void valuedItemsInShulkerBoxesCount() {
        ItemStack box = new ItemStack(Material.SHULKER_BOX);
        BlockStateMeta meta = (BlockStateMeta) box.getItemMeta();
        ShulkerBox state = (ShulkerBox) meta.getBlockState();
        state.getInventory().addItem(new ItemStack(Material.DIAMOND, 2), new ItemStack(Material.EMERALD, 5));
        meta.setBlockState(state);
        box.setItemMeta(meta);

        assertEquals(2 * DIAMOND_CENTS + 500, currency.getValue(box));
    }
}
