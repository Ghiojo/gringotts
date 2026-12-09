package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;
import org.gestern.gringotts.currency.GringottsCurrency;
import org.skysongdev.skysongitems.api.ItemTemplates;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Turns the {@code skysong-item} denominations of the config into denominations of the currency,
 * creating one item of each from its saved SkysongItems item to compare inventories against.
 */
public class SkysongDenominations {

    private final Logger logger;
    private final Function<ItemStack, String> defaultUnitName;

    /**
     * @param logger          where to report saved items that don't exist
     * @param defaultUnitName the unit name of an item whose entry sets none
     */
    public SkysongDenominations(Logger logger, Function<ItemStack, String> defaultUnitName) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.defaultUnitName = Objects.requireNonNull(defaultUnitName, "defaultUnitName");
    }

    /**
     * Adds the declared denominations to the currency. A saved item that doesn't exist is
     * reported and skipped. Must run on the server's main thread.
     *
     * @param currency      the currency to add them to
     * @param templates     SkysongItems' saved items
     * @param denominations the declared denominations
     * @return how many were added
     */
    public int addTo(GringottsCurrency currency, ItemTemplates templates, List<SkysongDenomination> denominations) {
        int added = 0;

        for (SkysongDenomination denomination : denominations) {
            Optional<ItemStack> item = templates.create(denomination.templateId());

            if (item.isEmpty()) {
                logger.severe("Currency denomination skysong-item '" + denomination.templateId()
                        + "' is not a saved SkysongItems item; skipping it. Check the id with /si loaditem.");
                continue;
            }

            ItemStack type = item.get();
            String unitName = denomination.unitName() != null
                    ? denomination.unitName()
                    : defaultUnitName.apply(type);
            String unitNamePlural = denomination.unitNamePlural() != null
                    ? denomination.unitNamePlural()
                    : unitName + "s";

            currency.addDenomination(type, denomination.value(), unitName, unitNamePlural);
            added++;
        }

        return added;
    }
}
