package com.cyber.fluidic_arm.cover;

import gregtech.api.GTValues;

public class FARates {
    private FARates() { }

    /**
     * Matches GregTech's Robotic Arm.
     * LV - 8, MV - 32, HV - 64, EV - 192, IV - 512, LuV and above - 1024
     * @param tier The tier of the cover
     * @return The number of items that can be transferred per second
     */
    public static int itemTransferRate(int tier) {
        return switch (tier) {
            case GTValues.LV -> 8;
            case GTValues.MV -> 32;
            case GTValues.HV -> 64;
            case GTValues.EV -> 192;
            case GTValues.IV -> 512;
            default -> 1024;
        };
    }

    /**
     * Matches GregTech's Fluid Regulator: 1280 at LV, four times as much each tier.
     * LV - 1280, MV - 5120, HV - 20480, EV - 81920, IV - 327680, LuV - 1310720, ZPM - 5242880, UV - 20971520
     * @param tier The tier of the cover
     * @return The mB of fluid that can be transferred per second
     */
    public static int fluidTransferRate(int tier) {
        return 1280 * (int) Math.pow(4, tier - GTValues.LV);
    }
}
