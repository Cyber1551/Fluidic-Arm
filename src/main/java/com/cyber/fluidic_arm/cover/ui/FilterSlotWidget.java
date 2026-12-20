package com.cyber.fluidic_arm.cover.ui;

import gregtech.api.gui.widgets.SlotWidget;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.function.BooleanSupplier;

/**
 * A slot that switches off while its tab is hidden. Hiding a tab does not hide its slots, and both filter slots sit at
 * the same position, so without this a click or shift-click could land in the slot of the hidden tab.
 */
public class FilterSlotWidget extends SlotWidget {
    private final BooleanSupplier isShown;

    public FilterSlotWidget(IItemHandlerModifiable inventory, int xPosition, int yPosition, BooleanSupplier isShown) {
        super(inventory, 0, xPosition, yPosition);
        this.isShown = isShown;
    }

    @Override
    public boolean isEnabled() {
        return super.isEnabled() && isShown.getAsBoolean();
    }
}
