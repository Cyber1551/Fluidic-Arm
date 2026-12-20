package com.cyber.fluidic_arm.registry;

import com.cyber.fluidic_arm.FluidicArm;
import com.cyber.fluidic_arm.cover.FARates;
import gregtech.api.items.metaitem.MetaItem;
import gregtech.api.items.metaitem.StandardMetaItem;
import gregtech.api.util.LocalizationUtils;
import gregtech.common.items.behaviors.TooltipBehavior;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FAItems {
    private static final Map<Integer, MetaItem<?>.MetaValueItem> FLUIDIC_ARMS = new HashMap<>();

    private FAItems() { }

    public static void init() {
        var metaItem = new StandardMetaItem();
        metaItem.setRegistryName(FluidicArm.MOD_ID, "fluidic_arm_meta_item");

        // The meta value is the position in TIERS: LV = 0 ... UV = 7
        for (var meta = 0; meta < FACovers.TIERS.length; meta++) {
            var tier = FACovers.TIERS[meta];
            var item = metaItem.addItem(meta, "fluidic_arm." + FACovers.tierName(tier)).addComponents(new TooltipBehavior(lines -> addTooltip(lines, tier)));
            FLUIDIC_ARMS.put(tier, item);
        }
    }

    public static MetaItem<?>.MetaValueItem get(int tier) {
        return FLUIDIC_ARMS.get(tier);
    }

    private static void addTooltip(List<String> lines, int tier) {
        lines.add(LocalizationUtils.format("metaitem.fluidic_arm.tooltip"));
        lines.add(itemTransferRateTooltip(FARates.itemTransferRate(tier)));

        // GregTech's tooltip shows the fluid rate per tick
        lines.add(LocalizationUtils.format("gregtech.universal.tooltip.fluid_transfer_rate", FARates.fluidTransferRate(tier) / 20));
    }

    private static String itemTransferRateTooltip(int itemsPerSecond) {
        return itemsPerSecond > 64
                ? LocalizationUtils.format("gregtech.universal.tooltip.item_transfer_rate_stacks", itemsPerSecond / 64)
                : LocalizationUtils.format("gregtech.universal.tooltip.item_transfer_rate", itemsPerSecond);
    }
}
