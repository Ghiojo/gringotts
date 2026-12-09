package org.gestern.gringotts.skysong;

import org.bukkit.inventory.ItemStack;
import org.gestern.gringotts.currency.GringottsCurrency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.skysongdev.skysongitems.api.ItemTags;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.api.TagType;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SkysongIntegrationTest {

    private final Logger logger = Logger.getLogger("SkysongIntegrationTest");

    private SkysongItemsApi api;
    private ItemTags tags;
    private GringottsCurrency currency;
    private ItemStack valuedItem;

    @BeforeEach
    void setUp() {
        api = mock(SkysongItemsApi.class);
        tags = mock(ItemTags.class);
        when(api.tags()).thenReturn(tags);
        when(api.apiVersion()).thenReturn(SkysongIntegration.REQUIRED_API_VERSION);

        valuedItem = mock(ItemStack.class);
        when(tags.type("au_value")).thenReturn(Optional.of(TagType.FLOAT));
        when(tags.getFloat(valuedItem, "au_value")).thenReturn(Optional.of(1.5f));

        currency = mock(GringottsCurrency.class);
        when(currency.getUnit()).thenReturn(100);
    }

    private SkysongIntegration integration(Supplier<SkysongItemsApi> lookup) {
        return new SkysongIntegration(logger, lookup, () -> currency, () -> "au_value");
    }

    private ItemValuation installedValuation() {
        var captor = ArgumentCaptor.forClass(ItemValuation.class);
        verify(currency, atLeastOnce()).setItemValuation(captor.capture());
        return captor.getValue();
    }

    @Test
    void connectedIntegrationInstallsTagValuation() {
        SkysongIntegration integration = integration(() -> api);

        assertTrue(integration.connect());
        integration.applyToCurrent();

        assertEquals(150, installedValuation().valueOf(valuedItem));
    }

    @Test
    void notConnectedInstallsNoValuation() {
        SkysongIntegration integration = integration(() -> api);

        integration.applyToCurrent();

        assertEquals(NoItemValuation.INSTANCE, installedValuation());
    }

    @Test
    void missingApiInstallsNoValuation() {
        SkysongIntegration integration = integration(() -> {
            throw new IllegalStateException("not enabled");
        });

        assertFalse(integration.connect());
        integration.applyToCurrent();

        assertFalse(integration.isConnected());
        assertEquals(NoItemValuation.INSTANCE, installedValuation());
    }

    @Test
    void olderApiVersionIsRefused() {
        when(api.apiVersion()).thenReturn("1.22.9");
        SkysongIntegration integration = integration(() -> api);

        assertFalse(integration.connect());
        integration.applyToCurrent();

        assertEquals(NoItemValuation.INSTANCE, installedValuation());
    }

    @Test
    void newerApiVersionIsAccepted() {
        when(api.apiVersion()).thenReturn("2.0.0");

        assertTrue(integration(() -> api).connect());
    }

    @Test
    void valuationUsesTheUnitOfTheCurrencyItIsAppliedTo() {
        SkysongIntegration integration = integration(() -> api);
        integration.connect();

        GringottsCurrency reloaded = mock(GringottsCurrency.class);
        when(reloaded.getUnit()).thenReturn(10);
        integration.apply(reloaded, "au_value");

        var captor = ArgumentCaptor.forClass(ItemValuation.class);
        verify(reloaded).setItemValuation(captor.capture());
        assertEquals(15, captor.getValue().valueOf(valuedItem));
    }
}
