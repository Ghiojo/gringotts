package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.TagType;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Values an item by a SkysongItems number tag, such as {@code au_value}, read through the
 * SkysongItems API. The tag holds the value of one item in currency units; a float tag and an
 * int tag both work. Missing, negative and non-finite values count as 0.
 *
 * <p>The SkysongItems API reads items on the server's main thread only; Gringotts reads balances
 * there already.
 */
public final class SkysongTagValuation implements ItemValuation {

    private final ItemTags tags;
    private final String tagId;
    private final int unit;

    /**
     * @param tags  the SkysongItems tag API
     * @param tagId the id of the tag holding an item's value, as {@code /si tag set} takes it
     * @param unit  cents per currency unit, see {@link org.gestern.gringotts.currency.GringottsCurrency#getUnit()}
     */
    public SkysongTagValuation(ItemTags tags, String tagId, int unit) {
        this.tags = Objects.requireNonNull(tags, "tags");
        this.tagId = Objects.requireNonNull(tagId, "tagId");
        if (unit <= 0) {
            throw new IllegalArgumentException("unit must be positive: " + unit);
        }
        this.unit = unit;
    }

    @Override
    public long valueOf(ItemStack item) {
        double value = readTag(item);

        if (!Double.isFinite(value) || value <= 0) {
            return 0;
        }

        return Math.round(value * unit);
    }

    private double readTag(ItemStack item) {
        Optional<TagType> type = tags.type(tagId);

        if (type.isEmpty()) {
            return 0;
        }

        switch (type.get()) {
            case FLOAT: {
                Optional<Float> value = tags.getFloat(item, tagId);
                return value.isPresent() ? value.get() : 0;
            }
            case INT: {
                OptionalInt value = tags.getInt(item, tagId);
                return value.isPresent() ? value.getAsInt() : 0;
            }
            default:
                return 0;
        }
    }
}
