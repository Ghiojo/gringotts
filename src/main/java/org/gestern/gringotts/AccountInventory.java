package org.gestern.gringotts;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.gestern.gringotts.currency.Denomination;
import org.gestern.gringotts.currency.GringottsCurrency;

import java.util.List;
import java.util.ListIterator;
import java.util.Map;

/**
 * Account inventories define operations that can be used on all inventories belonging to an account.
 *
 * @author jast
 */
public class AccountInventory {
    private final Inventory inventory;

    public AccountInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    /**
     * Current balance of this inventory in cents (or rather atomic currency units).
     *
     * @return current balance of this inventory in cents
     */
    public long balance() {
        GringottsCurrency cur = Configuration.CONF.getCurrency();
        long count = 0;

        for (ItemStack stack : inventory) {
            count += cur.getValue(stack);
        }

        return count;
    }

    /**
     * Add items to this inventory corresponding to given value.
     * If the amount is larger than available space, the space is filled and the actually
     * added amount returned.
     *
     * @param value value to add to this inventory
     * @return amount actually added
     */
    public long add(long value) {
        long remaining = value;

        // try denominations from largest to smallest
        for (Denomination denomination : Configuration.CONF.getCurrency().getDenominations()) {
            if (denomination.getValue() <= remaining && denomination.getValue() > 0) {
                ItemStack stack = new ItemStack(denomination.getKey().type);
                int stackSize = stack.getMaxStackSize();
                long denItemCount = remaining / denomination.getValue();

                // add stacks in this denomination until stuff is returned
                while (denItemCount > 0) {
                    int remainderStackSize = denItemCount > stackSize ? stackSize : (int) denItemCount;
                    stack.setAmount(remainderStackSize);

                    int returned = 0;
                    for (ItemStack leftover : inventory.addItem(stack).values()) {
                        returned += leftover.getAmount();
                    }

                    // reduce remaining amount by whatever was deposited
                    long added = (long) remainderStackSize - returned;

                    denItemCount -= added;
                    remaining -= added * denomination.getValue();

                    // no more space for this denomination
                    if (returned > 0) {
                        break;
                    }
                }
            }
        }

        return value - remaining;
    }

    /**
     * Remove items from this inventory corresponding to given value.
     *
     * @param value amount to remove
     * @return value actually removed
     */
    public long remove(long value) {

        // avoid dealing with negatives
        if (value <= 0) {
            return 0;
        }

        GringottsCurrency cur = Configuration.CONF.getCurrency();
        long remaining = value;

        // try denominations from smallest to largest
        List<Denomination> denominations = cur.getDenominations();
        for (ListIterator<Denomination> it = denominations.listIterator(denominations.size()); it.hasPrevious() && remaining > 0; ) {
            Denomination denomination = it.previous();
            ItemStack stack = new ItemStack(denomination.getKey().type);
            int stackSize = stack.getMaxStackSize();

            // take 1 more than necessary if it doesn't round. add the extra later
            long denItemCount = (long) Math.ceil((double) remaining / denomination.getValue());

            // remove stacks in this denomination until stuff is returned or we are done
            while (denItemCount > 0 && remaining > 0) {
                int remainderStackSize = denItemCount > stackSize ? stackSize : (int) denItemCount;
                stack.setAmount(remainderStackSize);

                int returned = 0;
                for (ItemStack leftover : inventory.removeItem(stack).values()) {
                    returned += leftover.getAmount();
                }

                long removed = (long) remainderStackSize - returned;
                denItemCount -= removed;
                // subtract the *value* removed (do NOT clamp here)
                remaining -= removed * denomination.getValue();

                Bukkit.getLogger().info("[Gringotts-debug] denom remove: denomValue=" + denomination.getValue()
                        + " attempted=" + remainderStackSize + " removed=" + removed
                        + " newRemaining=" + remaining);

                // stuff was returned, no more items of this type to take
                if (returned > 0) {
                    break;
                }
            }
        }

        // New Tag logic: remove tagged currency items across slots
        for (int i = 0; i < inventory.getSize() && remaining > 0; i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot == null) continue;

            long beforeStackValue = cur.getValue(slot); // total value of this stack before removal
            int beforeAmount = slot.getAmount();
            if (beforeStackValue <= 0 || beforeAmount <= 0) continue;

            // Decide how many items to try removing from this slot.
            // We try the minimum between what's needed (in items) and what's available.
            // Compute per-item needed as ceil(remaining / perItemValue) is unsafe here,
            // so we just try to remove up to the whole stack if needed; the delta will tell us what actually left.
            int tryRemove = beforeAmount; // try to remove the whole stack if needed
            // optionally limit tryRemove if you want less aggressive behavior:
            // long approxPerItem = Math.max(1, beforeStackValue / beforeAmount);
            // long itemsNeeded = (long) Math.ceil((double) Math.abs(remaining) / approxPerItem);
            // tryRemove = (int) Math.min(beforeAmount, itemsNeeded);

            ItemStack toRemove = slot.clone();
            toRemove.setAmount(tryRemove);

            // Perform removal - inventory.removeItem returns leftovers that couldn't be removed
            Map<Integer, ItemStack> leftovers = inventory.removeItem(toRemove);

            // Re-fetch the same slot (index may now hold a different item or be empty)
            ItemStack afterSlot = inventory.getItem(i);
            long afterStackValue = (afterSlot == null) ? 0L : cur.getValue(afterSlot);

            // The actual value removed is the difference between before and after stack totals
            long removedValue = beforeStackValue - afterStackValue;

            // Defensive: if removedValue == 0 but leftovers indicate something, compute by item counts
            if (removedValue == 0 && leftovers != null && !leftovers.isEmpty()) {
                // compute how many items were actually removed (tryRemove - sum(leftovers amounts))
                int leftoverCount = 0;
                for (ItemStack l : leftovers.values()) {
                    if (l != null) leftoverCount += l.getAmount();
                }
                int actuallyRemovedCount = tryRemove - leftoverCount;
                if (actuallyRemovedCount > 0 && beforeAmount > 0) {
                    long perItem = beforeStackValue / beforeAmount;
                    removedValue = (long) actuallyRemovedCount * perItem;
                }
            }

            if (removedValue > 0) {
                remaining -= removedValue;
                Bukkit.getLogger().info("[Gringotts-debug] tag remove: beforeStackValue=" + beforeStackValue
                        + " afterStackValue=" + afterStackValue
                        + " removedValue=" + removedValue
                        + " newRemaining=" + remaining + " slotIndex=" + i);
            } else {
                // nothing removed from this slot
                Bukkit.getLogger().info("[Gringotts-debug] tag remove: nothing removed at slotIndex=" + i
                        + " beforeValue=" + beforeStackValue + " tryRemove=" + tryRemove);
            }

            // If slot is empty after removal, clear it to keep inventory consistent
            afterSlot = inventory.getItem(i);
            if (afterSlot == null || afterSlot.getAmount() <= 0) {
                inventory.clear(i);
            }
        }

        long removedValue = value - remaining;
        Bukkit.getLogger().info("[Gringotts-debug] remove finished: requested=" + value
                + " removedValue=" + removedValue + " remaining=" + remaining);

        return removedValue; // value - remaining
    }
}
