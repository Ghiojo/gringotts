package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;

/**
 * Gives no item any value. Used until the SkysongItems API is available.
 */
public final class NoItemValuation implements ItemValuation {

    /**
     * The shared instance.
     */
    public static final NoItemValuation INSTANCE = new NoItemValuation();

    private NoItemValuation() {
    }

    @Override
    public long valueOf(ItemStack item) {
        return 0;
    }
}
