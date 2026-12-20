package com.cyber.fluidic_arm.cover;

import gregtech.api.capability.GregtechDataCodes;

public class FADataCodes {
    public static final int UPDATE_CONVEYOR_MODE = GregtechDataCodes.assignId();

    private FADataCodes() { }

    // Ids come from a shared counter, so they are assigned during preInit to get the same values on client and server
    public static void init() { }
}
