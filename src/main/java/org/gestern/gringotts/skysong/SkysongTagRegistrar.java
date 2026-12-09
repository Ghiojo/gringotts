package org.gestern.gringotts.skysong;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.skysongdev.skysongitems.api.OnTransform;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.event.SkysongItemsRegisterEvent;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Registers Gringotts' value tag with SkysongItems, so servers don't have to define it in
 * SkysongItems' config.yml. The tag holds a float and stays on an item when it transforms.
 *
 * <p>SkysongItems fires {@link SkysongItemsRegisterEvent} once all plugins have enabled and
 * again after every {@code /si reload}, starting from scratch each time, so the tag is
 * registered on every fire.
 */
public class SkysongTagRegistrar implements Listener {

    private final Plugin plugin;
    private final Logger logger;
    private final Supplier<String> valueTag;

    /**
     * @param plugin   the plugin owning the tag
     * @param logger   where to report a refused registration
     * @param valueTag the configured value tag id
     */
    public SkysongTagRegistrar(Plugin plugin, Logger logger, Supplier<String> valueTag) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.valueTag = Objects.requireNonNull(valueTag, "valueTag");
    }

    /**
     * Registers the value tag.
     *
     * @param event SkysongItems' registration event
     */
    @EventHandler
    public void onRegister(SkysongItemsRegisterEvent event) {
        String tagId = valueTag.get();

        if (!event.registerTag(plugin, tagId, TagType.FLOAT, OnTransform.KEEP)) {
            logger.warning("SkysongItems refused to register the value tag '" + tagId + "' as a float tag."
                    + " See SkysongItems' console warning for the reason. If its config.yml defines the tag"
                    + " with another type, that definition stays in use.");
        }
    }
}
