package com.cyber.fluidic_arm.registry;

import com.cyber.fluidic_arm.FluidicArm;
import com.cyber.fluidic_arm.cover.FluidicArmCover;
import gregtech.api.GTValues;
import gregtech.common.covers.CoverBehaviors;

import java.util.Locale;

public class FACovers {
    public static final int[] TIERS = {
            GTValues.LV,
            GTValues.MV,
            GTValues.HV,
            GTValues.EV,
            GTValues.IV,
            GTValues.LuV,
            GTValues.ZPM,
            GTValues.UV
    };

    private FACovers() { }

    public static void init() {
        for (var tier : TIERS) {
            var id = FluidicArm.id("fluidic_arm." + tierName(tier));
            CoverBehaviors.registerBehavior(id, FAItems.get(tier), (definition, coverable, side) -> new FluidicArmCover(definition, coverable, side, tier));
        }
    }

    // "lv", "mv", ... as used in item names, cover ids and recipe names
    public static String tierName(int tier) {
        return GTValues.VN[tier].toLowerCase(Locale.ROOT);
    }
}
