package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.TagType;

import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SkysongTagValuationTest {

    private static final String TAG = "au_value";

    private ItemTags tags;
    private ItemStack item;

    @BeforeEach
    void setUp() {
        tags = mock(ItemTags.class);
        item = mock(ItemStack.class);
    }

    private SkysongTagValuation valuation(int unit) {
        return new SkysongTagValuation(tags, TAG, unit);
    }

    private void floatTag(float value) {
        when(tags.type(TAG)).thenReturn(Optional.of(TagType.FLOAT));
        when(tags.getFloat(item, TAG)).thenReturn(Optional.of(value));
    }

    @Test
    void floatTagIsConvertedToCents() {
        floatTag(2.5f);

        assertEquals(250, valuation(100).valueOf(item));
    }

    @Test
    void intTagIsConvertedToCents() {
        when(tags.type(TAG)).thenReturn(Optional.of(TagType.INT));
        when(tags.getInt(item, TAG)).thenReturn(OptionalInt.of(3));

        assertEquals(300, valuation(100).valueOf(item));
    }

    @Test
    void valueIsRoundedToTheCurrencyDigits() {
        floatTag(0.15f);

        assertEquals(2, valuation(10).valueOf(item));
        assertEquals(15, valuation(100).valueOf(item));
    }

    @Test
    void itemWithoutTheTagHasNoValue() {
        when(tags.type(TAG)).thenReturn(Optional.of(TagType.FLOAT));
        when(tags.getFloat(item, TAG)).thenReturn(Optional.empty());

        assertEquals(0, valuation(100).valueOf(item));
    }

    @Test
    void unknownTagGivesNoValue() {
        when(tags.type(TAG)).thenReturn(Optional.empty());

        assertEquals(0, valuation(100).valueOf(item));
    }

    @Test
    void tagOfAnotherTypeGivesNoValue() {
        when(tags.type(TAG)).thenReturn(Optional.of(TagType.STRING));

        assertEquals(0, valuation(100).valueOf(item));
    }

    @Test
    void negativeValueCountsAsZero() {
        floatTag(-4f);

        assertEquals(0, valuation(100).valueOf(item));
    }

    @Test
    void nonFiniteValueCountsAsZero() {
        floatTag(Float.NaN);
        assertEquals(0, valuation(100).valueOf(item));

        floatTag(Float.POSITIVE_INFINITY);
        assertEquals(0, valuation(100).valueOf(item));
    }

    @Test
    void unitMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> valuation(0));
    }
}
