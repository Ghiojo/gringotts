package org.gestern.gringotts.skysong;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.gestern.gringotts.Util;
import org.gestern.gringotts.currency.GringottsCurrency;
import org.skysongdev.skysongitems.api.SkysongItemsApi;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Connects Gringotts to the SkysongItems API.
 *
 * <p>Gringotts enables at STARTUP, before SkysongItems, so the API cannot be reached from
 * Gringotts' {@code onEnable}. This listener looks it up once the server has finished loading,
 * and from then on {@link #apply(GringottsCurrency, String)} installs SkysongItems' item valuation
 * on the currency, again after each configuration reload.
 */
public class SkysongIntegration implements Listener {

    /**
     * The SkysongItems API version Gringotts is compiled against: that of SkysongItems 1.5.0.
     */
    static final String REQUIRED_API_VERSION = "1.23.0";

    private final Logger logger;
    private final Supplier<SkysongItemsApi> apiLookup;
    private final Supplier<GringottsCurrency> currency;
    private final Supplier<String> valueTag;

    private SkysongItemsApi api;

    /**
     * @param logger    where to report problems
     * @param apiLookup finds the SkysongItems API, throwing {@link IllegalStateException} when it is not available
     * @param currency  the currently configured currency
     * @param valueTag  the configured value tag id
     */
    public SkysongIntegration(Logger logger,
                              Supplier<SkysongItemsApi> apiLookup,
                              Supplier<GringottsCurrency> currency,
                              Supplier<String> valueTag) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.apiLookup = Objects.requireNonNull(apiLookup, "apiLookup");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.valueTag = Objects.requireNonNull(valueTag, "valueTag");
    }

    /**
     * Once every plugin is enabled, connects to the SkysongItems API and sets up the current currency.
     *
     * @param event the server load event
     */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        connect();
        applyToCurrent();
    }

    /**
     * Looks up the SkysongItems API and checks its version.
     *
     * @return whether the API is available and recent enough
     */
    public boolean connect() {
        api = null;

        SkysongItemsApi found;
        try {
            found = apiLookup.get();
        } catch (IllegalStateException e) {
            logger.severe("SkysongItems API is not available, items valued by SkysongItems tags will not count: "
                    + e.getMessage());
            return false;
        }

        String version = found.apiVersion();
        if (!Util.versionAtLeast(version, REQUIRED_API_VERSION)) {
            logger.severe("SkysongItems API version " + version + " is older than " + REQUIRED_API_VERSION
                    + ", which Gringotts needs. Update SkysongItems; until then items valued by SkysongItems tags"
                    + " will not count.");
            return false;
        }

        api = found;
        return true;
    }

    /**
     * Whether the SkysongItems API is connected.
     *
     * @return true after a successful {@link #connect()}
     */
    public boolean isConnected() {
        return api != null;
    }

    /**
     * Sets up the currently configured currency, for example after a configuration reload.
     */
    public void applyToCurrent() {
        apply(currency.get(), valueTag.get());
    }

    /**
     * Sets up a currency: installs the tag valuation when the API is connected, or no valuation otherwise.
     *
     * @param target   the currency
     * @param tagId    the value tag id
     */
    public void apply(GringottsCurrency target, String tagId) {
        if (target == null) {
            return;
        }

        target.setItemValuation(api == null
                ? NoItemValuation.INSTANCE
                : new SkysongTagValuation(api.tags(), tagId, target.getUnit()));
    }
}
