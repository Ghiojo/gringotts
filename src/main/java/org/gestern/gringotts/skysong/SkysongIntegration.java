package org.gestern.gringotts.skysong;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.gestern.gringotts.Util;
import org.gestern.gringotts.currency.GringottsCurrency;
import org.skysongdev.skysongitems.api.SkysongItemsApi;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Connects Gringotts to the SkysongItems API.
 *
 * <p>Gringotts enables at STARTUP, before SkysongItems, so the API cannot be reached from
 * Gringotts' {@code onEnable}. This listener looks it up once the server has finished loading,
 * and from then on {@link #apply(GringottsCurrency)} installs SkysongItems' item valuation and the
 * {@code skysong-item} denominations on the currency, again after each configuration reload.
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
    private final Supplier<List<SkysongDenomination>> declaredDenominations;
    private final SkysongDenominations denominations;

    private SkysongItemsApi api;
    /**
     * The currency the declared denominations were last added to, so they are added once per currency.
     */
    private GringottsCurrency denominatedCurrency;

    /**
     * @param logger    where to report problems
     * @param apiLookup finds the SkysongItems API, throwing {@link IllegalStateException} when it is not available
     * @param currency  the currently configured currency
     * @param valueTag  the configured value tag id
     * @param declaredDenominations the configured {@code skysong-item} denominations
     * @param denominations turns declared denominations into currency denominations
     */
    public SkysongIntegration(Logger logger,
                              Supplier<SkysongItemsApi> apiLookup,
                              Supplier<GringottsCurrency> currency,
                              Supplier<String> valueTag,
                              Supplier<List<SkysongDenomination>> declaredDenominations,
                              SkysongDenominations denominations) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.apiLookup = Objects.requireNonNull(apiLookup, "apiLookup");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.valueTag = Objects.requireNonNull(valueTag, "valueTag");
        this.declaredDenominations = Objects.requireNonNull(declaredDenominations, "declaredDenominations");
        this.denominations = Objects.requireNonNull(denominations, "denominations");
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
        apply(currency.get());
    }

    /**
     * Sets up a currency. When the API is connected, installs the tag valuation and adds the
     * {@code skysong-item} denominations (once per currency); otherwise installs no valuation.
     * Must run on the server's main thread.
     *
     * @param target the currency
     */
    public void apply(GringottsCurrency target) {
        if (target == null) {
            return;
        }

        if (api == null) {
            target.setItemValuation(NoItemValuation.INSTANCE);
            return;
        }

        target.setItemValuation(new SkysongTagValuation(api.tags(), valueTag.get(), target.getUnit()));

        if (target != denominatedCurrency) {
            List<SkysongDenomination> declared = declaredDenominations.get();
            int added = denominations.addTo(target, api.templates(), declared);
            denominatedCurrency = target;

            if (!declared.isEmpty()) {
                logger.info("Loaded " + added + " of " + declared.size() + " SkysongItems currency denominations.");
            }
        }
    }
}
