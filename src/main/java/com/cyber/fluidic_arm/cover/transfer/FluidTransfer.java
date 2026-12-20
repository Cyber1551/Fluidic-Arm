package com.cyber.fluidic_arm.cover.transfer;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import java.util.function.Predicate;

public class FluidTransfer {
    private FluidTransfer() { }

    public enum TransferDirection {
        INSERT,
        EXTRACT,
    }

    // FluidStack equality ignores the amount, so equal fluids from several tanks are summed under one key
    public static Object2IntMap<FluidStack> enumerateDistinctFluids(IFluidHandler handler, TransferDirection direction, Predicate<FluidStack> filter) {
        var summed = new Object2IntOpenHashMap<FluidStack>();
        for (var tank : handler.getTankProperties()) {
            if (!canTransfer(tank, direction)) continue;

            var fluid = tank.getContents();
            if (fluid == null || fluid.amount <= 0 || !filter.test(fluid)) continue;

            summed.addTo(fluid.copy(), fluid.amount);
        }

        return summed;
    }

    // Moves up to amount of the fluid, limited by what the source gives and the target takes, and returns the amount moved
    public static int moveUpTo(IFluidHandler source, IFluidHandler target, FluidStack fluid, int amount) {
        var drained = source.drain(withAmount(fluid, amount), false);
        if (drained == null || drained.amount <= 0 || !fluid.isFluidEqual(drained)) return 0;

        var fillable = target.fill(drained.copy(), false);
        if (fillable <= 0) return 0;

        drained = source.drain(withAmount(fluid, Math.min(drained.amount, fillable)), true);
        if (drained == null) return 0;

        return target.fill(drained, true);
    }

    public static FluidStack withAmount(FluidStack fluid, int amount) {
        var copy = fluid.copy();
        copy.amount = amount;
        return copy;
    }

    private static boolean canTransfer(IFluidTankProperties tank, TransferDirection direction) {
        return switch (direction) {
            case INSERT -> tank.canFill();
            case EXTRACT -> tank.canDrain();
        };
    }
}
