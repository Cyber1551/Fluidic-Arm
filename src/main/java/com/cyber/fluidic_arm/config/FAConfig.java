package com.cyber.fluidic_arm.config;

import com.cyber.fluidic_arm.FluidicArm;
import net.minecraftforge.common.config.Config;

import java.util.Arrays;

@Config(modid = FluidicArm.MOD_ID)
public class FAConfig {
    public enum RecipeType {
        NONE,
        EASY,
        NORMAL
    }

    @Config.Comment({
            "Which recipes to generate for the Fluidic Arm covers.",
            "",
            "  none = no recipes (define your own in a pack)",
            "  easy = shapeless + assembler, all tiers",
            "  normal = crafting for LV-IV, assembly line for LuV-UV",
            "",
            "Unknown values fall back to normal. Default: normal"
    })
    @Config.RequiresMcRestart
    public static String recipeType = "normal";

    public static RecipeType getRecipeType() {
        var value = recipeType.trim();
        return Arrays.stream(RecipeType.values())
                .filter(type -> type.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(RecipeType.NORMAL);
    }
}
