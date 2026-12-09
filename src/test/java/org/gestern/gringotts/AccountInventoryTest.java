package org.gestern.gringotts;

import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Spending from an inventory: denominations first, then valued items, only as many as needed.
 * The currency has emeralds (1) and emerald blocks (9); diamonds are valued at 2.5 by the item valuation.
 */
class AccountInventoryTest {

    private static final String CONFIG = String.join("\n",
            "currency:",
            "  digits: 2",
            "  denominations:",
            "    - material: emerald",
            "      value: 1",
            "    - material: emerald_block",
            "      value: 9");

    private static final long DIAMOND = 250;

    private ServerMock server;
    private Inventory inventory;
    private AccountInventory account;

    @BeforeEach
    void setUp() throws InvalidConfigurationException {
        server = MockBukkit.mock();
        TestPlugin.install();

        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(CONFIG);
        Configuration.CONF.readConfig(config);
        Configuration.CONF.getCurrency().setItemValuation(item -> switch (item.getType()) {
            case DIAMOND -> DIAMOND;
            // a valued item that is also a denomination: the denomination value must win
            case EMERALD -> 500;
            default -> 0;
        });

        inventory = server.createInventory(null, 27);
        account = new AccountInventory(inventory);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private int count(Material material) {
        int total = 0;
        for (ItemStack stack : inventory.getContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    @Test
    void paysExactlyWithCoins() {
        inventory.addItem(new ItemStack(Material.EMERALD, 5));

        assertEquals(300, account.remove(300));
        assertEquals(2, count(Material.EMERALD));
    }

    @Test
    void coinsAreSpentBeforeValuedItems() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 4));
        inventory.setItem(1, new ItemStack(Material.EMERALD, 2));

        // 2 emeralds cover 200, one diamond covers the last 100 with 150 change
        assertEquals(450, account.remove(300));
        assertEquals(0, count(Material.EMERALD));
        assertEquals(3, count(Material.DIAMOND));
    }

    @Test
    void takesOnlyTheValuedItemsNeeded() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 64));

        assertEquals(500, account.remove(500));
        assertEquals(62, count(Material.DIAMOND));
    }

    @Test
    void overshootIsLessThanOneItem() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 64));

        long removed = account.remove(100);

        assertEquals(DIAMOND, removed);
        assertEquals(63, count(Material.DIAMOND));
    }

    @Test
    void takesValuedItemsAcrossSlots() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 1));
        inventory.setItem(5, new ItemStack(Material.DIAMOND, 10));

        assertEquals(750, account.remove(700));
        assertEquals(8, count(Material.DIAMOND));
    }

    @Test
    void denominationsAreNotSpentAtTheirTagValue() {
        inventory.addItem(new ItemStack(Material.EMERALD, 2));

        assertEquals(200, account.remove(300));
        assertEquals(0, count(Material.EMERALD));
    }

    @Test
    void notEnoughValueRemovesEverythingValued() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 2));
        inventory.setItem(1, new ItemStack(Material.DIRT, 10));

        assertEquals(500, account.remove(10_000));
        assertEquals(0, count(Material.DIAMOND));
        assertEquals(10, count(Material.DIRT));
    }

    @Test
    void shulkerBoxesAreNotTakenWhole() {
        ItemStack box = new ItemStack(Material.SHULKER_BOX);
        BlockStateMeta meta = (BlockStateMeta) box.getItemMeta();
        ShulkerBox state = (ShulkerBox) meta.getBlockState();
        state.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
        meta.setBlockState(state);
        box.setItemMeta(meta);
        inventory.setItem(0, box);

        assertEquals(0, account.remove(100));
        assertNotNull(inventory.getItem(0));
        assertEquals(Material.SHULKER_BOX, inventory.getItem(0).getType());
    }

    @Test
    void balanceCountsCoinsAndValuedItems() {
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 2));
        inventory.setItem(1, new ItemStack(Material.EMERALD_BLOCK, 1));

        assertEquals(2 * DIAMOND + 900, account.balance());
    }
}
