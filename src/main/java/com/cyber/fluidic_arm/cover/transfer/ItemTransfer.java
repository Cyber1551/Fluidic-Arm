package com.cyber.fluidic_arm.cover.transfer;

import gregtech.api.util.GTTransferUtils;
import gregtech.api.util.ItemStackHashStrategy;
import gregtech.common.covers.filter.ItemFilterContainer;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import java.util.Map;

public class ItemTransfer {
    private ItemTransfer() { }

    public static Map<ItemStack, TypeItemInfo> countByType(IItemHandler inventory, ItemFilterContainer filter) {
        var result = new Object2ObjectOpenCustomHashMap<ItemStack, TypeItemInfo>(ItemStackHashStrategy.comparingAllButCount());

        for (var srcIndex = 0; srcIndex < inventory.getSlots(); srcIndex++) {
            var itemStack = inventory.getStackInSlot(srcIndex);
            if (itemStack.isEmpty()) continue;

            var filterSlot = filter.matchItemStack(itemStack);
            if (filterSlot == null) continue;

            var itemInfo = result.computeIfAbsent(itemStack.copy(), s -> new TypeItemInfo(s, filterSlot, new IntArrayList(), 0));
            itemInfo.totalCount += itemStack.getCount();
            itemInfo.slots.add(srcIndex);
        }

        return result;
    }

    // Groups by the filter slot an item matches, so items accepted by the same filter entry share one amount
    public static Map<Object, GroupItemInfo> countByMatchSlot(IItemHandler inventory, ItemFilterContainer filter) {
        var result = new Object2ObjectOpenHashMap<Object, GroupItemInfo>();

        for (var srcIndex = 0; srcIndex < inventory.getSlots(); srcIndex++) {
            var itemStack = inventory.getStackInSlot(srcIndex);
            if (itemStack.isEmpty()) continue;

            var filterSlot = filter.matchItemStack(itemStack);
            if (filterSlot == null) continue;

            var itemInfo = result.computeIfAbsent(filterSlot, s -> new GroupItemInfo(s, 0));
            itemInfo.totalCount += itemStack.getCount();
        }

        return result;
    }

    public static int moveAny(IItemHandler sourceInventory, IItemHandler targetInventory, ItemFilterContainer filter, int maxTransferAmount) {
        var itemsLeftToTransfer = maxTransferAmount;

        for (var srcIndex = 0; srcIndex < sourceInventory.getSlots(); srcIndex++) {
            var sourceStack = sourceInventory.extractItem(srcIndex, itemsLeftToTransfer, true);
            if (sourceStack.isEmpty() || !filter.testItemStack(sourceStack)) continue;

            itemsLeftToTransfer -= moveFromSlot(sourceInventory, targetInventory, srcIndex, sourceStack);
            if (itemsLeftToTransfer == 0) break;
        }

        return maxTransferAmount - itemsLeftToTransfer;
    }

    public static int moveByGroup(IItemHandler sourceInventory, IItemHandler targetInventory, Map<Object, GroupItemInfo> itemInfos, ItemFilterContainer filter, int maxTransferAmount) {
        var itemsLeftToTransfer = maxTransferAmount;

        for (var srcIndex = 0; srcIndex < sourceInventory.getSlots(); srcIndex++) {
            var itemStack = sourceInventory.getStackInSlot(srcIndex);
            if (itemStack.isEmpty()) continue;

            var filterSlot = filter.matchItemStack(itemStack);
            if (filterSlot == null || !itemInfos.containsKey(filterSlot)) continue;

            var itemInfo = itemInfos.get(filterSlot);
            var extractedStack = sourceInventory.extractItem(srcIndex, Math.min(itemInfo.totalCount, itemsLeftToTransfer), true);
            var moved = moveFromSlot(sourceInventory, targetInventory, srcIndex, extractedStack);
            itemsLeftToTransfer -= moved;
            itemInfo.totalCount -= moved;

            if (itemInfo.totalCount == 0) {
                itemInfos.remove(filterSlot);
                if (itemInfos.isEmpty()) break;
            }

            if (itemsLeftToTransfer == 0) break;
        }

        return maxTransferAmount - itemsLeftToTransfer;
    }

    // All or nothing: moves exactly totalCount items of one type, or nothing if either side can't take part
    public static boolean moveExact(IItemHandler sourceInventory, IItemHandler targetInventory, TypeItemInfo itemInfo) {
        var resultStack = itemInfo.itemStack.copy();

        var totalExtractedCount = extractFromSlots(sourceInventory, resultStack, itemInfo.slots, itemInfo.totalCount, true);
        if (totalExtractedCount != itemInfo.totalCount) return false;

        resultStack.setCount(totalExtractedCount);
        var remainder = GTTransferUtils.insertItem(targetInventory, resultStack, true);
        if (!remainder.isEmpty()) return false;

        GTTransferUtils.insertItem(targetInventory, resultStack, false);
        extractFromSlots(sourceInventory, resultStack, itemInfo.slots, itemInfo.totalCount, false);

        return true;
    }

    // Moves what the target accepts of a simulated extraction and returns how many items moved
    private static int moveFromSlot(IItemHandler sourceInventory, IItemHandler targetInventory, int srcIndex, ItemStack simulatedStack) {
        var remainder = GTTransferUtils.insertItem(targetInventory, simulatedStack, true);
        var amountToInsert = simulatedStack.getCount() - remainder.getCount();
        if (amountToInsert <= 0) return 0;

        var extractedStack = sourceInventory.extractItem(srcIndex, amountToInsert, false);
        if (extractedStack.isEmpty()) return 0;

        GTTransferUtils.insertItem(targetInventory, extractedStack, false);
        return extractedStack.getCount();
    }

    private static int extractFromSlots(IItemHandler inventory, ItemStack matchStack, IntList slots, int totalToExtract, boolean simulate) {
        var remaining = totalToExtract;
        for (var i = 0; i < slots.size(); i++) {
            var extracted = inventory.extractItem(slots.getInt(i), remaining, simulate);
            if (!extracted.isEmpty() && ItemStack.areItemsEqual(matchStack, extracted) && ItemStack.areItemStackTagsEqual(matchStack, extracted)) {
                remaining -= extracted.getCount();
            }
            if (remaining == 0) break;
        }

        // How many items were extracted
        return totalToExtract - remaining;
    }

    public static class TypeItemInfo {
        public final ItemStack itemStack;
        public final Object filterSlot;
        public final IntList slots;
        public int totalCount;

        public TypeItemInfo(ItemStack itemStack, Object filterSlot, IntList slots, int totalCount) {
            this.itemStack = itemStack;
            this.filterSlot = filterSlot;
            this.slots = slots;
            this.totalCount = totalCount;
        }
    }

    public static class GroupItemInfo {
        public final Object filterSlot;
        public int totalCount;

        public GroupItemInfo(Object filterSlot, int totalCount) {
            this.filterSlot = filterSlot;
            this.totalCount = totalCount;
        }
    }
}
