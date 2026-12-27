package biggerreactorsrework.multiblocks.turbine.tiles;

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
import biggerreactorsrework.multiblocks.FacingPort;
import biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorCoolantPortTile;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineFluidPort;
import biggerreactorsrework.multiblocks.turbine.containers.TurbineFluidPortContainer;
import biggerreactorsrework.multiblocks.turbine.simulation.ITurbineFluidTank;
import biggerreactorsrework.multiblocks.turbine.state.TurbineFluidPortState;
import biggerreactorsrework.core.fluids.FluidHandlerWrapper;
import biggerreactorsrework.core.fluids.IFluidTankHandler;
import biggerreactorsrework.core.client.gui.api.IHasUpdatableState;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.validated.IValidatedMultiblock;
import biggerreactorsrework.core.registry.CapabilityRegistration;
import biggerreactorsrework.core.registry.RegisterCapability;
import biggerreactorsrework.core.registry.RegisterTile;
import biggerreactorsrework.core.util.BlockStates;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import static biggerreactorsrework.multiblocks.turbine.blocks.TurbineFluidPort.PortDirection.*;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class TurbineFluidPortTile extends TurbineBaseTile implements IFluidTankHandler, MenuProvider, IHasUpdatableState<TurbineFluidPortState>, IEventMultiblock.AssemblyStateTransition.OnAssembly, IEventMultiblock.AssemblyStateTransition.OnDisassembly {
    // Modified 2026-10-30: refresh output handlers after neighbor capability changes.
    private final biggerreactorsrework.core.capability.NeighborCapability<biggerreactorsrework.core.transfer.FluidTanks, ?> outputCapability =
            biggerreactorsrework.core.capability.NeighborCapability.fluids(this);

    @RegisterTile("turbine_fluid_port")
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TurbineFluidPortTile extends TurbineBaseTile implements IFluidTankHandler, MenuProvider, IHasUpdatableState<TurbineFluidPortState>, IEventMultiblock.AssemblyStateTransition.OnAssembly, IEventMultiblock.AssemblyStateTransition.OnDisassembly {
    // Modified 2026-10-30: refresh output handlers after neighbor capability changes.
    private final biggerreactorsrework.core.capability.NeighborCapability<net.neoforged.neoforge.fluids.capability.IFluidHandler> outputCapability =
            new biggerreactorsrework.core.capability.NeighborCapability<>(this, Capabilities.FluidHandler.BLOCK);

    @RegisterTile("turbine_fluid_port")
*/
//?}
    public static final BlockEntityType.BlockEntitySupplier<TurbineFluidPortTile> SUPPLIER = new RegisterTile.Producer<>(TurbineFluidPortTile::new);

//? if =26.1.2 || =26.3 {
    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileFluids(TurbineFluidPortTile.class);

    public TurbineFluidPortTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
//?} else if =1.21.1 {
/*    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.FluidHandler.BLOCK, TurbineFluidPortTile.class);

    public TurbineFluidPortTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
*/
//?}
        super(TYPE, pos, state);
    }


//? if =26.1.2 || =26.3 {
    private ITurbineFluidTank transitionTank;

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
/*    private ITurbineFluidTank transitionTank;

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
        return transitionTank.fluidTypeInTank(tank);
    }

    @Nullable
    @Override
    public DataComponentPatch fluidComponentsInTank(int tank) {
        if (transitionTank == null) {
            return DataComponentPatch.EMPTY;
        }
        return transitionTank.fluidComponentsInTank(tank);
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

    @Override
    public long fill(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (transitionTank == null || direction != INLET) {
            return 0;
        }
        return transitionTank.fill(fluid, DataComponentPatch.EMPTY, amount, simulate);
    }

    @Override
    public long drain(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (transitionTank == null || direction == INLET) {
            return 0;
        }
        return transitionTank.drain(fluid, DataComponentPatch.EMPTY, amount, simulate);
    }

    // Added 2026-11-02: controller drains only the sum actually accepted by balanced destinations.
    public long offerFluid(long maximum) {
        neighborChanged();
        if (!connected || direction == INLET || handler == null || transitionTank == null) return 0;
        long amount = Math.min(maximum, transitionTank.liquidAmount());
        return Math.max(0, Math.min(amount, handler.fill(transitionTank.liquidType(), DataComponentPatch.EMPTY, amount, false)));
    }

    public long pushFluid() {
        neighborChanged();
        if (!connected || direction == INLET) {
            return 0;
        }
        if (handler != null) {
            Fluid fluid = transitionTank.liquidType();
            long amount = transitionTank.liquidAmount();
            amount = transitionTank.drain(fluid, DataComponentPatch.EMPTY, amount, true);
            amount = handler.fill(fluid, DataComponentPatch.EMPTY, amount, false);
            amount = transitionTank.drain(fluid, DataComponentPatch.EMPTY, amount, false);
            return amount;
        } else {
            handler = null;
            connected = false;
        }
        return 0;
    }

    private boolean connected = false;
    Direction waterOutputDirection = null;

    IFluidTankHandler handler = null;
    private TurbineFluidPort.PortDirection direction = INLET;
    private TurbineFluidPort.PortDirection manualDirection = INLET;
    private boolean automaticDirection;
    public final TurbineFluidPortState fluidPortState = new TurbineFluidPortState(this);

    @SuppressWarnings("DuplicatedCode")
    public void neighborChanged() {
        handler = null;
        if (waterOutputDirection == null) {
            connected = false;
            return;
        }
        assert level != null;
        final var outputCap = outputCapability.get(waterOutputDirection);
        if (outputCap == null) {
            connected = false;
            return;
        }
        connected = false;
        if (outputCap != null) {
            connected = true;
            handler = FluidHandlerWrapper.wrap(outputCap);
        }
    }

    public void setDirection(TurbineFluidPort.PortDirection direction) {
        if (automaticDirection) return;
        manualDirection = direction;
        applyDirection(direction);
        setChanged();
    }

    private void applyDirection(TurbineFluidPort.PortDirection direction) {
        this.direction = direction;
        if (level != null && !level.isClientSide() && getBlockState().getValue(PORT_DIRECTION_ENUM_PROPERTY) != direction) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(PORT_DIRECTION_ENUM_PROPERTY, direction));
        }
    }

    public boolean hasAutomaticDirection() {
        return automaticDirection;
    }

    public void configureFluidConnection() {
        var neighbor = FacingPort.find(level, worldPosition, waterOutputDirection);
        boolean neighborIsInlet;
        if (neighbor instanceof HeatExchangerFluidPortTile port && !port.isCondenser()) {
            neighborIsInlet = port.isInlet();
        } else if (neighbor instanceof ReactorCoolantPortTile port) {
            // The calculator's water route connects the reactor directly to the turbine.
            neighborIsInlet = port.isInlet();
        } else {
            automaticDirection = false;
            applyDirection(manualDirection);
            return;
        }
        automaticDirection = true;
        applyDirection(neighborIsInlet ? OUTLET : INLET);
    }

    @Override
    protected void readNBT(CompoundTag compound) {
//? if =26.1.2 || =26.3 {
        if (compound.contains("direction")) {
            manualDirection = biggerreactorsrework.core.util.SavedValues.enumValue(TurbineFluidPort.PortDirection.class, compound.getStringOr("direction", ""), INLET);
        }
//?} else if =1.21.1 {
/*        if (compound.contains("direction")) {
            manualDirection = biggerreactorsrework.core.util.SavedValues.enumValue(TurbineFluidPort.PortDirection.class, compound.getString("direction"), INLET);
        }
*/
//?}
        direction = manualDirection;
    }

    @Override
    protected CompoundTag writeNBT() {
        CompoundTag NBT = new CompoundTag();
        NBT.putString("direction", manualDirection.name());
        return NBT;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void runRequest(String requestName, Object requestData) {
        // Change IO direction.
        if (requestName.equals("setDirection")) {
            // Modified 2026-10-30: reject invalid command types and domains before mutation.
            if (!(requestData instanceof Integer value) || value < 0 || value > 1) return;
            this.setDirection(((Integer) requestData != 0) ? OUTLET : INLET);
        }
        super.runRequest(requestName, requestData);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(TurbineFluidPort.INSTANCE.getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new TurbineFluidPortContainer(windowId, this.worldPosition, player);
    }

    @Nullable
    @Override
    public TurbineFluidPortState getState() {
        this.updateState();
        return this.fluidPortState;
    }

    @Override
    public void updateState() {
        fluidPortState.direction = (this.direction == INLET);
        fluidPortState.automaticDirection = automaticDirection;
    }


    @Override
    public void onAssemblyStateTransition(IValidatedMultiblock.AssemblyState oldState, IValidatedMultiblock.AssemblyState newState) {
        OnAssembly.super.onAssemblyStateTransition(oldState, newState);
        OnDisassembly.super.onAssemblyStateTransition(oldState, newState);
    }

    @Override
    public void onAssembly() {
        this.transitionTank = controller().simulation().fluidTank();
        waterOutputDirection = getBlockState().getValue(BlockStates.FACING);
        level.setBlockAndUpdate(worldPosition, level.getBlockState(worldPosition).setValue(PORT_DIRECTION_ENUM_PROPERTY, direction));
        neighborChanged();
    }

    @Override
    public void onDisassembly() {
        waterOutputDirection = null;
        automaticDirection = false;
        direction = manualDirection;
        transitionTank = null;
        neighborChanged();
    }
}
