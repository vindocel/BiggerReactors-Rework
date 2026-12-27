package biggerreactorsrework.multiblocks.reactor.tiles;

//? if =26.1.2 || =26.3 {
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorCoolantPort;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorCoolantPortContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorCoolantPortState;
import biggerreactorsrework.multiblocks.reactor.util.ReactorTransitionTank;
import biggerreactorsrework.core.client.gui.api.IHasUpdatableState;
import biggerreactorsrework.core.fluids.FluidHandlerWrapper;
import biggerreactorsrework.core.fluids.IFluidTankHandler;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.validated.IValidatedMultiblock;
import biggerreactorsrework.core.registry.CapabilityRegistration;
import biggerreactorsrework.core.registry.RegisterCapability;
import biggerreactorsrework.core.registry.RegisterTile;
import biggerreactorsrework.core.util.BlockStates;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

//? if =26.1.2 || =26.3 {
import static biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort.PortDirection.*;

@ParametersAreNonnullByDefault
public class ReactorCoolantPortTile extends ReactorBaseTile implements IFluidTankHandler, MenuProvider, IHasUpdatableState<ReactorCoolantPortState>, IEventMultiblock.AssemblyStateTransition {
    // Modified 2026-10-30: refresh output handlers on capability invalidation, including absent neighbors.
    private final biggerreactorsrework.core.capability.NeighborCapability<biggerreactorsrework.core.transfer.FluidTanks, ?> outputCapability =
            biggerreactorsrework.core.capability.NeighborCapability.fluids(this);

    @RegisterTile("reactor_coolant_port")
//?} else if =1.21.1 {
/*import static biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort.PortDirection.*;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ReactorCoolantPortTile extends ReactorBaseTile implements IFluidTankHandler, MenuProvider, IHasUpdatableState<ReactorCoolantPortState>, IEventMultiblock.AssemblyStateTransition {
    // Modified 2026-10-30: refresh output handlers on capability invalidation, including absent neighbors.
    private final biggerreactorsrework.core.capability.NeighborCapability<net.neoforged.neoforge.fluids.capability.IFluidHandler> outputCapability =
            new biggerreactorsrework.core.capability.NeighborCapability<>(this, Capabilities.FluidHandler.BLOCK);

    @RegisterTile("reactor_coolant_port")
*/
//?}
    public static final BlockEntityType.BlockEntitySupplier<ReactorCoolantPortTile> SUPPLIER = new RegisterTile.Producer<>(ReactorCoolantPortTile::new);

//? if =26.1.2 || =26.3 {
    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileFluids(ReactorCoolantPortTile.class);

    public ReactorCoolantPortTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
//?} else if =1.21.1 {
/*    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.FluidHandler.BLOCK, ReactorCoolantPortTile.class);

    public ReactorCoolantPortTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
*/
//?}
        super(TYPE, pos, state);
    }


    @Nullable
//? if =26.1.2 || =26.3 {
    private ReactorTransitionTank transitionTank;

    @Override
    public Object transferSnapshotKey() {
        return transitionTank != null ? transitionTank : this;
    }

    @Override
    public Object transferSnapshot() {
        return transitionTank == null ? null : transitionTank.transferSnapshot();
    }

    @Override
    public void restoreTransferSnapshot(Object snapshot) {
        if (transitionTank != null) {
            transitionTank.restoreTransferSnapshot(snapshot);
        }
    }

    @Override
//?} else if =1.21.1 {
/*    private ReactorTransitionTank transitionTank;

    @Override
*/
//?}
    public int tankCount() {
        if (transitionTank == null) {
            return 0;
        }
        return transitionTank.tankCount();
    }

    @Override
    public long tankCapacity(int tank) {
        if (transitionTank == null) {
            return 0;
        }
        return transitionTank.tankCapacity(tank);
    }

    @Override
    public Fluid fluidTypeInTank(int tank) {
        if (transitionTank == null) {
            return Fluids.EMPTY;
        }
        return transitionTank.maintenanceFluid(tank);
    }

    @Nullable
    @Override
    public DataComponentPatch fluidComponentsInTank(int tank) {
        if (transitionTank == null) {
            return DataComponentPatch.EMPTY;
        }
        return transitionTank.maintenanceComponents(tank);
    }

    @Override
    public long fluidAmountInTank(int tank) {
        if (transitionTank == null) {
            return 0;
        }
        return transitionTank.fluidAmountInTank(tank);
    }

    @Override
    public boolean fluidValidForTank(int tank, Fluid fluid) {
        if (transitionTank == null) {
            return false;
        }
        return transitionTank.fluidValidForTank(tank, fluid);
    }
    @Override public boolean fluidValidForTank(int tank,Fluid fluid,DataComponentPatch components){return transitionTank!=null && transitionTank.fluidValidForTank(tank,fluid,components);}

    @Override
    public long fill(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (transitionTank == null || direction != INLET || isRecoveringInput()) {
            return 0;
        }
        return transitionTank.fill(fluid, components, amount, simulate);
    }

    @Override
    public long drain(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (transitionTank == null || !canDrain()) {
            return 0;
        }
        return transitionTank.maintenanceDrain(outputTank(),fluid, components, amount, simulate);
    }

    // Modified 2026-11-02: controller drains only the sum actually accepted by balanced destinations.
    public long offerFluid(long maximum) {
        neighborChanged();
        if(!connected || !canDrain() || handler==null || transitionTank==null)return 0;
        long amount=Math.min(maximum,transitionTank.fluidAmountInTank(outputTank()));
        return Math.max(0,Math.min(amount,handler.fill(transitionTank.maintenanceFluid(outputTank()),transitionTank.maintenanceComponents(outputTank()),amount,false)));
    }

    private boolean maintenanceCold;

    public boolean isRecoveringInput() {
        return direction == INLET && maintenanceCold;
    }

    private boolean canDrain() {
        return direction != INLET || isRecoveringInput();
    }

    private int outputTank() {
        return isRecoveringInput() ? 0 : 1;
    }
    public long pushFluid() {
        neighborChanged();
        if (!connected || !canDrain() || transitionTank == null) {
            return 0;
        }
        if (handler != null && transitionTank != null) {
            Fluid fluid = transitionTank.maintenanceFluid(outputTank());
            var components = transitionTank.maintenanceComponents(outputTank());
            long amount = transitionTank.fluidAmountInTank(outputTank());
            amount = transitionTank.maintenanceDrain(outputTank(),fluid, components, amount, true);
            amount = handler.fill(fluid, components, amount, false);
            amount = transitionTank.maintenanceDrain(outputTank(),fluid, components, amount, false);
            return amount;
        } else {
            handler = null;
            connected = false;
        }
        return 0;
    }

    private boolean connected = false;
    Direction steamOutputDirection = null;

    IFluidTankHandler handler = null;
    private ReactorAccessPort.PortDirection direction = INLET;
    public final ReactorCoolantPortState reactorCoolantPortState = new ReactorCoolantPortState(this);

    @SuppressWarnings("DuplicatedCode")
    public void neighborChanged() {
        handler = null;
        if (steamOutputDirection == null) {
            connected = false;
            return;
        }
        assert level != null;
        final var capHandler = outputCapability.get(steamOutputDirection);
        connected = false;
        if (capHandler != null) {
            connected = true;
            handler = FluidHandlerWrapper.wrap(capHandler);
        }
    }

    public boolean isInlet() {
        return direction == INLET;
    }

    public void setDirection(ReactorAccessPort.PortDirection direction) {
        if (this.direction != direction) maintenanceCold = false;
        this.direction = direction;
        this.setChanged();
    }

    @Override
//? if =26.1.2 || =26.3 {
    protected void readNBT(CompoundTag compound) {
        maintenanceCold=compound.getBooleanOr("recoverInput", false);
        if (compound.contains("direction")) {
            direction = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorAccessPort.PortDirection.class, compound.getStringOr("direction", ""), ReactorAccessPort.PortDirection.INLET);
        }
//?} else if =1.21.1 {
/*    protected void readNBT(CompoundTag compound) {
        maintenanceCold=compound.getBoolean("recoverInput");
        if (compound.contains("direction")) {
            direction = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorAccessPort.PortDirection.class, compound.getString("direction"), ReactorAccessPort.PortDirection.INLET);
        }
*/
//?}
    }

    @Override

    protected CompoundTag writeNBT() {
        CompoundTag NBT = new CompoundTag();
        NBT.putString("direction", String.valueOf(direction));
        NBT.putBoolean("recoverInput", isRecoveringInput());
        return NBT;
    }

    @Override
    public void runRequest(String requestName, Object requestData) {
        if (requestName.equals("recoverInput")) {
            if (direction == INLET && requestData instanceof Boolean value) {
                maintenanceCold = value;
                setChanged();
            }
            return;
        }
        // Change IO direction.
        if (requestName.equals("setDirection")) {
            // Modified 2026-10-30: reject invalid command types and domains before mutation.
            if (!(requestData instanceof Integer value) || value < 0 || value > 1) return;
            this.setDirection(((Integer) requestData != 0) ? OUTLET : INLET);
            assert level != null;
            level.setBlock(this.worldPosition, this.getBlockState().setValue(PORT_DIRECTION_ENUM_PROPERTY, direction), 3);
        }

        super.runRequest(requestName, requestData);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(ReactorCoolantPort.INSTANCE.getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new ReactorCoolantPortContainer(windowId, this.worldPosition, player);
    }

    @Override

    public ReactorCoolantPortState getState() {
        this.updateState();
        return this.reactorCoolantPortState;
    }

    @Override
    public void updateState() {
        reactorCoolantPortState.maintenanceCold=isRecoveringInput();
        reactorCoolantPortState.direction = (this.direction == INLET);
    }

    @Override
    public void onAssemblyStateTransition(IValidatedMultiblock.AssemblyState oldState, IValidatedMultiblock.AssemblyState newState) {
        assert level != null;
        if (newState == IValidatedMultiblock.AssemblyState.ASSEMBLED) {
            level.setBlock(worldPosition, level.getBlockState(worldPosition).setValue(PORT_DIRECTION_ENUM_PROPERTY, direction), 3);
            steamOutputDirection = getBlockState().getValue(BlockStates.FACING);
            transitionTank = controller().coolantTank();
        } else {
            steamOutputDirection = null;
            transitionTank = null;
        }
        neighborChanged();
    }
}
