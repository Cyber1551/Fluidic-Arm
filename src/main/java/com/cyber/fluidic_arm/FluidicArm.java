package com.cyber.fluidic_arm;

import com.cyber.fluidic_arm.cover.FADataCodes;
import com.cyber.fluidic_arm.recipe.FARecipes;
import com.cyber.fluidic_arm.registry.FACovers;
import com.cyber.fluidic_arm.registry.FAItems;
import gregtech.api.GregTechAPI;
import gregtech.api.cover.CoverDefinition;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid = FluidicArm.MOD_ID, name = FluidicArm.NAME, version = Tags.VERSION, dependencies = "required-after:gregtech@[2.8.10-beta,);")
@Mod.EventBusSubscriber(modid = FluidicArm.MOD_ID)
public class FluidicArm {
    public static final String MOD_ID = "fluidic_arm";
    public static final String NAME = "Fluidic Arm";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        FADataCodes.init();
        FAItems.init();
    }

    @SubscribeEvent
    public static void registerCovers(GregTechAPI.RegisterEvent<CoverDefinition> event) {
        FACovers.init();
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        FARecipes.init();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
