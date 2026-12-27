package biggerreactorsrework.machine.tiles;

import biggerreactorsrework.machine.recipe.ReprocessingRecipe;
import biggerreactorsrework.machine.recipe.ReprocessingRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
//? if =26.1.2 || =26.3 {
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
//?} else if =1.21.1 {
/*import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
*/
//?}
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.capabilities.Capabilities;
import biggerreactorsrework.core.transfer.SimpleEnergyStore;
import biggerreactorsrework.core.transfer.EnergyStore;
import biggerreactorsrework.core.transfer.ItemSlots;
import net.neoforged.neoforge.fluids.FluidStack;
import biggerreactorsrework.core.transfer.FluidTanks;
import biggerreactorsrework.core.transfer.SimpleTank;
import biggerreactorsrework.BiggerReactors;
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import biggerreactorsrework.BiggerReactors;
*/
//?}
import biggerreactorsrework.Config;
import biggerreactorsrework.api.WorkHandler;
import biggerreactorsrework.audio.MachineAudio;
import biggerreactorsrework.audio.MachineAudioState;
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.containers.IndustrialProcessorContainer;
import biggerreactorsrework.machine.side.RelativeFace;
import biggerreactorsrework.machine.side.SideConfiguration;
import biggerreactorsrework.machine.side.SideRoute;
import biggerreactorsrework.machine.side.SideRules;
import biggerreactorsrework.machine.side.Transmission;
import biggerreactorsrework.machine.state.IndustrialProcessorState;
import biggerreactorsrework.machine.state.ProcessorDisplay;
import biggerreactorsrework.machine.state.SmoothedLevel;
import biggerreactorsrework.machine.tiles.impl.IndustrialProcessorItemHandler;
import biggerreactorsrework.items.ingots.BlutoniumIngot;
import biggerreactorsrework.core.client.gui.api.IHasUpdatableState;
import biggerreactorsrework.core.debug.DebugTool;
import biggerreactorsrework.core.registry.CapabilityRegistration;
import biggerreactorsrework.core.registry.RegisterCapability;
import biggerreactorsrework.core.registry.RegisterTile;

import javax.annotation.Nonnull;
//? if =26.1.2 || =26.3 {
import javax.annotation.Nullable;

/**
 * Runs one processing recipe at a time, turning an input item and a liquid into an item or a liquid, using energy.
 * Each face is configured per material (items, liquids, energy) and can pull and push items and liquids by itself.
 */
// Modified 2026-10-27: industrial processing with independent item/fluid products and legacy saves.
public class IndustrialProcessorTile extends BlockEntity implements MenuProvider, IHasUpdatableState<IndustrialProcessorState>, biggerreactorsrework.core.transfer.TransferSnapshots {

    @RegisterTile("industrial_processor")
//?} else if =1.21.1 {
/*import javax.annotation.Nullable;

/^*
 * Runs one processing recipe at a time, turning an input item and a liquid into an item or a liquid, using energy.
 * Each face is configured per material (items, liquids, energy) and can pull and push items and liquids by itself.
 ^/
// Modified 2026-10-27: industrial processing with independent item/fluid products and legacy saves.
public class IndustrialProcessorTile extends BlockEntity implements MenuProvider, IHasUpdatableState<IndustrialProcessorState> {

    @RegisterTile("industrial_processor")
*/
//?}
    public static final RegisterTile.Producer<IndustrialProcessorTile> SUPPLIER = new RegisterTile.Producer<>(IndustrialProcessorTile::new);

//? if =26.1.2 || =26.3 {
    @RegisterCapability
    private static final CapabilityRegistration ITEM_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.Item.BLOCK, IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) -> biggerreactorsrework.core.transfer.Transfer.exposeItems(tile.itemHandlerFor(side), tile));
    @RegisterCapability
    private static final CapabilityRegistration ENERGY_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.Energy.BLOCK,
            IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) ->
                    side == null ? null : biggerreactorsrework.core.transfer.Transfer.exposeEnergy(tile.energyFor(side), tile));
    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.Fluid.BLOCK, IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) -> biggerreactorsrework.core.transfer.Transfer.exposeFluids(tile.fluidFor(side), tile));

//?} else if =1.21.1 {
/*    @RegisterCapability
    private static final CapabilityRegistration ITEM_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.ItemHandler.BLOCK, IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) -> tile.itemHandlerFor(side));
    @RegisterCapability
    private static final CapabilityRegistration ENERGY_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.EnergyStorage.BLOCK,
            IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) ->
                    side == null ? null : tile.energyFor(side));
    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.FluidHandler.BLOCK, IndustrialProcessorTile.class, (IndustrialProcessorTile tile, @Nullable Direction side) -> tile.fluidFor(side));

*/
//?}
    public final IndustrialProcessorState processorState = new IndustrialProcessorState(this);
    private WorkHandler workHandler = new WorkHandler(Config.CONFIG.IndustrialProcessor.TotalWorkTime);
    /**
     * The item handler.
     */
    private final IndustrialProcessorItemHandler itemHandler = new IndustrialProcessorItemHandler(this::setChanged);
    // Added 2026-11-01: award only a completed cyanite-to-blutonium operation.
    private final biggerreactorsrework.advancement.ReworkAdvancements.Reporter advancements = new biggerreactorsrework.advancement.ReworkAdvancements.Reporter();
    /**
     * The energy storage. Other blocks can only insert energy; the machine consumes it while working.
     */
//? if =26.1.2 || =26.3 {
    private final Battery energyStorage = new Battery();
    /**
     * The water tank.
     */
    private final SimpleTank fluidTank = new SimpleTank(Config.CONFIG.IndustrialProcessor.WaterTankCapacity, this::acceptsFluid) {
        @Override
//?} else if =1.21.1 {
/*    private final Battery energyStorage = new Battery();
    /^*
     * The water tank.
     ^/
    private final FluidTank fluidTank = new FluidTank(Config.CONFIG.IndustrialProcessor.WaterTankCapacity, this::acceptsFluid) {
        @Override
*/
//?}
        protected void onContentsChanged() {
            IndustrialProcessorTile.this.setChanged();
        }
//? if =26.1.2 || =26.3 {
    };
    /**
     * View of the input tank for liquid input sides: it only fills.
     */
    private final FluidTanks waterInput = new FluidTanks() {
        @Override
//?} else if =1.21.1 {
/*    };
    /^*
     * View of the input tank for liquid input sides: it only fills.
     ^/
    private final IFluidHandler waterInput = new IFluidHandler() {
        @Override
*/
//?}
        public int getTanks() {
            return fluidTank.getTanks();
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluidTank.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return fluidTank.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
            return fluidTank.isFluidValid(tank, stack);
        }

        @Override
        public int fill(@Nonnull FluidStack resource, @Nonnull FluidAction action) {
            return fluidTank.fill(resource, action);
        }

        @Nonnull
        @Override
        public FluidStack drain(@Nonnull FluidStack resource, @Nonnull FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, @Nonnull FluidAction action) {
            return FluidStack.EMPTY;
        }
    };
    /**
     * Which faces take or give each material.
     */
//? if =26.1.2 || =26.3 {
    private final SideConfiguration sides = new SideConfiguration(SideRules.INDUSTRIAL_PROCESSOR);
    /**
     * Automation: pull items from item input sides, push products through item output sides, pull liquid from
     * liquid input sides.
     */
    private final SimpleTank outputTank = new SimpleTank(Config.CONFIG.IndustrialProcessor.WaterTankCapacity) {
        @Override protected void onContentsChanged() { IndustrialProcessorTile.this.setChanged(); }
    };
    private final FluidTanks combinedFluids = fluidView(true,true);
    private FluidTanks fluidView(boolean input,boolean output) {
        return new FluidTanks() {
            public int getTanks(){return 2;}
//?} else if =1.21.1 {
/*    private final SideConfiguration sides = new SideConfiguration(SideRules.INDUSTRIAL_PROCESSOR);
    /^*
     * Automation: pull items from item input sides, push products through item output sides, pull liquid from
     * liquid input sides.
     ^/
    private final FluidTank outputTank = new FluidTank(Config.CONFIG.IndustrialProcessor.WaterTankCapacity) {
        @Override protected void onContentsChanged() { IndustrialProcessorTile.this.setChanged(); }
    };
    private final IFluidHandler combinedFluids = fluidView(true,true);
    private IFluidHandler fluidView(boolean input,boolean output) {
        return new IFluidHandler() {
            public int getTanks(){return 2;}
*/
//?}
            public FluidStack getFluidInTank(int tank){return (tank==0?fluidTank:outputTank).getFluid().copy();}
            public int getTankCapacity(int tank){return (tank==0?fluidTank:outputTank).getCapacity();}
            public boolean isFluidValid(int tank,FluidStack stack){return tank==0 && input && fluidTank.isFluidValid(stack);}
            public int fill(FluidStack stack,FluidAction action){return input?fluidTank.fill(stack,action):0;}
            public FluidStack drain(FluidStack stack,FluidAction action){return output?outputTank.drain(stack,action):FluidStack.EMPTY;}
            public FluidStack drain(int amount,FluidAction action){return output?outputTank.drain(amount,action):FluidStack.EMPTY;}
        };
    }
    // Added 2026-12-23: the side walls work like tanks for a container in hand; pipes keep the side routes.
//? if =26.1.2 || =26.3 {
    private final FluidTanks inputWall = tankWall(fluidTank, true), outputWall = tankWall(outputTank, false);
    private FluidTanks tankWall(SimpleTank tank, boolean fills) {
        return new FluidTanks() {
//?} else if =1.21.1 {
/*    private final IFluidHandler inputWall = tankWall(fluidTank, true), outputWall = tankWall(outputTank, false);
    private IFluidHandler tankWall(FluidTank tank, boolean fills) {
        return new IFluidHandler() {
*/
//?}
            public int getTanks(){return 1;}
            public FluidStack getFluidInTank(int index){return tank.getFluid().copy();}
            public int getTankCapacity(int index){return tank.getCapacity();}
            public boolean isFluidValid(int index,FluidStack stack){return fills && tank.isFluidValid(stack);}
            public int fill(FluidStack stack,FluidAction action){return fills?tank.fill(stack,action):0;}
            public FluidStack drain(FluidStack stack,FluidAction action){return tank.drain(stack,action);}
            public FluidStack drain(int amount,FluidAction action){return tank.drain(amount,action);}
        };
    }
    private boolean autoInput = false;
    private boolean autoInputFluid = false;
    /**
     * "Anti-cheat" item stack, to ensure players don't swap items mid-process.
     *
     * @see IndustrialProcessorTile#tick()
     */
//? if =26.1.2 || =26.3 {
    private ItemStack itemPresentLastTick = ItemStack.EMPTY;

    private record TransferState(ItemStack[] items, int energy, FluidStack input, FluidStack output) {
    }

    @Override
    public Object transferSnapshot() {
        return new TransferState(itemHandler.snapshot(), energyStorage.getEnergyStored(), fluidTank.getFluid().copy(), outputTank.getFluid().copy());
    }

    @Override
    public void restoreTransferSnapshot(Object snapshot) {
        if (snapshot instanceof TransferState state) {
            itemHandler.restore(state.items);
            energyStorage.set(state.energy);
            fluidTank.setFluid(state.input);
            outputTank.setFluid(state.output);
        }
    }

    public IndustrialProcessorTile(BlockEntityType<IndustrialProcessorTile> TYPE, BlockPos pos, BlockState state) {
//?} else if =1.21.1 {
/*    private ItemStack itemPresentLastTick = ItemStack.EMPTY;

    public IndustrialProcessorTile(BlockEntityType<IndustrialProcessorTile> TYPE, BlockPos pos, BlockState state) {
*/
//?}
        super(TYPE, pos, state);
        this.itemHandler.inputFilter(this::acceptsItem);
        this.updateState();
//? if =26.1.2 || =26.3 {
    }

    /**
     * Energy storage that only accepts energy from outside, with the configured transfer rate.
     */
    private final class Battery extends SimpleEnergyStore {
        Battery() {
//?} else if =1.21.1 {
/*    }

    /^*
     * Energy storage that only accepts energy from outside, with the configured transfer rate.
     ^/
    private final class Battery extends EnergyStorage {
        Battery() {
*/
//?}
            super(Config.CONFIG.IndustrialProcessor.EnergyTankCapacity, Config.CONFIG.IndustrialProcessor.TransferRate, 0);
        }

        // Modified 2026-10-30: persist positive external charging even while idle.
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = super.receiveEnergy(amount, simulate);
            if (!simulate && accepted > 0) IndustrialProcessorTile.this.setChanged();
            return accepted;
        }

        boolean consume(int amount) {
            if (this.energy < amount) {
                return false;
            }
            this.energy -= amount;
            return true;
        }

        void set(int energy) {
            this.energy = Mth.clamp(energy, 0, this.capacity);
        }
    }

    // ---------------------------------------------------------------- sides

    private Direction facing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(IndustrialProcessor.FACING) ? state.getValue(IndustrialProcessor.FACING) : Direction.NORTH;
    }

    public SideRoute route(RelativeFace face, Transmission transmission) {
        return this.sides.get(face, transmission);
    }

    private SideRoute route(Direction side, Transmission transmission) {
        return this.route(RelativeFace.of(this.facing(), side), transmission);
    }

    /**
     * Item handler of a world side, following its item route. The {@code null} side sees both slots (information tools).
     */
//? if =26.1.2 || =26.3 {
    @Nullable
    public ItemSlots itemHandlerFor(@Nullable Direction side) {
        if (side == null) {
//?} else if =1.21.1 {
/*    @Nullable
    public IItemHandler itemHandlerFor(@Nullable Direction side) {
        if (side == null) {
*/
//?}
            return this.itemHandler.pipeHandler();
        }
        SideRoute route = this.route(side, Transmission.ITEM);
        return this.itemHandler.sideHandler(route.insertsItems(), route.extractsItems());
    }

    /**
     * Liquid input on the configured faces; the {@code null} side sees the tank.
     */
//? if =26.1.2 || =26.3 {
    @Nullable
    public FluidTanks fluidFor(@Nullable Direction side) {
        if (side == null) return combinedFluids;
//?} else if =1.21.1 {
/*    @Nullable
    public IFluidHandler fluidFor(@Nullable Direction side) {
        if (side == null) return combinedFluids;
*/
//?}
        SideRoute route = this.route(side, Transmission.FLUID);
        return switch(route) {
            case FLUID_INPUT -> waterInput;
            case FLUID_OUTPUT -> fluidView(false,true);
            case FLUID_INPUT_OUTPUT -> combinedFluids;
            default -> null;
        };
    }

    /**
     * Energy input on the configured faces; the {@code null} side sees the storage, which never gives energy back.
     */
//? if =26.1.2 || =26.3 {
    @Nullable
    public EnergyStore energyBuffer() {
        return this.energyStorage;
    }

    public EnergyStore energyFor(@Nullable Direction side) {
        if (side == null || this.route(side, Transmission.ENERGY) == SideRoute.ENERGY_INPUT) {
//?} else if =1.21.1 {
/*    @Nullable
    public IEnergyStorage energyBuffer() {
        return this.energyStorage;
    }

    public IEnergyStorage energyFor(@Nullable Direction side) {
        if (side == null || this.route(side, Transmission.ENERGY) == SideRoute.ENERGY_INPUT) {
*/
//?}
            return this.energyStorage;
        }
        return null;
    }

    /**
     * Tells neighbors that the capabilities of the sides changed.
     */
    private void sidesChanged() {
        this.setChanged();
        if (this.level != null) {
            this.level.invalidateCapabilities(this.worldPosition);
        }
    }

    /**
     * Applies a side configuration request from the screen. The data comes from the client: it is validated here.
     */
    public void runRequest(String requestName, @Nullable Object requestData) {
        int data = requestData instanceof Integer value ? value : -1;
        switch (requestName) {
            // face * 8 + transmission * 2 + (forward ? 0 : 1)
            case "sideCycle" -> {
                int face = data / 8;
                int transmission = (data % 8) / 2;
                if (data >= 0 && face < RelativeFace.VALUES.length && transmission < Transmission.VALUES.length
                        && this.sides.cycle(RelativeFace.VALUES[face], Transmission.VALUES[transmission], data % 2 == 0)) {
                    this.sidesChanged();
                }
            }
            // transmission * 2 + (forward ? 0 : 1)
            case "sideBatch" -> {
                if (data >= 0 && data / 2 < Transmission.VALUES.length) {
                    Transmission transmission = Transmission.VALUES[data / 2];
                    SideRoute target = this.sides.batchTarget(transmission, data % 2 == 0);
                    if (target == SideRoute.NONE ? this.sides.clear(transmission) : this.sides.applyAll(transmission, target)) {
                        this.sidesChanged();
                    }
                }
            }
            case "sideClearAll" -> {
                boolean changed = false;
                for (Transmission transmission : Transmission.VALUES) {
                    changed |= this.sides.clear(transmission);
                }
                if (changed) {
                    this.sidesChanged();
                }
            }
            case "autoInput" -> {
                this.autoInput = !this.autoInput;
                this.setChanged();
            }
            case "autoInputFluid" -> {
                this.autoInputFluid = !this.autoInputFluid;
                this.setChanged();
            }
            default -> {
            }
        }
        this.updateState();
    }

    /**
     * Neighbor capability on a world side, if that block is loaded.
     */
//? if =26.1.2 || =26.3 {
    @SuppressWarnings("unchecked")
    private final net.neoforged.neoforge.capabilities.BlockCapabilityCache<net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource>, Direction>[] itemCapCache =
            new net.neoforged.neoforge.capabilities.BlockCapabilityCache[6];
    @SuppressWarnings("unchecked")
    private final net.neoforged.neoforge.capabilities.BlockCapabilityCache<net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.fluid.FluidResource>, Direction>[] fluidCapCache =
            new net.neoforged.neoforge.capabilities.BlockCapabilityCache[6];

    @Nullable
    private <T> T neighbor(java.util.function.Function<net.minecraft.core.BlockPos, T> capability, Direction side) {
        BlockPos target = this.worldPosition.relative(side);
//?} else if =1.21.1 {
/*    @SuppressWarnings("unchecked")
    private final net.neoforged.neoforge.capabilities.BlockCapabilityCache<IItemHandler, Direction>[] itemCapCache =
            new net.neoforged.neoforge.capabilities.BlockCapabilityCache[6];
    @SuppressWarnings("unchecked")
    private final net.neoforged.neoforge.capabilities.BlockCapabilityCache<IFluidHandler, Direction>[] fluidCapCache =
            new net.neoforged.neoforge.capabilities.BlockCapabilityCache[6];

    @Nullable
    private <T> T neighbor(net.neoforged.neoforge.capabilities.BlockCapability<T, Direction> capability, Direction side) {
        BlockPos target = this.worldPosition.relative(side);
*/
//?}
        if (this.level == null || !this.level.isLoaded(target)) {
            return null;
//? if =26.1.2 || =26.3 {
        }
        return capability.apply(target);
    }

    private ItemSlots neighborItems(Direction side) {
        BlockPos target = this.worldPosition.relative(side);
        if (!(this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) || !serverLevel.isLoaded(target)) {
            return null;
        }
        int idx = side.ordinal();
        var cache = itemCapCache[idx];
        if (cache == null) {
            cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(Capabilities.Item.BLOCK, serverLevel, target, side.getOpposite());
            itemCapCache[idx] = cache;
        }
        return biggerreactorsrework.core.transfer.Transfer.items(cache.getCapability());
    }

    private FluidTanks neighborFluids(Direction side) {
        BlockPos target = this.worldPosition.relative(side);
        if (!(this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) || !serverLevel.isLoaded(target)) {
            return null;
        }
        int idx = side.ordinal();
        var cache = fluidCapCache[idx];
        if (cache == null) {
            cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, serverLevel, target, side.getOpposite());
            fluidCapCache[idx] = cache;
        }
        return biggerreactorsrework.core.transfer.Transfer.fluids(cache.getCapability());
    }

    @Override
    public void setRemoved() {
        java.util.Arrays.fill(itemCapCache, null);
        java.util.Arrays.fill(fluidCapCache, null);
        super.setRemoved();
    }
//?} else if =1.21.1 {
/*        }
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            int idx = side.ordinal();
            if (capability == Capabilities.ItemHandler.BLOCK) {
                var cache = itemCapCache[idx];
                if (cache == null) {
                    cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, target, side.getOpposite());
                    itemCapCache[idx] = cache;
                }
                return (T) cache.getCapability();
            }
            if (capability == Capabilities.FluidHandler.BLOCK) {
                var cache = fluidCapCache[idx];
                if (cache == null) {
                    cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, serverLevel, target, side.getOpposite());
                    fluidCapCache[idx] = cache;
                }
                return (T) cache.getCapability();
            }
        }
        return this.level.getCapability(capability, target, side.getOpposite());
    }

    @Override
    public void setRemoved() {
        java.util.Arrays.fill(itemCapCache, null);
        java.util.Arrays.fill(fluidCapCache, null);
        super.setRemoved();
    }
*/
//?}

    /**
     * Pulls input items from the blocks on the item input sides.
     */
    private void autoInputCycle() {
        for (RelativeFace face : RelativeFace.VALUES) {
            if (!this.route(face, Transmission.ITEM).insertsItems()) {
                continue;
//? if =26.1.2 || =26.3 {
            }
            ItemSlots source = this.neighborItems(face.toDirection(this.facing()));
            if (source == null) {
//?} else if =1.21.1 {
/*            }
            IItemHandler source = this.neighbor(Capabilities.ItemHandler.BLOCK, face.toDirection(this.facing()));
            if (source == null) {
*/
//?}
                continue;
            }
            for (int slot = 0; slot < source.getSlots(); slot++) {
                ItemStack available = source.extractItem(slot, Integer.MAX_VALUE, true);
                if (available.isEmpty() || !this.itemHandler.isItemValid(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, available)) {
                    continue;
                }
                ItemStack remainder = this.itemHandler.insertItem(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, available, true);
                int moved = available.getCount() - remainder.getCount();
                if (moved <= 0) {
                    continue;
                }
                this.itemHandler.insertItem(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, source.extractItem(slot, moved, false), false);
            }
        }
    }

    /**
     * Pushes item products into the blocks on the item output sides.
     */
    private void pushItemOutput() {
        for (RelativeFace face : RelativeFace.VALUES) {
            if (this.itemHandler.getStackInSlot(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX).isEmpty()) {
                return;
            }
            if (!this.route(face, Transmission.ITEM).extractsItems()) {
                continue;
//? if =26.1.2 || =26.3 {
            }
            ItemSlots destination = this.neighborItems(face.toDirection(this.facing()));
            if (destination == null) {
//?} else if =1.21.1 {
/*            }
            IItemHandler destination = this.neighbor(Capabilities.ItemHandler.BLOCK, face.toDirection(this.facing()));
            if (destination == null) {
*/
//?}
                continue;
            }
//? if =26.1.2 || =26.3 {
            ItemStack available = this.itemHandler.extractItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, Integer.MAX_VALUE, true);
            int moved = available.getCount() - ItemSlots.insert(destination, available, true).getCount();
            if (moved > 0) {
                ItemStack extracted = this.itemHandler.extractItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, moved, false);
                ItemStack remainder = ItemSlots.insert(destination, extracted, false);
                if (!remainder.isEmpty()) {
                    this.itemHandler.insertItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, remainder, false);
                }
            }
//?} else if =1.21.1 {
/*            ItemStack available = this.itemHandler.extractItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, Integer.MAX_VALUE, true);
            int moved = available.getCount() - ItemHandlerHelper.insertItem(destination, available, true).getCount();
            if (moved > 0) {
                ItemStack extracted = this.itemHandler.extractItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, moved, false);
                ItemStack remainder = ItemHandlerHelper.insertItem(destination, extracted, false);
                if (!remainder.isEmpty()) {
                    this.itemHandler.insertItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, remainder, false);
                }
            }
*/
//?}
        }
//? if =26.1.2 || =26.3 {
    }

    /** Pushes the recipe's fluid to adjacent handlers on configured output faces. */
    private void pushFluidOutput() {
//?} else if =1.21.1 {
/*    }

    /^* Modified 2026-11-04: pushes the recipe's fluid to adjacent handlers on configured output faces. ^/
    private void pushFluidOutput() {
*/
//?}
        for(RelativeFace face:RelativeFace.VALUES) {
            var route=this.route(face,Transmission.FLUID);
//? if =26.1.2 || =26.3 {
            if(route!=SideRoute.FLUID_OUTPUT && route!=SideRoute.FLUID_INPUT_OUTPUT)continue;
            var target=neighborFluids(face.toDirection(facing()));
            if(target!=null)FluidTanks.move(target,outputTank,Config.CONFIG.IndustrialProcessor.TransferRate);
        }
    }

    private int pullRecipeFluid(FluidTanks source,int space) {
        var input=itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX);
//?} else if =1.21.1 {
/*            if(route!=SideRoute.FLUID_OUTPUT && route!=SideRoute.FLUID_INPUT_OUTPUT)continue;
            var target=neighbor(Capabilities.FluidHandler.BLOCK,face.toDirection(facing()));
            if(target!=null)FluidUtil.tryFluidTransfer(target,outputTank,Config.CONFIG.IndustrialProcessor.TransferRate,true);
        }
    }

    private int pullRecipeFluid(IFluidHandler source,int space) {
        var input=itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX);
*/
//?}
        for(var entry:biggerreactorsrework.machine.recipe.ReprocessingRecipes.all(level)) {
            var recipe=entry.value();
//? if =26.1.2 || =26.3 {
            if(!recipe.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(input),level) || recipe.totalFluid()==0)continue;
            int moved=FluidTanks.move(fluidTank,source,new FluidStack(recipe.fluid(),space)).getAmount();
            if(moved>0)return moved;
//?} else if =1.21.1 {
/*            if(!recipe.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(input),level) || recipe.totalFluid()==0)continue;
            int moved=FluidUtil.tryFluidTransfer(fluidTank,source,new FluidStack(recipe.fluid(),space),true).getAmount();
            if(moved>0)return moved;
*/
//?}
        }
        return 0;
    }

    private void autoInputFluidCycle() {
        for (RelativeFace face : RelativeFace.VALUES) {
            int space = Math.min(this.fluidTank.getSpace(), Config.CONFIG.IndustrialProcessor.TransferRate);
            if (space <= 0) {
                return;
            }
            if (this.route(face, Transmission.FLUID) != SideRoute.FLUID_INPUT && this.route(face, Transmission.FLUID) != SideRoute.FLUID_INPUT_OUTPUT) {
                continue;
//? if =26.1.2 || =26.3 {
            }
            FluidTanks source = this.neighborFluids(face.toDirection(this.facing()));
            if (source != null) {
//?} else if =1.21.1 {
/*            }
            IFluidHandler source = this.neighbor(Capabilities.FluidHandler.BLOCK, face.toDirection(this.facing()));
            if (source != null) {
*/
//?}
                pullRecipeFluid(source, space);
            }
        }
//? if =26.1.2 || =26.3 {
    }

    /**
     * Handle right-clicks holding the debug tool or a fluid container: the side walls fill and empty their own tank,
     * the other faces take a water bucket into the input tank.
     *
     * @return {@link InteractionResult#PASS_TO_DEFAULT_BLOCK_INTERACTION} for other items, so the screen opens.
     */
    @Nonnull
    public InteractionResult onItemUse(ItemStack stack, Level level, Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        // Print tile data.
        if (stack.is(DebugTool.INSTANCE)) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.literal(String.format("[%s] Progress: %s/%s", BiggerReactors.modid, this.workHandler.getProgress(), this.workHandler.getGoal())));
//?} else if =1.21.1 {
/*    }

    /^*
     * Handle right-clicks holding the debug tool or a fluid container: the side walls fill and empty their own tank,
     * the other faces take a water bucket into the input tank.
     *
     * @return {@link ItemInteractionResult#PASS_TO_DEFAULT_BLOCK_INTERACTION} for other items, so the screen opens.
     ^/
    @Nonnull
    public ItemInteractionResult onItemUse(ItemStack stack, Level level, Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        // Print tile data.
        if (stack.is(DebugTool.INSTANCE)) {
            if (!level.isClientSide) {
                player.sendSystemMessage(Component.literal(String.format("[%s] Progress: %s/%s", BiggerReactors.modid, this.workHandler.getProgress(), this.workHandler.getGoal())));
*/
//?}
                player.sendSystemMessage(Component.literal(String.format("[%s] Energy: %s/%s FE", BiggerReactors.modid, this.energyStorage.getEnergyStored(), this.energyStorage.getMaxEnergyStored())));
                player.sendSystemMessage(Component.literal(String.format("[%s] Fluid Tank: %s/%s mB", BiggerReactors.modid, this.fluidTank.getFluidAmount(), this.fluidTank.getCapacity())));
//? if =26.1.2 || =26.3 {
            }
            return InteractionResult.SUCCESS;
        }
//?} else if =1.21.1 {
/*            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
*/
//?}

        RelativeFace face = RelativeFace.of(this.facing(), hit.getDirection());
//? if =26.1.2 || =26.3 {
        if (face == RelativeFace.LEFT || face == RelativeFace.RIGHT) {
            var wall = biggerreactorsrework.core.transfer.Transfer.exposeFluids(face == RelativeFace.LEFT ? inputWall : outputWall, this);
            var used = biggerreactorsrework.core.fluids.FluidPortInteraction.use(level, this.worldPosition, player, hand, hit, wall);
            if (used != InteractionResult.PASS) return used;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            // Modified 2026-12-24: the bucket is only emptied when the tank takes all of its water.
            if (!level.isClientSide() && this.fluidTank.fill(new FluidStack(Fluids.WATER, 1000), FluidTanks.FluidAction.SIMULATE) == 1000) {
                this.fluidTank.fill(new FluidStack(Fluids.WATER, 1000), FluidTanks.FluidAction.EXECUTE);
                if (!player.hasInfiniteMaterials()) {
//?} else if =1.21.1 {
/*        if (face == RelativeFace.LEFT || face == RelativeFace.RIGHT) {
            var used = biggerreactorsrework.core.fluids.FluidPortInteraction.use(level, this.worldPosition, player, hand, hit,
                    face == RelativeFace.LEFT ? inputWall : outputWall);
            if (used == net.minecraft.world.InteractionResult.SUCCESS) return ItemInteractionResult.sidedSuccess(level.isClientSide);
            if (used == net.minecraft.world.InteractionResult.CONSUME) return ItemInteractionResult.CONSUME;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            // Modified 2026-12-24: the bucket is only emptied when the tank takes all of its water.
            if (!level.isClientSide && this.fluidTank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE) == 1000) {
                this.fluidTank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
                if (!player.hasInfiniteMaterials()) {
*/
//?}
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
//? if =26.1.2 || =26.3 {
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
//?} else if =1.21.1 {
/*            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
*/
//?}

    /**
     * Drop items on destruction.
     */
    public void dropContents(Level level, BlockPos blockPos) {
        for (int slot = 0; slot < this.itemHandler.getSlots(); slot++) {
            ItemStack stack = this.itemHandler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, blockPos.getX(), blockPos.getY(), blockPos.getZ(), stack.copy());
                this.itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Nonnull
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.biggerreactorsrework.industrial_processor");
    }

    /**
     * Create a GUI container for the tile.
     *
     * @param windowId        The window ID to use.
     * @param playerInventory The player's inventory.
     * @return A GUI container to render.
     */
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new IndustrialProcessorContainer(windowId, this.getBlockPos(), player);
    }

    /**
     * @return The current state of the tile.
     */
    @Override
    @Nonnull
    public IndustrialProcessorState getState() {
        this.updateState();
        return processorState;
    }

    /**
     * Call for an update to the current state information.
     */
    @Override
    public void updateState() {
        var state = processorState;
        state.workTime = workHandler.getProgress();
        state.workTimeTotal = workHandler.getGoal();
        state.energyStored = energyStorage.getEnergyStored();
        state.energyCapacity = energyStorage.getMaxEnergyStored();
        state.waterStored = fluidTank.getFluidAmount();
        state.waterCapacity = fluidTank.getCapacity();
        state.outputStored = outputTank.getFluidAmount();
        state.outputCapacity = outputTank.getCapacity();
        state.outputFluid = BuiltInRegistries.FLUID.getKey(outputTank.getFluid().getFluid()).toString();
        state.inputFluid = BuiltInRegistries.FLUID.getKey(fluidTank.getFluid().getFluid()).toString();

        var input = itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX);
        var selected = selectRecipe(input);
        if (selected != null) {
            state.condition = recipeCondition(selected.value());
        } else {
            state.condition = matchingRecipes(input).findAny().isPresent() ? "no_water" : "no_item";
        }

        state.itemSides = sides.pack(Transmission.ITEM);
        state.fluidSides = sides.pack(Transmission.FLUID);
        state.energySides = sides.pack(Transmission.ENERGY);
        state.autoInput = autoInput;
        state.autoInputFluid = autoInputFluid;
    }

    private String recipeCondition(ReprocessingRecipe recipe) {
        if (!hasOutputSpace(recipe)) return "output_full";
        if (energyStorage.getEnergyStored() < recipe.energy()) return "no_energy";
        int progress = Math.min(workHandler.getProgress(), recipe.duration() - 1);
        return hasRequiredFluid(recipe, progress) ? "working" : "no_water";
    }
    /**
     * Checks if the player can currently use this tile.
     *
     * @param player The player to check.
     * @return True if usable, false otherwise.
     */
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.getBlockPos()) != this) {
            return false;
        }
        return player.distanceToSqr(
                (double) this.getBlockPos().getX() + 0.5D,
                (double) this.getBlockPos().getY() + 0.5D,
                (double) this.getBlockPos().getZ() + 0.5D) <= 64.0D;
//? if =26.1.2 || =26.3 {
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            this.dropContents(this.level, pos);
        }
    }

    /**
     * Read NBT data from the world.
     */
    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        HolderLookup.Provider registries = input.lookup();
        CompoundTag parentCompound = biggerreactorsrework.core.transfer.TagValues.read(input);
        CompoundTag childCompound = parentCompound.contains("industrialProcessorState")
                ? parentCompound.getCompoundOrEmpty("industrialProcessorState")
                : parentCompound.getCompoundOrEmpty("cyaniteReprocessorState");

        // Read work.
        this.workHandler = new WorkHandler(Config.CONFIG.IndustrialProcessor.TotalWorkTime, Math.max(0, childCompound.getIntOr("workTime", 0)));
        activeRecipeId = net.minecraft.resources.Identifier.tryParse(childCompound.getStringOr("recipe", ""));
        restoredRecipeSignature = childCompound.getStringOr("recipeSignature", "");
        // Read items.
        this.itemHandler.deserializeNBT(registries, childCompound.getCompoundOrEmpty("inventory"));
        if (this.itemHandler.getSlots() != IndustrialProcessorItemHandler.SLOTS) {
//?} else if =1.21.1 {
/*    }

    /^*
     * Read NBT data from the world.
     ^/
    @Override
    protected void loadAdditional(@Nonnull CompoundTag parentCompound, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(parentCompound, registries);
        CompoundTag childCompound = parentCompound.contains("industrialProcessorState")
                ? parentCompound.getCompound("industrialProcessorState")
                : parentCompound.getCompound("cyaniteReprocessorState");

        // Read work.
        this.workHandler = new WorkHandler(Config.CONFIG.IndustrialProcessor.TotalWorkTime, Math.max(0, childCompound.getInt("workTime")));
        activeRecipeId = net.minecraft.resources.ResourceLocation.tryParse(childCompound.getString("recipe"));
        restoredRecipeSignature = childCompound.getString("recipeSignature");
        // Read items.
        this.itemHandler.deserializeNBT(registries, childCompound.getCompound("inventory"));
        if (this.itemHandler.getSlots() != IndustrialProcessorItemHandler.SLOTS) {
*/
//?}
            this.itemHandler.setSize(IndustrialProcessorItemHandler.SLOTS);
//? if =26.1.2 || =26.3 {
        }
        // Read energy.
        this.energyStorage.set(childCompound.getIntOr("energyStored", 0));
        // Read fluids.
        this.fluidTank.readFromNBT(registries, childCompound.getCompoundOrEmpty("fluidTank"));
        this.outputTank.readFromNBT(registries, childCompound.getCompoundOrEmpty("outputTank"));
        this.itemPresentLastTick = this.itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX).copy();
        // Read sides and automation.
        this.sides.load(childCompound.getCompoundOrEmpty("sides"));
        this.autoInput = childCompound.getBooleanOr("autoInput", false);
        this.autoInputFluid = childCompound.getBooleanOr("autoInputFluid", false);
        this.updateState();
//?} else if =1.21.1 {
/*        }
        // Read energy.
        this.energyStorage.set(childCompound.getInt("energyStored"));
        // Read fluids.
        this.fluidTank.readFromNBT(registries, childCompound.getCompound("fluidTank"));
        this.outputTank.readFromNBT(registries, childCompound.getCompound("outputTank"));
        this.itemPresentLastTick = this.itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX).copy();
        // Read sides and automation.
        this.sides.load(childCompound.getCompound("sides"));
        this.autoInput = childCompound.getBoolean("autoInput");
        this.autoInputFluid = childCompound.getBoolean("autoInputFluid");
        this.updateState();
*/
//?}
    }

    /**
     * Save NBT data to the world.
     */
//? if =26.1.2 || =26.3 {
    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        HolderLookup.Provider registries = this.level != null ? this.level.registryAccess()
                : server != null ? server.registryAccess() : net.minecraft.core.RegistryAccess.EMPTY;
        CompoundTag childCompound = new CompoundTag();
//?} else if =1.21.1 {
/*    @Override
    protected void saveAdditional(@Nonnull CompoundTag parentCompound, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(parentCompound, registries);
        CompoundTag childCompound = new CompoundTag();
*/
//?}

        // Write work.
        childCompound.putInt("workTime", this.workHandler.getProgress());
        if (activeRecipeId != null) childCompound.putString("recipe", activeRecipeId.toString());
        childCompound.putString("recipeSignature", activeRecipeSignature);
        // Write items.
        childCompound.put("inventory", this.itemHandler.serializeNBT(registries));
        // Write energy.
        childCompound.putInt("energyStored", this.energyStorage.getEnergyStored());
        // Write fluids.
        childCompound.put("fluidTank", this.fluidTank.writeToNBT(registries, new CompoundTag()));
        childCompound.put("outputTank", this.outputTank.writeToNBT(registries,new CompoundTag()));
        // Write sides and automation.
        childCompound.put("sides", this.sides.save());
        childCompound.putBoolean("autoInput", this.autoInput);
//? if =26.1.2 || =26.3 {
        childCompound.putBoolean("autoInputFluid", this.autoInputFluid);

        output.store("industrialProcessorState", CompoundTag.CODEC, childCompound);
    }

    /**
     * @return Whether or not the machine can perform work.
     * @see IndustrialProcessorTile#tick()
     */
    private net.minecraft.resources.Identifier activeRecipeId;
    private String activeRecipeSignature = "";
//?} else if =1.21.1 {
/*        childCompound.putBoolean("autoInputFluid", this.autoInputFluid);

        parentCompound.put("industrialProcessorState", childCompound);
    }

    /^*
     * @return Whether or not the machine can perform work.
     * @see IndustrialProcessorTile#tick()
     ^/
    private net.minecraft.resources.ResourceLocation activeRecipeId;
    private String activeRecipeSignature = "";
*/
//?}
    private String restoredRecipeSignature = "";
    private biggerreactorsrework.machine.recipe.ReprocessingRecipe fingerprintedRecipe;
    private String cachedFingerprint;


    private String signature(biggerreactorsrework.machine.recipe.ReprocessingRecipe recipe) {
        if (fingerprintedRecipe == recipe) return cachedFingerprint;
        fingerprintedRecipe = recipe;
        return cachedFingerprint = biggerreactorsrework.machine.recipe.ReprocessingRecipe.CODEC.codec().encodeStart(
                net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess()), recipe).getOrThrow().toString();
    }

    private boolean acceptsItem(ItemStack stack) {
        if (this.level == null) {
            return stack.getItem() == biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE;
        }
        return biggerreactorsrework.machine.recipe.ReprocessingRecipes.all(level).stream().anyMatch(r -> r.value().ingredient().test(stack));
    }

    private boolean acceptsFluid(FluidStack stack) {
        return biggerreactorsrework.machine.recipe.ReprocessingRecipes.all(level).stream().anyMatch(r -> r.value().fluid() == stack.getFluid());
    }

    private java.util.stream.Stream<RecipeHolder<ReprocessingRecipe>> matchingRecipes(ItemStack stack) {
        var input = new SingleRecipeInput(stack);
        return ReprocessingRecipes.all(level).stream().filter(entry -> entry.value().matches(input, level));
    }

    @Nullable
    private RecipeHolder<ReprocessingRecipe> selectRecipe(ItemStack input) {
        var stored = fluidTank.getFluid();
        return matchingRecipes(input).filter(entry -> entry.value().acceptsStoredFluid(stored)).findFirst().orElse(null);
    }

    private boolean hasOutputSpace(ReprocessingRecipe recipe) {
        if (!recipe.producesFluid()) {
            return itemHandler.insertItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, recipe.result(), true).isEmpty();
        }
        var result = recipe.fluidResult();
//? if =26.1.2 || =26.3 {
        return outputTank.fill(result, FluidTanks.FluidAction.SIMULATE) == result.getAmount();
//?} else if =1.21.1 {
/*        return outputTank.fill(result, IFluidHandler.FluidAction.SIMULATE) == result.getAmount();
*/
//?}
    }

    private boolean hasRequiredFluid(ReprocessingRecipe recipe, int progress) {
        int needed = recipe.fluidCostAt(progress);
        return needed == 0 || (fluidTank.getFluid().getFluid() == recipe.fluid() && fluidTank.getFluidAmount() >= needed);
    }

    private boolean canWork(ReprocessingRecipe recipe) {
        return hasOutputSpace(recipe) && energyStorage.getEnergyStored() >= recipe.energy()
                && hasRequiredFluid(recipe, workHandler.getProgress());
    }
    /**
     * Do work (if possible). Server side only.
     */
    public void tick() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }

        this.itemHandler.inputFilter(this::acceptsItem);
        if (this.autoInput) {
            this.autoInputCycle();
        }
        if (this.autoInputFluid) {
            this.autoInputFluidCycle();
        }

        boolean doUpdate = false;
        boolean isActive = false;
        ItemStack inputStack = this.itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX);

        // Check to make sure the player doesn't try to pull a fast one.
        if (restoredRecipeSignature.isEmpty() && !ItemStack.isSameItemSameComponents(this.itemPresentLastTick, inputStack)) {
            this.workHandler.clear();
        }
        this.itemPresentLastTick = inputStack.copy();

        var selected = selectRecipe(inputStack);
        if (selected == null) {
            if (workHandler.getProgress() != 0) doUpdate = true;
            workHandler.clear(); activeRecipeId = null; activeRecipeSignature = ""; restoredRecipeSignature = "";
        } else {
            var recipe = selected.value();
//? if =26.1.2 || =26.3 {
            String signature = signature(recipe);
            if (!selected.id().identifier().equals(activeRecipeId) || !signature.equals(activeRecipeSignature) || workHandler.getGoal() != recipe.duration()) {
                int restored = selected.id().identifier().equals(activeRecipeId) && signature.equals(restoredRecipeSignature) ? workHandler.getProgress() : 0;
                workHandler = new WorkHandler(recipe.duration(), Math.min(restored, recipe.duration() - 1));
                activeRecipeId = selected.id().identifier(); activeRecipeSignature = signature; restoredRecipeSignature = "";
                doUpdate = true;
//?} else if =1.21.1 {
/*            String signature = signature(recipe);
            if (!selected.id().equals(activeRecipeId) || !signature.equals(activeRecipeSignature) || workHandler.getGoal() != recipe.duration()) {
                int restored = selected.id().equals(activeRecipeId) && signature.equals(restoredRecipeSignature) ? workHandler.getProgress() : 0;
                workHandler = new WorkHandler(recipe.duration(), Math.min(restored, recipe.duration() - 1));
                activeRecipeId = selected.id(); activeRecipeSignature = signature; restoredRecipeSignature = "";
                doUpdate = true;
*/
//?}
            }
            if (canWork(recipe)) {
                isActive = true; doUpdate = true;
                workHandler.increment(1);
//? if =26.1.2 || =26.3 {
                energyStorage.consume(recipe.energy());
                fluidTank.drain(recipe.fluidCostAt(workHandler.getProgress()-1), FluidTanks.FluidAction.EXECUTE);
            } else if (!recipe.producesFluid() && workHandler.getProgress() > 0) {
//?} else if =1.21.1 {
/*                energyStorage.consume(recipe.energy());
                fluidTank.drain(recipe.fluidCostAt(workHandler.getProgress()-1), IFluidHandler.FluidAction.EXECUTE);
            } else if (!recipe.producesFluid() && workHandler.getProgress() > 0) {
*/
//?}
                workHandler.decrement(Math.min(2, workHandler.getProgress())); doUpdate = true;
            }
            if (workHandler.isFinished()) {
                boolean reprocessedCyanite = !recipe.producesFluid() && recipe.result().is(BlutoniumIngot.INSTANCE)
                        && itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX).is(biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE);
//? if =26.1.2 || =26.3 {
                itemHandler.extractItem(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, recipe.count(), false);
                if(recipe.producesFluid())outputTank.fill(recipe.fluidResult(),FluidTanks.FluidAction.EXECUTE);
                else itemHandler.insertItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, recipe.result(), false);
//?} else if =1.21.1 {
/*                itemHandler.extractItem(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX, recipe.count(), false);
                if(recipe.producesFluid())outputTank.fill(recipe.fluidResult(),IFluidHandler.FluidAction.EXECUTE);
                else itemHandler.insertItem(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX, recipe.result(), false);
*/
//?}
                if (reprocessedCyanite) advancements.report(level, new net.minecraft.world.phys.AABB(getBlockPos()), "cyanite_reprocessed");
                workHandler.clear();
                workCompleted = true;
                itemPresentLastTick = itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX).copy();
            }
        }

        BlockState currentBlockState = this.level.getBlockState(this.getBlockPos());
        if (currentBlockState.hasProperty(IndustrialProcessor.ENABLED) && currentBlockState.getValue(IndustrialProcessor.ENABLED) != isActive) {
            this.level.setBlock(this.getBlockPos(), currentBlockState.setValue(IndustrialProcessor.ENABLED, isActive), 3);
            doUpdate = true;
//? if =26.1.2 || =26.3 {
        }

        pushItemOutput();
//?} else if =1.21.1 {
/*        }

        // Modified 2026-11-04: configured output faces always send finished items and fluid.
        pushItemOutput();
*/
//?}

        if (doUpdate) {
            this.setChanged();
        }

        if (!outputTank.isEmpty()) pushFluidOutput();

        // Update the current machine state.
        this.updateState();
        this.updateDisplay(isActive);
    }

    // Added 2026-12-23: the block shows its stocks and condition to every client that sees it.
    private static final int DISPLAY_INTERVAL = 5;
    private ProcessorDisplay display = ProcessorDisplay.EMPTY;
    private int displayCooldown;
    private boolean workCompleted;
    /** Client only: levels eased by the renderer. */
    public final SmoothedLevel shownInput = new SmoothedLevel(), shownOutput = new SmoothedLevel();

    public ProcessorDisplay display() {
        return display;
    }

    public MachineAudioState machineAudio() {
        return new MachineAudioState(MachineAudioState.PROCESSOR, worldPosition, worldPosition, display.status() == ProcessorDisplay.Status.WORKING, 0);
    }

    private void updateDisplay(boolean active) {
        // The last item is done: show it at once, so the arrow never starts a process that does not exist.
        boolean stopped = workCompleted && !active;
        if (!active || workHandler.getProgress() > 0) workCompleted = false;
        if (--displayCooldown > 0 && !stopped) return;
        displayCooldown = DISPLAY_INTERVAL;
        var next = createDisplay(active);
        if (next.equals(display)) return;
        display = next;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    private ProcessorDisplay createDisplay(boolean active) {
        ItemStack input = itemHandler.getStackInSlot(IndustrialProcessorItemHandler.INPUT_SLOT_INDEX);
        ItemStack output = itemHandler.getStackInSlot(IndustrialProcessorItemHandler.OUTPUT_SLOT_INDEX);
        var status = active ? ProcessorDisplay.Status.WORKING
                : energyStorage.getEnergyStored() <= 0 ? ProcessorDisplay.Status.OFF : ProcessorDisplay.Status.of(processorState.condition);
        var selected = selectRecipe(input);
        var recipe = selected != null ? selected.value() : matchingRecipes(input).map(RecipeHolder::value).findFirst().orElse(null);

        boolean fluidProduct = recipe != null ? recipe.producesFluid() : !outputTank.isEmpty();
        String product;
        int productLevel;
        if (fluidProduct) {
            product = id(outputTank.isEmpty() ? recipe.fluidResult() : outputTank.getFluid());
            productLevel = ProcessorDisplay.level(outputTank.getFluidAmount(), outputTank.getCapacity());
        } else {
            product = id(output.isEmpty() && recipe != null ? recipe.result() : output);
            productLevel = ProcessorDisplay.level(output.getCount(), output.getMaxStackSize());
        }
        int duration = status == ProcessorDisplay.Status.WORKING ? workHandler.getGoal() : 0;
        return new ProcessorDisplay(status,
                id(fluidTank.getFluid()), ProcessorDisplay.level(fluidTank.getFluidAmount(), fluidTank.getCapacity()),
                id(outputTank.getFluid()), ProcessorDisplay.level(outputTank.getFluidAmount(), outputTank.getCapacity()),
                id(input), ProcessorDisplay.level(input.getCount(), input.getMaxStackSize()), product, productLevel,
                status == ProcessorDisplay.Status.NO_FLUID && recipe != null ? BuiltInRegistries.FLUID.getKey(recipe.fluid()).toString() : "",
                duration, ProcessorDisplay.phase(level.getGameTime(), workHandler.getProgress(), duration));
    }

    private static String id(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String id(FluidStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = super.getUpdateTag(registries);
        tag.put("display", ProcessorDisplay.Tags.save(display));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void readDisplay(CompoundTag tag) {
        display = ProcessorDisplay.Tags.load(tag);
        if (level != null) MachineAudio.clientUpdate.accept(this);
    }

    // Only the display travels here: the open screen keeps its own synchronized state.
//? if =26.1.2 || =26.3 {
    @Override
    public void handleUpdateTag(net.minecraft.world.level.storage.ValueInput input) {
        readDisplay(biggerreactorsrework.core.transfer.TagValues.read(input).getCompoundOrEmpty("display"));
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, net.minecraft.world.level.storage.ValueInput input) {
        handleUpdateTag(input);
    }
//?} else if =1.21.1 {
/*    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        readDisplay(tag.getCompound("display"));
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }
*/
//?}

    public IndustrialProcessorItemHandler getItemHandler() {
        return this.itemHandler;
    }
}
