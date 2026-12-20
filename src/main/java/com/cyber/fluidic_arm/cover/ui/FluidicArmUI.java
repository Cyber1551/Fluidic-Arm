package com.cyber.fluidic_arm.cover.ui;

import com.cyber.fluidic_arm.cover.FluidicArmCover;
import gregtech.api.GTValues;
import gregtech.api.gui.GuiTextures;
import gregtech.api.gui.ModularUI;
import gregtech.api.gui.Widget;
import gregtech.api.gui.widgets.CycleButtonWidget;
import gregtech.api.gui.widgets.ImageWidget;
import gregtech.api.gui.widgets.IncrementButtonWidget;
import gregtech.api.gui.widgets.LabelWidget;
import gregtech.api.gui.widgets.ServerWidgetGroup;
import gregtech.api.gui.widgets.SimpleTextWidget;
import gregtech.api.gui.widgets.TabGroup;
import gregtech.api.gui.widgets.TextFieldWidget2;
import gregtech.api.gui.widgets.WidgetGroup;
import gregtech.api.gui.widgets.tab.ItemTabInfo;
import gregtech.api.util.Position;
import gregtech.common.covers.CoverConveyor.ConveyorMode;
import gregtech.common.covers.CoverPump.BucketMode;
import gregtech.common.covers.CoverPump.PumpMode;
import gregtech.common.covers.ManualImportExportMode;
import gregtech.common.covers.TransferMode;
import gregtech.common.items.MetaItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class FluidicArmUI {
    private static final int[] ITEM_STEPS = {1, 8, 64, 512};
    private static final int[] FLUID_STEPS = {1, 10, 100, 1000};
    private static final int FILTER_Y = 70;

    private FluidicArmUI() { }

    public static ModularUI create(FluidicArmCover cover, EntityPlayer player) {
        var tabs = new TabGroup<WidgetGroup>(TabGroup.TabLocation.HORIZONTAL_TOP_LEFT, Position.ORIGIN);
        tabs.addTab(new ItemTabInfo("cover.fluidic_arm.tab.robotic_arm", MetaItems.ROBOT_ARM_LV.getStackForm()), createItemTab(cover));
        tabs.addTab(new ItemTabInfo("cover.fluidic_arm.tab.fluid_regulator", MetaItems.FLUID_REGULATOR_LV.getStackForm()), createFluidTab(cover));

        var manualMode = new CycleButtonWidget(7, 166, 116, 20, ManualImportExportMode.class, cover::getManualImportExportMode, cover::setManualImportExportMode).setTooltipHoverString("cover.universal.manual_import_export.mode.description");

        return ModularUI.builder(GuiTextures.BACKGROUND, 176, 190 + 82)
                .widget(tabs)
                .widget(manualMode)
                .bindPlayerInventory(player.inventory, GuiTextures.SLOT, 7, 190)
                .build(cover, player);
    }

    // region Robotic Arm

    private static WidgetGroup createItemTab(FluidicArmCover cover) {
        var group = new WidgetGroup();
        group.addWidget(new LabelWidget(10, 5, "cover.robotic_arm.title", GTValues.VN[cover.tier]));

        addRateButtons(group::addWidget, ITEM_STEPS, cover::adjustTransferRate);
        group.addWidget(new ImageWidget(40, 20, 96, 20, GuiTextures.DISPLAY));
        group.addWidget(new TextFieldWidget2(42, 26, 92, 20, () -> String.valueOf(cover.getTransferRate()), numberInput(cover::setTransferRate)).setNumbersOnly(1, cover.maxItemTransferRate).setMaxLength(4).setPostFix("cover.conveyor.transfer_rate"));

        group.addWidget(new CycleButtonWidget(10, 45, 75, 20, ConveyorMode.class, cover::getConveyorMode, cover::setConveyorMode));
        group.addWidget(new CycleButtonWidget(91, 45, 75, 20, TransferMode.class, cover::getTransferMode, cover::setTransferMode).setTooltipHoverString("cover.robotic_arm.transfer_mode.description"));
        group.addWidget(createStackSizeGroup(cover));

        var filter = cover.getItemFilterContainer();
        addFilterSlot(group, "cover.conveyor.item_filter.title", filter.getFilterInventory());
        filter.getFilterWrapper().initUI(FILTER_Y + 38, group::addWidget);
        filter.getFilterWrapper().blacklistUI(FILTER_Y + 38, group::addWidget, () -> true);
        return group;
    }

    private static ServerWidgetGroup createStackSizeGroup(FluidicArmCover cover) {
        var filter = cover.getItemFilterContainer();
        var group = new ServerWidgetGroup(cover::shouldShowStackSize);
        group.addWidget(new ImageWidget(111, 70, 35, 20, GuiTextures.DISPLAY));

        addAmountButtons(group::addWidget, ITEM_STEPS, filter::adjustTransferStackSize);
        group.addWidget(new TextFieldWidget2(113, 77, 31, 20, () -> String.valueOf(filter.getTransferStackSize()), numberInput(filter::setTransferStackSize)).setNumbersOnly(1, cover.getTransferMode().maxStackSize).setMaxLength(4).setScale(0.9f));
        return group;
    }

    // endregion

    // region Fluid Regulator

    private static WidgetGroup createFluidTab(FluidicArmCover cover) {
        var group = new WidgetGroup();
        group.addWidget(new LabelWidget(10, 5, "cover.fluid_regulator.title", GTValues.VN[cover.tier]));

        addRateButtons(group::addWidget, FLUID_STEPS, cover::adjustFluidTransferRate);
        group.addWidget(new ImageWidget(40, 20, 66, 20, GuiTextures.DISPLAY));
        group.addWidget(new TextFieldWidget2(45, 26, 60, 20, () -> String.valueOf(cover.toDisplayedFluidAmount(cover.getFluidTransferRate())), numberInput(rate -> cover.setFluidTransferRate(cover.fromDisplayedFluidAmount(rate)))).setCentered(true).setNumbersOnly(1, cover.toDisplayedFluidAmount(cover.maxFluidTransferRate)).setMaxLength(8));
        group.addWidget(new CycleButtonWidget(106, 20, 30, 20, BucketMode.class, cover::getBucketMode, cover::setBucketMode));

        group.addWidget(new CycleButtonWidget(10, 45, 75, 20, PumpMode.class, cover::getPumpMode, cover::setPumpMode));
        group.addWidget(new CycleButtonWidget(91, 45, 75, 20, TransferMode.class, cover::getFluidTransferMode, cover::setFluidTransferMode).setTooltipHoverString("cover.fluid_regulator.transfer_mode.description"));
        group.addWidget(createFluidAmountGroup(cover));

        var filter = cover.getFluidFilterContainer();
        addFilterSlot(group, "cover.pump.fluid_filter.title", filter.getFilterInventory());
        filter.getFilterWrapper().initUI(FILTER_Y + 38, group::addWidget);
        filter.getFilterWrapper().blacklistUI(FILTER_Y + 38, group::addWidget, () -> true);
        return group;
    }

    private static ServerWidgetGroup createFluidAmountGroup(FluidicArmCover cover) {
        var group = new ServerWidgetGroup(cover::shouldShowFluidTransferAmount);
        group.addWidget(new ImageWidget(111, 70, 35, 20, GuiTextures.DISPLAY));

        addAmountButtons(group::addWidget, FLUID_STEPS, cover::adjustFluidTransferAmount);
        group.addWidget(new TextFieldWidget2(113, 75, 31, 20, () -> String.valueOf(cover.toDisplayedFluidAmount(cover.getFluidTransferAmount())), numberInput(amount -> cover.setFluidTransferAmount(cover.fromDisplayedFluidAmount(amount)))).setCentered(true).setNumbersOnly(1, cover.getMaxFluidTransferAmount()).setMaxLength(10).setScale(0.6f));
        group.addWidget(new SimpleTextWidget(129, 85, "", 0xFFFFFF, () -> cover.getBucketMode().localeName).setScale(0.6f));
        return group;
    }

    // endregion

    // region Shared

    private static void addFilterSlot(WidgetGroup group, String title, IItemHandlerModifiable inventory) {
        group.addWidget(new LabelWidget(10, FILTER_Y, title));
        group.addWidget(new FilterSlotWidget(inventory, 10, FILTER_Y + 15, group::isVisible).setBackgroundTexture(GuiTextures.SLOT, GuiTextures.FILTER_SLOT_OVERLAY));
    }

    // The four steps apply with no modifier, shift, ctrl and shift + ctrl
    private static void addRateButtons(Consumer<Widget> group, int[] steps, IntConsumer onChange) {
        group.accept(new IncrementButtonWidget(136, 20, 30, 20, steps[0], steps[1], steps[2], steps[3], onChange).setDefaultTooltip().setShouldClientCallback(false));
        group.accept(new IncrementButtonWidget(10, 20, 30, 20, -steps[0], -steps[1], -steps[2], -steps[3], onChange).setDefaultTooltip().setShouldClientCallback(false));
    }

    private static void addAmountButtons(Consumer<Widget> group, int[] steps, IntConsumer onChange) {
        group.accept(new IncrementButtonWidget(146, 70, 20, 20, steps[0], steps[1], steps[2], steps[3], onChange).setDefaultTooltip().setTextScale(0.7f).setShouldClientCallback(false));
        group.accept(new IncrementButtonWidget(91, 70, 20, 20, -steps[0], -steps[1], -steps[2], -steps[3], onChange).setDefaultTooltip().setTextScale(0.7f).setShouldClientCallback(false));
    }

    // Text fields also report the empty text while the player is still typing
    private static Consumer<String> numberInput(IntConsumer onChange) {
        return text -> {
            if (text != null && !text.isEmpty()) onChange.accept(Integer.parseInt(text));
        };
    }

    // endregion
}
