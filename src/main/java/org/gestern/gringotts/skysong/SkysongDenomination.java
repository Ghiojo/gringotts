package org.gestern.gringotts.skysong;

import java.util.Objects;

/**
 * A denomination declared in Gringotts' config as a reference to a saved SkysongItems item
 * ({@code skysong-item: <id>}). It becomes a real denomination once the SkysongItems API is
 * available and the item can be created.
 *
 * @param templateId     the saved item's id, as {@code /si loaditem} takes it
 * @param value          the value of one item, in currency units
 * @param unitName       the configured unit name, or null to derive it from the item
 * @param unitNamePlural the configured plural unit name, or null to derive it from the unit name
 */
public record SkysongDenomination(String templateId, double value, String unitName, String unitNamePlural) {

    public SkysongDenomination {
        Objects.requireNonNull(templateId, "templateId");
    }
}
