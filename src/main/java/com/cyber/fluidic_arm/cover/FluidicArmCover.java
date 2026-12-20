package com.cyber.fluidic_arm.cover;

import codechicken.lib.raytracer.CuboidRayTraceResult;
import codechicken.lib.render.CCRenderState;
import codechicken.lib.render.pipeline.IVertexOperation;
import codechicken.lib.vec.Cuboid6;
import codechicken.lib.vec.Matrix4;
import com.cyber.fluidic_arm.cover.transfer.FluidTransfer;
import com.cyber.fluidic_arm.cover.transfer.ItemTransfer;
import com.cyber.fluidic_arm.cover.ui.FluidicArmUI;
import com.google.common.math.IntMath;
import gregtech.api.capability.GregtechTileCapabilities;
import gregtech.api.capability.IControllable;
import gregtech.api.capability.impl.FluidHandlerDelegate;
import gregtech.api.capability.impl.ItemHandlerDelegate;
import gregtech.api.cover.CoverBase;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverWithUI;
import gregtech.api.cover.CoverableView;
import gregtech.api.gui.ModularUI;
import gregtech.api.util.GTTransferUtils;
import gregtech.client.renderer.texture.Textures;
import gregtech.client.renderer.texture.cube.SimpleSidedCubeRenderer;
import gregtech.common.covers.CoverConveyor.ConveyorMode;
import gregtech.common.covers.CoverPump.BucketMode;
import gregtech.common.covers.CoverPump.PumpMode;
import gregtech.common.covers.ManualImportExportMode;
import gregtech.common.covers.TransferMode;
import gregtech.common.covers.filter.FluidFilterContainer;
import gregtech.common.covers.filter.ItemFilterContainer;
import gregtech.common.covers.filter.SmartItemFilter;
import gregtech.common.pipelike.itempipe.net.ItemNetHandler;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import java.util.Map;

public class FluidicArmCover extends CoverBase implements CoverWithUI, ITickable, IControllable {
    private static final Capability<IItemHandler> ITEM_HANDLER = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
    private static final Capability<IFluidHandler> FLUID_HANDLER = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;

    // region Fields

    public final int tier;
    public final int maxItemTransferRate;
    public final int maxFluidTransferRate;

    private boolean isWorkingAllowed = true;
    private ManualImportExportMode manualImportExportMode = ManualImportExportMode.DISABLED;

    // Robotic Arm
    private int transferRate;
    private ConveyorMode conveyorMode = ConveyorMode.EXPORT;
    private TransferMode transferMode = TransferMode.TRANSFER_ANY;
    private final ItemFilterContainer itemFilterContainer;
    private CoverableItemHandlerWrapper itemHandlerWrapper;

    // Fluid Regulator
    private int fluidTransferRate;
    private PumpMode pumpMode = PumpMode.EXPORT;
    private BucketMode bucketMode = BucketMode.MILLI_BUCKET;
    private TransferMode fluidTransferMode = TransferMode.TRANSFER_ANY;
    private int fluidTransferAmount;
    private final FluidFilterContainer fluidFilterContainer;
    private CoverableFluidHandlerWrapper fluidHandlerWrapper;

    // Budgets start empty and are refilled every second, so a freshly placed or loaded cover waits for the first refill
    private int itemsLeftToTransferLastSecond;
    private int itemsTransferBuffered;
    private int fluidLeftToTransferLastSecond;

    // endregion

    public FluidicArmCover(CoverDefinition definition, CoverableView coverableView, EnumFacing attachedSide, int tier) {
        super(definition, coverableView, attachedSide);
        this.tier = tier;

        this.maxItemTransferRate = FARates.itemTransferRate(tier);
        this.transferRate = maxItemTransferRate;
        this.itemFilterContainer = new ItemFilterContainer(this);

        this.maxFluidTransferRate = FARates.fluidTransferRate(tier);
        this.fluidTransferRate = maxFluidTransferRate;
        this.fluidFilterContainer = new FluidFilterContainer(this, () -> fluidTransferMode != TransferMode.TRANSFER_ANY, maxFluidTransferRate * 100);
    }

    // region Lifecycle

    @Override
    public boolean canAttach(@Nonnull CoverableView coverable, @Nonnull EnumFacing side) {
        var itemHandler = coverable.getCapability(ITEM_HANDLER, side);
        var fluidHandler = coverable.getCapability(FLUID_HANDLER, side);

        var supportsItems = itemHandler != null && itemHandler.getSlots() > 0;
        var supportsFluids = fluidHandler != null && fluidHandler.getTankProperties().length > 0;
        return supportsItems && supportsFluids;
    }

    @Override
    public boolean canInteractWithOutputSide() {
        return true;
    }

    @Override
    public void onRemoval() {
        dropInventoryContents(itemFilterContainer.getFilterInventory());
        dropInventoryContents(fluidFilterContainer.getFilterInventory());
    }

    @Nonnull
    @Override
    public EnumActionResult onScrewdriverClick(@Nonnull EntityPlayer player, @Nonnull EnumHand hand, @Nonnull CuboidRayTraceResult hitResult) {
        if (!getWorld().isRemote) {
            openUI((EntityPlayerMP) player);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ModularUI createUI(EntityPlayer player) {
        return FluidicArmUI.create(this, player);
    }

    // endregion

    // region Ticking

    @Override
    public void update() {
        var timer = getOffsetTimer();

        if (isWorkingAllowed) {
            if (timer % 5 == 0 && itemsLeftToTransferLastSecond > 0) {
                itemsLeftToTransferLastSecond -= doTransferItems(itemsLeftToTransferLastSecond);
            }

            if (fluidLeftToTransferLastSecond > 0) {
                fluidLeftToTransferLastSecond -= doTransferFluids(fluidLeftToTransferLastSecond);
            }
        }

        if (timer % 20 == 0) {
            itemsLeftToTransferLastSecond = transferRate;
            fluidLeftToTransferLastSecond = fluidTransferRate;
        }
    }

    // endregion

    // region Item Transfer Logic

    private int doTransferItems(int maxTransferAmount) {
        var adjacent = getAdjacentCapability(ITEM_HANDLER);
        var own = getOwnCapability(ITEM_HANDLER);
        if (adjacent == null || own == null) return 0;

        return switch (conveyorMode) {
            case IMPORT -> doTransferItemsInternal(adjacent, own, maxTransferAmount);
            case EXPORT -> doTransferItemsInternal(own, adjacent, maxTransferAmount);
        };
    }

    private int doTransferItemsInternal(IItemHandler sourceInventory, IItemHandler targetInventory, int maxTransferAmount) {
        // An item pipe network has no contents to compare against, so it can't be kept at an exact amount
        if (transferMode == TransferMode.KEEP_EXACT && targetInventory instanceof ItemNetHandler) return 0;

        return switch (transferMode) {
            case TRANSFER_ANY -> ItemTransfer.moveAny(sourceInventory, targetInventory, itemFilterContainer, maxTransferAmount);
            case TRANSFER_EXACT -> doTransferExactItems(sourceInventory, targetInventory, maxTransferAmount);
            case KEEP_EXACT -> doKeepExactItems(sourceInventory, targetInventory, maxTransferAmount);
        };
    }

    private int doTransferExactItems(IItemHandler sourceInventory, IItemHandler targetInventory, int maxTransferAmount) {
        var sourceItemAmounts = countExactBatches(sourceInventory, maxTransferAmount);
        var itemsLeftToTransfer = maxTransferAmount;

        for (var itemInfo : sourceItemAmounts.values()) {
            if (itemsLeftToTransfer <= 0) break;

            var batchSize = itemInfo.totalCount;
            if (batchSize <= 0) continue;

            // can't afford a full batch yet, bank the leftover budget and stop
            if (itemsLeftToTransfer + itemsTransferBuffered < batchSize) {
                itemsTransferBuffered += itemsLeftToTransfer;
                itemsLeftToTransfer = 0;
                break;
            }

            // all-or-nothing move; if the target can't take the full batch, keep the buffer and try the next type
            if (!ItemTransfer.moveExact(sourceInventory, targetInventory, itemInfo)) continue;

            itemsLeftToTransfer -= batchSize - Math.min(itemsTransferBuffered, batchSize);
            itemsTransferBuffered = 0;
        }

        return maxTransferAmount - itemsLeftToTransfer;
    }

    // Sets each matched type's count to its filter amount; types with fewer items than that are dropped
    private Map<ItemStack, ItemTransfer.TypeItemInfo> countExactBatches(IItemHandler sourceInventory, int maxTransferAmount) {
        var sourceItemAmounts = ItemTransfer.countByType(sourceInventory, itemFilterContainer);

        var iterator = sourceItemAmounts.values().iterator();
        while (iterator.hasNext()) {
            var sourceInfo = iterator.next();
            var itemToMoveAmount = getFilteredItemAmount(sourceInfo.filterSlot, sourceInfo.totalCount, maxTransferAmount);
            if (sourceInfo.totalCount >= itemToMoveAmount) {
                sourceInfo.totalCount = itemToMoveAmount;
            } else {
                iterator.remove();
            }
        }

        return sourceItemAmounts;
    }

    private int doKeepExactItems(IItemHandler sourceInventory, IItemHandler targetInventory, int maxTransferAmount) {
        var targetItemAmounts = ItemTransfer.countByMatchSlot(targetInventory, itemFilterContainer);
        var sourceItemAmounts = ItemTransfer.countByMatchSlot(sourceInventory, itemFilterContainer);

        var iterator = sourceItemAmounts.values().iterator();
        while (iterator.hasNext()) {
            var sourceInfo = iterator.next();
            var itemToKeepAmount = getFilteredItemAmount(sourceInfo.filterSlot, sourceInfo.totalCount, sourceInfo.totalCount);

            var targetInfo = targetItemAmounts.get(sourceInfo.filterSlot);
            var itemAmount = targetInfo == null ? 0 : targetInfo.totalCount;
            if (itemAmount < itemToKeepAmount) {
                sourceInfo.totalCount = itemToKeepAmount - itemAmount;
            } else {
                iterator.remove();
            }
        }

        return ItemTransfer.moveByGroup(sourceInventory, targetInventory, sourceItemAmounts, itemFilterContainer, maxTransferAmount);
    }

    // A smart filter gives the amount per recipe; the stack size multiplies it, limited by what is available and the budget
    private int getFilteredItemAmount(Object filterSlot, int available, int budget) {
        var amount = itemFilterContainer.getSlotTransferLimit(filterSlot);
        var multiplier = itemFilterContainer.getTransferStackSize();

        var isSmartFilter = itemFilterContainer.getFilterWrapper().getItemFilter() instanceof SmartItemFilter;
        if (!isSmartFilter || multiplier <= 1 || amount <= 0 || amount * 2 > available) return amount;

        return amount * Math.min(multiplier, Math.max(1, budget / amount));
    }

    // endregion

    // region Fluid Transfer Logic

    private int doTransferFluids(int transferLimit) {
        var adjacent = getAdjacentCapability(FLUID_HANDLER);
        var own = getOwnCapability(FLUID_HANDLER);
        if (adjacent == null || own == null) return 0;

        return switch (pumpMode) {
            case IMPORT -> doTransferFluidsInternal(adjacent, own, transferLimit);
            case EXPORT -> doTransferFluidsInternal(own, adjacent, transferLimit);
        };
    }

    private int doTransferFluidsInternal(IFluidHandler source, IFluidHandler target, int transferLimit) {
        return switch (fluidTransferMode) {
            case TRANSFER_ANY -> GTTransferUtils.transferFluids(source, target, transferLimit, fluidFilterContainer::testFluidStack);
            case TRANSFER_EXACT -> doTransferExactFluids(source, target, transferLimit);
            case KEEP_EXACT -> doKeepExactFluids(source, target, transferLimit);
        };
    }

    private int doTransferExactFluids(IFluidHandler source, IFluidHandler target, int transferLimit) {
        var fluidLeftToTransfer = transferLimit;

        for (var tank : source.getTankProperties()) {
            var sourceFluid = tank.getContents();
            if (sourceFluid == null || sourceFluid.amount <= 0 || !fluidFilterContainer.testFluidStack(sourceFluid)) continue;

            var supplyAmount = getFilteredFluidAmount(sourceFluid);
            if (supplyAmount <= 0) continue;
            if (fluidLeftToTransfer < supplyAmount) break;

            if (GTTransferUtils.transferExactFluidStack(source, target, FluidTransfer.withAmount(sourceFluid, supplyAmount))) {
                fluidLeftToTransfer -= supplyAmount;
            }

            if (fluidLeftToTransfer == 0) break;
        }

        return transferLimit - fluidLeftToTransfer;
    }

    private int doKeepExactFluids(IFluidHandler source, IFluidHandler target, int transferLimit) {
        var sourceAmounts = FluidTransfer.enumerateDistinctFluids(source, FluidTransfer.TransferDirection.EXTRACT, fluidFilterContainer::testFluidStack);
        var targetAmounts = FluidTransfer.enumerateDistinctFluids(target, FluidTransfer.TransferDirection.INSERT, fluidFilterContainer::testFluidStack);

        var fluidLeftToTransfer = transferLimit;

        for (var fluid : sourceAmounts.keySet()) {
            if (fluidLeftToTransfer <= 0) break;

            var amountToKeep = getFilteredFluidAmount(fluid);
            var amountInTarget = targetAmounts.getInt(fluid);
            if (amountInTarget >= amountToKeep) continue;

            fluidLeftToTransfer -= FluidTransfer.moveUpTo(source, target, fluid, Math.min(fluidLeftToTransfer, amountToKeep - amountInTarget));
        }

        return transferLimit - fluidLeftToTransfer;
    }

    private int getFilteredFluidAmount(FluidStack fluid) {
        var filter = fluidFilterContainer.getFilterWrapper().getFluidFilter();
        return filter != null ? filter.getFluidTransferLimit(fluid) : fluidTransferAmount;
    }

    // endregion

    // region Capabilities

    private @Nullable <T> T getOwnCapability(Capability<T> capability) {
        return getCoverableView().getCapability(capability, getAttachedSide());
    }

    private @Nullable <T> T getAdjacentCapability(Capability<T> capability) {
        var neighbor = getNeighbor(getAttachedSide());
        return neighbor == null ? null : neighbor.getCapability(capability, getAttachedSide().getOpposite());
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, T defaultValue) {
        if (capability == ITEM_HANDLER) {
            return defaultValue == null ? null : ITEM_HANDLER.cast(wrapItemHandler((IItemHandler) defaultValue));
        }

        if (capability == FLUID_HANDLER) {
            return defaultValue == null ? null : FLUID_HANDLER.cast(wrapFluidHandler((IFluidHandler) defaultValue));
        }

        if (capability == GregtechTileCapabilities.CAPABILITY_CONTROLLABLE) {
            return GregtechTileCapabilities.CAPABILITY_CONTROLLABLE.cast(this);
        }

        return defaultValue;
    }

    private IItemHandler wrapItemHandler(IItemHandler delegate) {
        if (itemHandlerWrapper == null || itemHandlerWrapper.delegate != delegate) {
            itemHandlerWrapper = new CoverableItemHandlerWrapper(delegate);
        }

        return itemHandlerWrapper;
    }

    private IFluidHandler wrapFluidHandler(IFluidHandler delegate) {
        if (fluidHandlerWrapper == null || fluidHandlerWrapper.delegate != delegate) {
            fluidHandlerWrapper = new CoverableFluidHandlerWrapper(delegate);
        }

        return fluidHandlerWrapper;
    }

    private class CoverableItemHandlerWrapper extends ItemHandlerDelegate {
        public CoverableItemHandlerWrapper(IItemHandler delegate) {
            super(delegate);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (conveyorMode == ConveyorMode.EXPORT && manualImportExportMode == ManualImportExportMode.DISABLED) return stack;
            if (manualImportExportMode == ManualImportExportMode.FILTERED && !itemFilterContainer.testItemStack(stack)) return stack;

            return super.insertItem(slot, stack, simulate);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (conveyorMode == ConveyorMode.IMPORT && manualImportExportMode == ManualImportExportMode.DISABLED) return ItemStack.EMPTY;
            if (manualImportExportMode != ManualImportExportMode.FILTERED) return super.extractItem(slot, amount, simulate);

            var result = super.extractItem(slot, amount, true);
            if (result.isEmpty() || !itemFilterContainer.testItemStack(result)) return ItemStack.EMPTY;
            return simulate ? result : super.extractItem(slot, amount, false);
        }
    }

    private class CoverableFluidHandlerWrapper extends FluidHandlerDelegate {
        public CoverableFluidHandlerWrapper(IFluidHandler delegate) {
            super(delegate);
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            if (pumpMode == PumpMode.EXPORT && manualImportExportMode == ManualImportExportMode.DISABLED) return 0;
            if (manualImportExportMode == ManualImportExportMode.FILTERED && !fluidFilterContainer.testFluidStack(resource)) return 0;

            return super.fill(resource, doFill);
        }

        @Nullable
        @Override
        public FluidStack drain(FluidStack resource, boolean doDrain) {
            if (pumpMode == PumpMode.IMPORT && manualImportExportMode == ManualImportExportMode.DISABLED) return null;
            if (manualImportExportMode == ManualImportExportMode.FILTERED && !fluidFilterContainer.testFluidStack(resource)) return null;

            return super.drain(resource, doDrain);
        }

        @Nullable
        @Override
        public FluidStack drain(int maxDrain, boolean doDrain) {
            if (pumpMode == PumpMode.IMPORT && manualImportExportMode == ManualImportExportMode.DISABLED) return null;
            if (manualImportExportMode != ManualImportExportMode.FILTERED) return super.drain(maxDrain, doDrain);

            var result = super.drain(maxDrain, false);
            if (result == null || result.amount <= 0 || !fluidFilterContainer.testFluidStack(result)) return null;
            return doDrain ? super.drain(maxDrain, true) : result;
        }
    }

    // endregion

    // region Shared Accessors

    @Override
    public boolean isWorkingEnabled() {
        return isWorkingAllowed;
    }

    @Override
    public void setWorkingEnabled(boolean isWorkingAllowed) {
        this.isWorkingAllowed = isWorkingAllowed;
        markDirty();
    }

    public ManualImportExportMode getManualImportExportMode() {
        return manualImportExportMode;
    }

    public void setManualImportExportMode(ManualImportExportMode manualImportExportMode) {
        this.manualImportExportMode = manualImportExportMode;
        markDirty();
    }

    // endregion

    // region Robotic Arm Accessors

    public int getTransferRate() {
        return transferRate;
    }

    public void setTransferRate(int transferRate) {
        this.transferRate = MathHelper.clamp(transferRate, 1, maxItemTransferRate);
        markDirty();
    }

    public void adjustTransferRate(int amount) {
        setTransferRate(transferRate + amount);
    }

    public ConveyorMode getConveyorMode() {
        return conveyorMode;
    }

    public void setConveyorMode(ConveyorMode conveyorMode) {
        this.conveyorMode = conveyorMode;
        writeCustomData(FADataCodes.UPDATE_CONVEYOR_MODE, buf -> buf.writeEnumValue(conveyorMode));
        markDirty();
    }

    public TransferMode getTransferMode() {
        return transferMode;
    }

    public void setTransferMode(TransferMode transferMode) {
        this.transferMode = transferMode;
        itemFilterContainer.setMaxStackSize(transferMode.maxStackSize);
        markDirty();
    }

    public ItemFilterContainer getItemFilterContainer() {
        return itemFilterContainer;
    }

    public boolean shouldShowStackSize() {
        return transferMode != TransferMode.TRANSFER_ANY && itemFilterContainer.showGlobalTransferLimitSlider();
    }

    // endregion

    // region Fluid Regulator Accessors

    public int getFluidTransferRate() {
        return fluidTransferRate;
    }

    public void setFluidTransferRate(int fluidTransferRate) {
        this.fluidTransferRate = MathHelper.clamp(fluidTransferRate, 1, maxFluidTransferRate);
        markDirty();
    }

    public void adjustFluidTransferRate(int amount) {
        setFluidTransferRate(IntMath.saturatedAdd(fluidTransferRate, fromDisplayedFluidAmount(amount)));
    }

    public PumpMode getPumpMode() {
        return pumpMode;
    }

    public void setPumpMode(PumpMode pumpMode) {
        this.pumpMode = pumpMode;
        markDirty();
    }

    public BucketMode getBucketMode() {
        return bucketMode;
    }

    public void setBucketMode(BucketMode bucketMode) {
        this.bucketMode = bucketMode;

        // Bucket mode shows whole buckets, so round down, keeping at least one bucket per second
        if (bucketMode == BucketMode.BUCKET) {
            setFluidTransferRate(Math.max(fluidTransferRate / 1000, 1) * 1000);
            setFluidTransferAmount(fluidTransferAmount / 1000 * 1000);
        }

        markDirty();
    }

    public TransferMode getFluidTransferMode() {
        return fluidTransferMode;
    }

    public void setFluidTransferMode(TransferMode fluidTransferMode) {
        this.fluidTransferMode = fluidTransferMode;
        markDirty();
    }

    public int getFluidTransferAmount() {
        return fluidTransferAmount;
    }

    public void setFluidTransferAmount(int fluidTransferAmount) {
        this.fluidTransferAmount = MathHelper.clamp(fluidTransferAmount, 0, getMaxFluidTransferAmount());
        markDirty();
    }

    public void adjustFluidTransferAmount(int amount) {
        setFluidTransferAmount(IntMath.saturatedAdd(fluidTransferAmount, fromDisplayedFluidAmount(amount)));
    }

    // Transfer Exact moves at most one second's worth at a time; Keep Exact can hold any amount
    public int getMaxFluidTransferAmount() {
        return fluidTransferMode == TransferMode.TRANSFER_EXACT ? maxFluidTransferRate : Integer.MAX_VALUE;
    }

    public FluidFilterContainer getFluidFilterContainer() {
        return fluidFilterContainer;
    }

    public boolean shouldShowFluidTransferAmount() {
        return fluidTransferMode != TransferMode.TRANSFER_ANY && fluidFilterContainer.getFilterWrapper().getFluidFilter() == null;
    }

    // The UI shows fluid amounts in buckets or millibuckets, following the bucket mode
    public int toDisplayedFluidAmount(int millibuckets) {
        return millibuckets / bucketMultiplier();
    }

    public int fromDisplayedFluidAmount(int displayedAmount) {
        return IntMath.saturatedMultiply(displayedAmount, bucketMultiplier());
    }

    private int bucketMultiplier() {
        return bucketMode == BucketMode.BUCKET ? 1000 : 1;
    }

    // endregion

    // region Sync and NBT

    @Override
    public void readCustomData(int discriminator, @Nonnull PacketBuffer buf) {
        if (discriminator == FADataCodes.UPDATE_CONVEYOR_MODE) {
            conveyorMode = buf.readEnumValue(ConveyorMode.class);
            scheduleRenderUpdate();
        }
    }

    @Override
    public void writeInitialSyncData(@Nonnull PacketBuffer buf) {
        super.writeInitialSyncData(buf);
        buf.writeEnumValue(conveyorMode);
    }

    @Override
    public void readInitialSyncData(@Nonnull PacketBuffer buf) {
        super.readInitialSyncData(buf);
        conveyorMode = buf.readEnumValue(ConveyorMode.class);
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("WorkingAllowed", isWorkingAllowed);
        tag.setInteger("ManualImportExportMode", manualImportExportMode.ordinal());

        tag.setInteger("TransferRate", transferRate);
        tag.setInteger("ConveyorMode", conveyorMode.ordinal());
        tag.setInteger("TransferMode", transferMode.ordinal());
        tag.setTag("ItemFilter", itemFilterContainer.serializeNBT());

        tag.setInteger("FluidTransferRate", fluidTransferRate);
        tag.setInteger("PumpMode", pumpMode.ordinal());
        tag.setInteger("BucketMode", bucketMode.ordinal());
        tag.setInteger("FluidTransferMode", fluidTransferMode.ordinal());
        tag.setInteger("FluidTransferAmount", fluidTransferAmount);
        tag.setTag("FluidFilter", fluidFilterContainer.serializeNBT());
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound tag) {
        super.readFromNBT(tag);
        isWorkingAllowed = !tag.hasKey("WorkingAllowed") || tag.getBoolean("WorkingAllowed");
        manualImportExportMode = readEnum(tag, "ManualImportExportMode", ManualImportExportMode.values(), ManualImportExportMode.DISABLED);

        transferRate = readInt(tag, "TransferRate", 1, maxItemTransferRate, maxItemTransferRate);
        conveyorMode = readEnum(tag, "ConveyorMode", ConveyorMode.values(), ConveyorMode.EXPORT);
        transferMode = readEnum(tag, "TransferMode", TransferMode.values(), TransferMode.TRANSFER_ANY);
        itemFilterContainer.deserializeNBT(tag.getCompoundTag("ItemFilter"));

        fluidTransferRate = readInt(tag, "FluidTransferRate", 1, maxFluidTransferRate, maxFluidTransferRate);
        pumpMode = readEnum(tag, "PumpMode", PumpMode.values(), PumpMode.EXPORT);
        bucketMode = readEnum(tag, "BucketMode", BucketMode.values(), BucketMode.MILLI_BUCKET);
        fluidTransferMode = readEnum(tag, "FluidTransferMode", TransferMode.values(), TransferMode.TRANSFER_ANY);
        fluidTransferAmount = readInt(tag, "FluidTransferAmount", 0, Integer.MAX_VALUE, 0);
        fluidFilterContainer.deserializeNBT(tag.getCompoundTag("FluidFilter"));
    }

    // Missing or out of range values (older versions, edited NBT) fall back instead of crashing the load
    private static <T extends Enum<T>> T readEnum(NBTTagCompound tag, String key, T[] values, T fallback) {
        var ordinal = tag.getInteger(key);
        return tag.hasKey(key) && ordinal >= 0 && ordinal < values.length ? values[ordinal] : fallback;
    }

    private static int readInt(NBTTagCompound tag, String key, int min, int max, int fallback) {
        return tag.hasKey(key) ? MathHelper.clamp(tag.getInteger(key), min, max) : fallback;
    }

    // endregion

    // region Rendering

    @Override
    public void renderCover(@Nonnull CCRenderState renderState, @Nonnull Matrix4 translation, IVertexOperation[] pipeline, @Nonnull Cuboid6 plateBox, @Nonnull BlockRenderLayer layer) {
        var overlay = conveyorMode == ConveyorMode.EXPORT ? Textures.PUMP_OVERLAY : Textures.PUMP_OVERLAY_INVERTED;
        overlay.renderSided(getAttachedSide(), plateBox, renderState, pipeline, translation);
    }

    @Nonnull
    @Override
    @SideOnly(Side.CLIENT)
    protected TextureAtlasSprite getPlateSprite() {
        return Textures.VOLTAGE_CASINGS[tier].getSpriteOnSide(SimpleSidedCubeRenderer.RenderSide.SIDE);
    }

    // endregion
}
