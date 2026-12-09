package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;

/**
 * Gives a value to items that are not denominations of the currency, such as items carrying
 * a value tag. The currency asks it only for items that no denomination matches.
 */
@FunctionalInterface
public interface ItemValuation {

    /**
     * Value of a single item, in cents of the currency.
     *
     * @param item the item; only its type and data matter, its amount is ignored
     * @return the value of one such item, 0 when it has none
     */
    long valueOf(ItemStack item);
}
