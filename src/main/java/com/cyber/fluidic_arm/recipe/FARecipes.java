package com.cyber.fluidic_arm.recipe;

import com.cyber.fluidic_arm.config.FAConfig;
import com.cyber.fluidic_arm.registry.FACovers;
import com.cyber.fluidic_arm.registry.FAItems;
import gregtech.api.items.metaitem.MetaItem;
import gregtech.api.recipes.ModHandler;
import gregtech.api.unification.material.Material;
import gregtech.api.unification.stack.UnificationEntry;

import static gregtech.api.GTValues.*;
import static gregtech.api.recipes.RecipeMaps.ASSEMBLER_RECIPES;
import static gregtech.api.recipes.RecipeMaps.ASSEMBLY_LINE_RECIPES;
import static gregtech.api.unification.material.MarkerMaterials.Tier;
import static gregtech.api.unification.material.Materials.*;
import static gregtech.api.unification.ore.OrePrefix.*;
import static gregtech.common.items.MetaItems.*;

public class FARecipes {
    private FARecipes() { }

    public static void init() {
        switch (FAConfig.getRecipeType()) {
            case NONE -> { }
            case EASY -> easyRecipes();
            case NORMAL -> normalRecipes();
        }
    }

    // EASY: shapeless + assembler, all tiers
    private static void easyRecipes() {
        easy(LV, ROBOT_ARM_LV, FLUID_REGULATOR_LV);
        easy(MV, ROBOT_ARM_MV, FLUID_REGULATOR_MV);
        easy(HV, ROBOT_ARM_HV, FLUID_REGULATOR_HV);
        easy(EV, ROBOT_ARM_EV, FLUID_REGULATOR_EV);
        easy(IV, ROBOT_ARM_IV, FLUID_REGULATOR_IV);
        easy(LuV, ROBOT_ARM_LuV, FLUID_REGULATOR_LUV);
        easy(ZPM, ROBOT_ARM_ZPM, FLUID_REGULATOR_ZPM);
        easy(UV, ROBOT_ARM_UV, FLUID_REGULATOR_UV);
    }

    // NORMAL: shaped crafting (LV-IV), assembly line (LuV-UV)
    private static void normalRecipes() {
        shapedRecipes();
        assemblyLineLuV();
        assemblyLineZPM();
        assemblyLineUV();
    }

    private static void shapedRecipes() {
        normal(LV, Tin, Steel, ELECTRIC_MOTOR_LV, ELECTRIC_PISTON_LV, FLUID_REGULATOR_LV, Tier.LV);
        normal(MV, Copper, Aluminium, ELECTRIC_MOTOR_MV, ELECTRIC_PISTON_MV, FLUID_REGULATOR_MV, Tier.MV);
        normal(HV, Gold, StainlessSteel, ELECTRIC_MOTOR_HV, ELECTRIC_PISTON_HV, FLUID_REGULATOR_HV, Tier.HV);
        normal(EV, Aluminium, Titanium, ELECTRIC_MOTOR_EV, ELECTRIC_PISTON_EV, FLUID_REGULATOR_EV, Tier.EV);
        normal(IV, Tungsten, TungstenSteel, ELECTRIC_MOTOR_IV, ELECTRIC_PISTON_IV, FLUID_REGULATOR_IV, Tier.IV);
    }

    // LuV - scanner research
    private static void assemblyLineLuV() {
        ASSEMBLY_LINE_RECIPES.recipeBuilder()
                .input(stickLong, HSSS, 4)
                .input(gear, HSSS)
                .input(gearSmall, HSSS, 3)
                .input(ELECTRIC_MOTOR_LuV)
                .input(ELECTRIC_PISTON_LUV)
                .input(FLUID_REGULATOR_LUV)
                .input(circuit, Tier.LuV)
                .input(circuit, Tier.IV, 2)
                .input(circuit, Tier.EV, 4)
                .input(cableGtSingle, NiobiumTitanium)
                .fluidInputs(SolderingAlloy.getFluid(L * 4))
                .fluidInputs(Lubricant.getFluid(250))
                .output(FAItems.get(LuV))
                .scannerResearch(b -> b.researchStack(FAItems.get(IV).getStackForm()).duration(1200).EUt(VA[HV]))
                .duration(600)
                .EUt(6000)
                .buildAndRegister();
    }

    // ZPM - scanner research
    private static void assemblyLineZPM() {
        ASSEMBLY_LINE_RECIPES.recipeBuilder()
                .input(stickLong, Osmiridium, 4)
                .input(gear, Osmiridium)
                .input(gearSmall, Osmiridium, 3)
                .input(ELECTRIC_MOTOR_ZPM)
                .input(ELECTRIC_PISTON_ZPM)
                .input(FLUID_REGULATOR_ZPM)
                .input(circuit, Tier.ZPM)
                .input(circuit, Tier.LuV, 2)
                .input(circuit, Tier.IV, 4)
                .input(cableGtSingle, VanadiumGallium)
                .fluidInputs(SolderingAlloy.getFluid(L * 8))
                .fluidInputs(Lubricant.getFluid(500))
                .output(FAItems.get(ZPM))
                .scannerResearch(b -> b.researchStack(FAItems.get(LuV).getStackForm()).duration(1200).EUt(VA[IV]))
                .duration(600)
                .EUt(24000)
                .buildAndRegister();
    }

    // UV - station research
    private static void assemblyLineUV() {
        ASSEMBLY_LINE_RECIPES.recipeBuilder()
                .input(stickLong, Tritanium, 4)
                .input(gear, Tritanium)
                .input(gearSmall, Tritanium, 3)
                .input(ELECTRIC_MOTOR_UV)
                .input(ELECTRIC_PISTON_UV)
                .input(FLUID_REGULATOR_UV)
                .input(circuit, Tier.UV)
                .input(circuit, Tier.ZPM, 2)
                .input(circuit, Tier.LuV, 4)
                .input(cableGtSingle, YttriumBariumCuprate)
                .fluidInputs(SolderingAlloy.getFluid(L * 12))
                .fluidInputs(Lubricant.getFluid(1000))
                .fluidInputs(Naquadria.getFluid(L * 4))
                .output(FAItems.get(UV))
                .stationResearch(b -> b.researchStack(FAItems.get(ZPM).getStackForm()).EUt(122880).CWUt(32, 128000))
                .duration(600)
                .EUt(100000)
                .buildAndRegister();
    }

    private static void easy(int tier, MetaItem<?>.MetaValueItem arm, MetaItem<?>.MetaValueItem regulator) {
        var out = FAItems.get(tier);
        ModHandler.addShapelessRecipe(recipeName(tier, "easy"), out.getStackForm(), arm.getStackForm(), regulator.getStackForm());

        ASSEMBLER_RECIPES.recipeBuilder()
                .input(arm)
                .input(regulator)
                .output(out)
                .duration(100)
                .EUt(VA[LV])
                .buildAndRegister();
    }

    private static void normal(int tier, Material cable, Material rod, MetaItem<?>.MetaValueItem motor, MetaItem<?>.MetaValueItem piston, MetaItem<?>.MetaValueItem regulator, Material circuitTier) {
        ModHandler.addShapedRecipe(recipeName(tier, "normal"), FAItems.get(tier).getStackForm(),
                "WWW",
                "RSM",
                "PCS",
                'W', new UnificationEntry(cableGtSingle, cable),
                'M', motor.getStackForm(),
                'S', new UnificationEntry(stick, rod),
                'R', regulator.getStackForm(),
                'P', piston.getStackForm(),
                'C', new UnificationEntry(circuit, circuitTier));
    }

    private static String recipeName(int tier, String type) {
        return "fluidic_arm." + FACovers.tierName(tier) + "." + type;
    }
}
