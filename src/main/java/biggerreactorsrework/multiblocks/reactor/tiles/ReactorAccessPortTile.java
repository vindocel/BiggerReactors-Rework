package biggerreactorsrework.multiblocks.reactor.tiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
//? if =26.1.2 || =26.3 {
import net.minecraft.network.chat.Component;
//?} else if =1.21.1 {
/*import net.minecraft.network.chat.Component;
*/
//?}
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.capabilities.Capabilities;
import biggerreactorsrework.core.transfer.ItemSlots;
import biggerreactorsrework.Config;
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import biggerreactorsrework.Config;
*/
//?}
import biggerreactorsrework.items.ingots.CyaniteIngot;
import biggerreactorsrework.items.ingots.UraniumIngot;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorAccessPortContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorAccessPortState;
import biggerreactorsrework.core.client.gui.api.IHasUpdatableState;
import biggerreactorsrework.core.debug.DebugInfo;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.validated.IValidatedMultiblock;
import biggerreactorsrework.core.registry.CapabilityRegistration;
import biggerreactorsrework.core.registry.RegisterCapability;
import biggerreactorsrework.core.registry.RegisterTile;
import biggerreactorsrework.core.util.BlockStates;
import biggerreactorsrework.core.util.NonnullDefault;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort.PortDirection.*;

//? if =26.1.2 || =26.3 {
@NonnullDefault
public class ReactorAccessPortTile extends ReactorBaseTile implements ItemSlots, biggerreactorsrework.core.transfer.TransferSnapshots, MenuProvider, IHasUpdatableState<ReactorAccessPortState>, IEventMultiblock.AssemblyStateTransition {
    // Modified 2026-10-30: refresh cached neighbors when their capability is invalidated.
    private final biggerreactorsrework.core.capability.NeighborCapability<ItemSlots, ?> outputCapability =
            biggerreactorsrework.core.capability.NeighborCapability.items(this);

    @RegisterTile("reactor_access_port")
//?} else if =1.21.1 {
/*@NonnullDefault
public class ReactorAccessPortTile extends ReactorBaseTile implements IItemHandler, MenuProvider, IHasUpdatableState<ReactorAccessPortState>, IEventMultiblock.AssemblyStateTransition {
    // Modified 2026-10-30: refresh cached neighbors when their capability is invalidated.
    private final biggerreactorsrework.core.capability.NeighborCapability<IItemHandler> outputCapability =
            new biggerreactorsrework.core.capability.NeighborCapability<>(this, Capabilities.ItemHandler.BLOCK);

    @RegisterTile("reactor_access_port")
*/
//?}
    public static final BlockEntityType.BlockEntitySupplier<ReactorAccessPortTile> SUPPLIER = new RegisterTile.Producer<>(ReactorAccessPortTile::new);

//? if =26.1.2 || =26.3 {
    @RegisterCapability
    private static final CapabilityRegistration ITEM_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileItems(ReactorAccessPortTile.class);

    public static final int FUEL_SLOT = 0;
//?} else if =1.21.1 {
/*    @RegisterCapability
    private static final CapabilityRegistration ITEM_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.ItemHandler.BLOCK, ReactorAccessPortTile.class);

    public static final int FUEL_SLOT = 0;
*/
//?}
    public static final int WASTE_SLOT = 1;
    public static final int FUEL_INSERT_SLOT = 2;

    public ReactorAccessPortTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, pos, state);
    }

    private ReactorAccessPort.PortDirection direction = INLET;
    private boolean recoverFuel = false;
    private boolean autoInput;
    private boolean autoExtract;

    public boolean isInlet() {
        return direction == INLET;
    }

    public void setDirection(ReactorAccessPort.PortDirection direction) {
        if (this.direction != direction) recoverFuel = false;
        this.direction = direction;
        this.setChanged();
    }

    @Override
    protected void readNBT(CompoundTag compound) {
//? if =26.1.2 || =26.3 {
        autoInput = compound.getBooleanOr("autoInput", false);
        autoExtract = compound.getBooleanOr("autoExtract", false);
        if (compound.contains("direction")) {
            direction = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorAccessPort.PortDirection.class, compound.getStringOr("direction", ""), ReactorAccessPort.PortDirection.INLET);
        }
        if (!isInlet() && compound.getBooleanOr("fuelMode", false)) {
            direction = INLET;
//?} else if =1.21.1 {
/*        autoInput = compound.getBoolean("autoInput");
        autoExtract = compound.getBoolean("autoExtract");
        if (compound.contains("direction")) {
            direction = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorAccessPort.PortDirection.class, compound.getString("direction"), ReactorAccessPort.PortDirection.INLET);
        }
        // Modified 2026-11-04: fuel recovery moved to the inlet; saved fuel outlets become recovering inlets.
        if (!isInlet() && compound.getBoolean("fuelMode")) {
            direction = INLET;
*/
//?}
            recoverFuel = true;
//? if =26.1.2 || =26.3 {
        } else {
            recoverFuel = isInlet() && compound.getBooleanOr("recoverFuel", false);
        }
//?} else if =1.21.1 {
/*        } else {
            recoverFuel = isInlet() && compound.getBoolean("recoverFuel");
        }
*/
//?}
    }

    @Override
    protected CompoundTag writeNBT() {
        CompoundTag NBT = new CompoundTag();
        NBT.putString("direction", String.valueOf(direction));
        NBT.putBoolean("recoverFuel", recoverFuel);
        NBT.putBoolean("autoInput", autoInput);
        NBT.putBoolean("autoExtract", autoExtract);
        return NBT;
    }

    @Nonnull
    @Override
    public DebugInfo getDebugInfo() {
        return super.getDebugInfo().add("PortDirection: " + direction);
    }

    @Override
    public void onAssemblyStateTransition(IValidatedMultiblock.AssemblyState oldState, IValidatedMultiblock.AssemblyState newState) {
        if (newState != IValidatedMultiblock.AssemblyState.DISASSEMBLED) {
            assert level != null;
            level.setBlock(worldPosition, level.getBlockState(worldPosition).setValue(PORT_DIRECTION_ENUM_PROPERTY, direction), 3);
            itemOutputDirection = getBlockState().getValue(BlockStates.FACING);
        } else {
            itemOutputDirection = null;
        }
        neighborChanged();
//? if =26.1.2 || =26.3 {
    }

    @Override
    public Object transferSnapshotKey() {
        var reactorSim = nullableController() == null ? null : controller().simulation();
        return reactorSim != null ? reactorSim.fuelTank() : this;
    }

    @Override
    public Object transferSnapshot() {
        var reactorSim = nullableController() == null ? null : controller().simulation();
        return reactorSim == null ? null : new long[]{reactorSim.fuelTank().fuel(), reactorSim.fuelTank().waste(), Double.doubleToRawLongBits(reactorSim.fuelTank().blutoniumShare()),
                Double.doubleToRawLongBits(reactorSim.fuelTank() instanceof biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank tank ? tank.blutoniumDebt() : 0)};
    }

    @Override
    public void restoreTransferSnapshot(Object snapshot) {
        var reactorSim = nullableController() == null ? null : controller().simulation();
        if (reactorSim != null && snapshot instanceof long[] stock) {
            reactorSim.fuelTank().restoreStored(stock[0], stock[1], stock.length > 2 ? Double.longBitsToDouble(stock[2]) : 0);
            if (stock.length > 3 && reactorSim.fuelTank() instanceof biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank tank) tank.restoreDebt(Double.longBitsToDouble(stock[3]));
        }
    }

    @Override
//?} else if =1.21.1 {
/*    }

    @Override
*/
//?}
    public int getSlots() {
        return 3;
    }

    @Nonnull
    @Override
    public ItemStack getStackInSlot(int slot) {
        if (nullableController() == null) {
            return ItemStack.EMPTY;
        }
        @Nullable var reactorSim = controller().simulation();
        if(reactorSim == null){
            return ItemStack.EMPTY;
        }
        if (slot == WASTE_SLOT) {
            long availableIngots = reactorSim.fuelTank().waste() / Config.CONFIG.Reactor.FuelMBPerIngot;
            return new ItemStack(CyaniteIngot.INSTANCE, (int) availableIngots);
        } else if (slot == FUEL_SLOT) {
            return fuelStack(controller().extractFuelIngots(getSlotLimit(FUEL_SLOT), null, true));
        } else {
            return ItemStack.EMPTY;
        }
    }

    @Nonnull
    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isInlet() || recoverFuel || nullableController() == null || slot != FUEL_INSERT_SLOT) {
            return stack;
        }
        stack = stack.copy();
        // Modified 2026-11-01: whole configurable fuel items only; division before multiplication prevents overflow.
        long perItem = biggerreactorsrework.registries.ReactorFuelRegistry.amount(stack);
        if (perItem > 0) {
            long available = controller().refuel(Long.MAX_VALUE, true);
            int count = (int) Math.min(stack.getCount(), available / perItem);
            if (count > 0) {
                double share = biggerreactorsrework.registries.ReactorFuelRegistry.blutonium(stack) ? 1 : 0;
                long accepted = controller().refuel(count * perItem, share, simulate);
                stack.shrink((int) (accepted / perItem));
            }
        }
        return stack;
    }

    @Nonnull
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (nullableController() == null) {
            return ItemStack.EMPTY;
        }

        if (slot == WASTE_SLOT && !isInlet()) {
            long maxExtractable = controller().extractWaste(amount * Config.CONFIG.Reactor.FuelMBPerIngot, true);
            long toExtracted = maxExtractable - (maxExtractable % Config.CONFIG.Reactor.FuelMBPerIngot);
            long extracted = controller().extractWaste(toExtracted, simulate);

            return new ItemStack(CyaniteIngot.INSTANCE, (int) Math.min(amount, extracted / Config.CONFIG.Reactor.FuelMBPerIngot));
        } else if (slot == FUEL_SLOT && isInlet() && recoverFuel) {
            return fuelStack(controller().extractFuelIngots(amount, null, simulate));
        }

        return ItemStack.EMPTY;
    }

    /** Modified 2026-12-25: stored fuel comes out as uranium or blutonium ingots in the proportion of the mix, the last scraps as cyanite. */
    private static ItemStack fuelStack(biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.IngotRun run) {
        if (run.count() <= 0) return ItemStack.EMPTY;
        return new ItemStack(switch (run.kind()) {
            case BLUTONIUM -> biggerreactorsrework.items.ingots.BlutoniumIngot.INSTANCE;
            case CYANITE -> CyaniteIngot.INSTANCE;
            default -> UraniumIngot.INSTANCE;
        }, run.count());
    }

    @Override
    public int getSlotLimit(int slot) {
        if (nullableController() == null) {
            return 0;
        }
        var reactorSim = controller().simulation();
        if(reactorSim == null){
            return 0;
        }
        return (int) (reactorSim.fuelTank().capacity() / Config.CONFIG.Reactor.FuelMBPerIngot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot == FUEL_INSERT_SLOT) {
            return biggerreactorsrework.registries.ReactorFuelRegistry.amount(stack) > 0;
        } else if (slot == FUEL_SLOT) {
            return stack.getItem() == UraniumIngot.INSTANCE || stack.getItem() == biggerreactorsrework.items.ingots.BlutoniumIngot.INSTANCE
                    || stack.getItem() == CyaniteIngot.INSTANCE;
        } else {
            return stack.getItem() == CyaniteIngot.INSTANCE;
        }
//? if =26.1.2 || =26.3 {
    }

    public void ejectSelected() {
//?} else if =1.21.1 {
/*    }

    // Modified 2026-11-04: outlets always send cyanite; a recovering inlet sends its stored fuel.
    public void ejectSelected() {
*/
//?}
        if (!isInlet()) ejectWaste();
        else if (recoverFuel) ejectFuel();
    }

    public void ejectWaste() {
        if (!isInlet()) ejectItems(WASTE_SLOT);
    }

    public void pushAutomaticOutput() {
        if (!isInlet()) {
            if (autoExtract) ejectWaste();
        } else if (recoverFuel) {
            ejectFuel();
        }
    }

    /**
     * Added 2026-12-25: sends stored fuel ingots in the order of the mix. When the inventory has no room for the next kind,
     * one ingot of the other kind may go instead, so a full slot of one kind never stops the other.
     */
    private void ejectFuel() {
        neighborChanged();
        if (itemOutput == null || nullableController() == null) return;
        int moved = 0;
        while (moved < 64) {
            var run = controller().extractFuelIngots(64 - moved, null, true);
            if (run.count() == 0) return;
            int accepted = run.count() - insertOutput(fuelStack(run), true).getCount();
            if (accepted <= 0) {
                if (run.kind() == biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.Ingot.CYANITE) return;
                boolean otherKind = run.kind() != biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.Ingot.BLUTONIUM;
                var other = controller().extractFuelIngots(1, otherKind, true);
                if (other.count() == 0 || insertOutput(fuelStack(other), true).getCount() > 0) return;
                var otherStack = fuelStack(other);
                var otherRem = insertOutput(otherStack, false);
                int otherMoved = otherStack.getCount() - otherRem.getCount();
                if (otherMoved > 0) controller().extractFuelIngots(otherMoved, otherKind, false);
                else return;
                moved += otherMoved;
                continue;
            }
            var runStack = fuelStack(run).copyWithCount(accepted);
            var rem = insertOutput(runStack, false);
            int actual = accepted - rem.getCount();
            if (actual <= 0) return;
            controller().extractFuelIngots(actual, null, false);
            moved += actual;
        }
    }

    private ItemStack insertOutput(ItemStack stack, boolean simulate) {
//? if =26.1.2 || =26.3 {
        return ItemSlots.insert(itemOutput, stack, simulate);
//?} else if =1.21.1 {
/*        return net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(itemOutput, stack, simulate);
*///?}
    }

    public void pullAutomaticFuel() {
        if (!isInlet() || recoverFuel || !autoInput || nullableController() == null
                || controller().refuel(Long.MAX_VALUE, true) == 0) return;
        neighborChanged();
        var source = itemOutput;
        if (source == null) return;

        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, 64, true);
            int accepted = available.getCount() - insertItem(FUEL_INSERT_SLOT, available, true).getCount();
            if (accepted > 0) {
                ItemStack extracted = source.extractItem(slot, accepted, false);
                ItemStack remainder = insertItem(FUEL_INSERT_SLOT, extracted, false);
                if (!remainder.isEmpty()) source.insertItem(slot, remainder, false);
            }
        }
    }

    private void ejectItems(int slot) {
        neighborChanged();
        if (itemOutput == null || nullableController() == null) return;

        ItemStack available = extractItem(slot, 64, true);
//? if =26.1.2 || =26.3 {
        if (available.isEmpty()) return;

        int accepted = available.getCount() - ItemSlots.insert(itemOutput, available, false).getCount();
        if (accepted > 0) extractItem(slot, accepted, false);
//?} else if =1.21.1 {
/*        if (available.isEmpty()) return;

        int accepted = available.getCount() - net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(itemOutput, available, false).getCount();
        if (accepted > 0) extractItem(slot, accepted, false);
*/
//?}
    }

    @Nullable
    Direction itemOutputDirection;
    boolean connected;
//? if =26.1.2 || =26.3 {
    @Nullable
    ItemSlots itemOutput = null;
    public final ReactorAccessPortState reactorAccessPortState = new ReactorAccessPortState(this);
//?} else if =1.21.1 {
/*    @Nullable
    IItemHandler itemOutput = null;
    public final ReactorAccessPortState reactorAccessPortState = new ReactorAccessPortState(this);
*/
//?}

    @SuppressWarnings("DuplicatedCode")
    public void neighborChanged() {
        if (itemOutputDirection == null) {
            connected = false;
            itemOutput = null;
            return;
        }
        assert level != null;
        itemOutput = outputCapability.get(itemOutputDirection);
        connected = itemOutput != null;
    }

    @Override
    public void runRequest(String requestName, Object requestData) {
        if (nullableController() == null) {
            return;
        }

        // Change IO direction.
        if (requestName.equals("setDirection")) {
            // Modified 2026-10-30: reject invalid command types and domains before mutation.
            if (!(requestData instanceof Integer value) || value < 0 || value > 1) return;
            this.setDirection(((Integer) requestData != 0) ? OUTLET : INLET);
            assert level != null;
            level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(PORT_DIRECTION_ENUM_PROPERTY, direction));
            return;
//? if =26.1.2 || =26.3 {
        }

        if (requestName.equals("recoverFuel")) {
//?} else if =1.21.1 {
/*        }

        // Change fuel/waste ejection.
        if (requestName.equals("recoverFuel")) {
*/
//?}
            if (isInlet() && requestData instanceof Boolean value) {
                recoverFuel = value;
                setChanged();
            }
            return;
        }

        if (requestName.equals("ejectWaste")) {
            ejectSelected();
            return;
        }

        if (requestName.equals("autoInput") || requestName.equals("autoExtract")) {
            if (requestData instanceof Boolean value && isInlet() == requestName.equals("autoInput")) {
                if (isInlet()) autoInput = value;
                else autoExtract = value;
                setChanged();
            }
            return;
        }

        super.runRequest(requestName, requestData);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(ReactorAccessPort.INSTANCE.getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new ReactorAccessPortContainer(windowId, this.worldPosition, player);
    }

    @Override
    public ReactorAccessPortState getState() {
        this.updateState();
        return this.reactorAccessPortState;
    }

    @Override
    public void updateState() {
        reactorAccessPortState.direction = (this.direction == INLET);
        reactorAccessPortState.recoverFuel = this.recoverFuel;
        reactorAccessPortState.autoInput = this.autoInput;
        reactorAccessPortState.autoExtract = this.autoExtract;
    }
}
