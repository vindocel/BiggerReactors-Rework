package biggerreactorsrework.multiblocks.heatexchanger.tiles;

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
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.capabilities.Capabilities;
import biggerreactorsrework.core.transfer.SimpleTank;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock;
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock;
*/
//?}
import biggerreactorsrework.multiblocks.heatexchanger.containers.HeatExchangerFluidPortContainer;
import biggerreactorsrework.multiblocks.heatexchanger.state.HeatExchangerFluidPortState;
import biggerreactorsrework.multiblocks.FacingPort;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorCoolantPortTile;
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

import static biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock.CONDENSER;
//? if =26.1.2 || =26.3 {
import static biggerreactorsrework.core.util.BlockStates.PORT_DIRECTION;


@ParametersAreNonnullByDefault
public class HeatExchangerFluidPortTile extends HeatExchangerBaseTile implements IFluidTankHandler, IEventMultiblock.AssemblyStateTransition.OnAssembly, IEventMultiblock.AssemblyStateTransition.OnDisassembly, MenuProvider, IHasUpdatableState<HeatExchangerFluidPortState> {
    // Modified 2026-10-30: refresh output handlers after neighbor capability changes.
    private final biggerreactorsrework.core.capability.NeighborCapability<biggerreactorsrework.core.transfer.FluidTanks, ?> outputCapability =
            biggerreactorsrework.core.capability.NeighborCapability.fluids(this);

    public long lastCheckedTick;
//?} else if =1.21.1 {
/*import static biggerreactorsrework.core.util.BlockStates.PORT_DIRECTION;


@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class HeatExchangerFluidPortTile extends HeatExchangerBaseTile implements IFluidTankHandler, IEventMultiblock.AssemblyStateTransition.OnAssembly, IEventMultiblock.AssemblyStateTransition.OnDisassembly, MenuProvider, IHasUpdatableState<HeatExchangerFluidPortState> {
    // Modified 2026-10-30: refresh output handlers after neighbor capability changes.
    private final biggerreactorsrework.core.capability.NeighborCapability<net.neoforged.neoforge.fluids.capability.IFluidHandler> outputCapability =
            new biggerreactorsrework.core.capability.NeighborCapability<>(this, Capabilities.FluidHandler.BLOCK);

    public long lastCheckedTick;
*/
//?}

    @RegisterTile("heat_exchanger_fluid_port")
    public static final BlockEntityType.BlockEntitySupplier<HeatExchangerFluidPortTile> SUPPLIER = new RegisterTile.Producer<>(HeatExchangerFluidPortTile::new);

//? if =26.1.2 || =26.3 {
    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileFluids(HeatExchangerFluidPortTile.class);

    public HeatExchangerFluidPortTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
//?} else if =1.21.1 {
/*    @RegisterCapability
    private static final CapabilityRegistration FLUID_HANDLER_CAP_REGISTRATION = CapabilityRegistration.tileCap(Capabilities.FluidHandler.BLOCK, HeatExchangerFluidPortTile.class);

    public HeatExchangerFluidPortTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
*/
//?}
        super(tileEntityTypeIn, pos, state);
    }



    private biggerreactorsrework.util.FluidTransitionTank HETank;

    public void setHETank(biggerreactorsrework.util.FluidTransitionTank HETank) {
        this.HETank = HETank;
    }

    private boolean inlet = true;
    private boolean manualInlet = true;
    private boolean directionConfigured;
    private boolean automaticDirection;
    private boolean condenser = true;

    public void setInlet(boolean inlet) {
        if (automaticDirection) return;
        manualInlet = inlet;
        directionConfigured = true;
        applyInlet(inlet);
    }

    public boolean manualInlet() {
        return manualInlet;
    }

    public boolean isDirectionConfigured() {
        return directionConfigured;
    }

    public boolean hasAutomaticDirection() {
        return automaticDirection;
    }

    public boolean applyAutomaticDirection(@Nullable Boolean override) {
        automaticDirection = override != null;
        boolean expected = override == null ? manualInlet : override;
        if (inlet == expected) return false;
        applyInlet(expected);
        return true;
    }

    private void applyInlet(boolean inlet) {
        assert level != null;
        if (this.inlet != inlet) maintenanceCold = false;
        this.inlet = inlet;
        level.setBlock(this.getBlockPos(), this.getBlockState().setValue(PORT_DIRECTION, inlet), 3);
        setChanged();
    }

    public void setInletOtherOutlet(boolean inlet) {
        if (nullableController() != null) controller().setInletPort(this, inlet);
    }

    public boolean isInlet() {
        return inlet;
    }

    @Nullable
    public ReactorCoolantPortTile facingReactorPort() {
        if (condenser && FacingPort.find(level, worldPosition, outputDirection) instanceof ReactorCoolantPortTile port) {
            return port;
        }
        return null;
    }

    public void setCondenser(boolean condenser) {
        this.condenser = condenser;
        assert level != null;
        level.setBlock(this.getBlockPos(), this.getBlockState().setValue(CONDENSER, condenser), 3);
    }

    public boolean isCondenser() {
        return condenser;
//? if =26.1.2 || =26.3 {
    }

    @Override
    public Object transferSnapshotKey() {
        return HETank != null ? HETank : this;
    }

    @Override
    public Object transferSnapshot() {
        return HETank == null ? null : HETank.transferSnapshot();
    }

    @Override
    public void restoreTransferSnapshot(Object snapshot) {
        if (HETank != null) {
            HETank.restoreTransferSnapshot(snapshot);
        }
    }

    @Override
//?} else if =1.21.1 {
/*    }

    @Override
*/
//?}
    public int tankCount() {
        if (HETank == null) {
            return 0;
        }
        return HETank.tankCount();
    }

    @Override
    public long tankCapacity(int tank) {
        if (HETank == null) {
            return 0;
        }
        return HETank.tankCapacity(tank);
    }


    @Override
    public Fluid fluidTypeInTank(int tank) {
        if (HETank == null) {
            return Fluids.EMPTY;
        }
        return HETank.maintenanceFluid(tank);
    }

    @Nullable
    @Override
    public DataComponentPatch fluidComponentsInTank(int tank) {
        if (HETank == null) {
            return DataComponentPatch.EMPTY;
        }
        return HETank.maintenanceComponents(tank);
    }

    @Override
    public long fluidAmountInTank(int tank) {
        if (HETank == null) {
            return 0;
        }
        return HETank.fluidAmountInTank(tank);
    }

    @Override
    public boolean fluidValidForTank(int tank, Fluid fluid) {
        if (HETank == null) {
            return false;
        }
        return HETank.fluidValidForTank(tank, fluid);
    }
    @Override public boolean fluidValidForTank(int tank,Fluid fluid,DataComponentPatch components){return HETank!=null && HETank.fluidValidForTank(tank,fluid,components);}

    @Override
    public long fill(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (HETank == null || !inlet || isRecoveringInput()) {
            return 0;
        }
        return HETank.fill(fluid, components, amount, simulate);
    }

    @Override
    public long drain(Fluid fluid, DataComponentPatch components, long amount, boolean simulate) {
        if (HETank == null || !canDrain()) {
            return 0;
        }
        return HETank.maintenanceDrain(outputTank(),fluid, components, amount, simulate);
    }


    // Modified 2026-11-02: controller drains only the sum actually accepted by balanced destinations.
    public long offerFluid(long maximum) {
        neighborChanged();
        if(!connected || !canDrain() || handler==null || HETank==null)return 0;
        long amount=Math.min(maximum,HETank.fluidAmountInTank(outputTank()));
        return Math.max(0,Math.min(amount,handler.fill(HETank.maintenanceFluid(outputTank()),HETank.maintenanceComponents(outputTank()),amount,false)));
    }

    private boolean maintenanceCold;

    public boolean isRecoveringInput() {
        return inlet && maintenanceCold;
    }

    private boolean canDrain() {
        return !inlet || isRecoveringInput();
    }

    private int outputTank() {
        return isRecoveringInput() ? 0 : 1;
    }
    public long pushFluid() {
        neighborChanged();
        if (!connected || !canDrain() || HETank == null) {
            return 0;
        }
        if (handler != null) {
            Fluid fluid = HETank.maintenanceFluid(outputTank());
            var components = HETank.maintenanceComponents(outputTank());
            long amount = HETank.fluidAmountInTank(outputTank());
            amount = HETank.maintenanceDrain(outputTank(),fluid, components, amount, true);
            amount = handler.fill(fluid, components, amount, false);
            amount = HETank.maintenanceDrain(outputTank(),fluid, components, amount, false);
            return amount;
        } else {
            handler = null;
            connected = false;
        }
        return 0;
    }

    private boolean connected = false;
    Direction outputDirection = null;
//? if =26.1.2 || =26.3 {
    IFluidTankHandler handler = null;
    SimpleTank EMPTY_TANK = new SimpleTank(0);

    @SuppressWarnings("DuplicatedCode")
//?} else if =1.21.1 {
/*    IFluidTankHandler handler = null;
    FluidTank EMPTY_TANK = new FluidTank(0);

    @SuppressWarnings("DuplicatedCode")
*/
//?}
    public void neighborChanged() {
        handler = null;
        if (outputDirection == null) {
            connected = false;
            return;
        }
        assert level != null;
        final var outputCap = outputCapability.get(outputDirection);
        connected = false;
        if (outputCap != null) {
            connected = true;
            handler = FluidHandlerWrapper.wrap(outputCap);
        }
    }

    @Override
//? if =26.1.2 || =26.3 {
    protected void readNBT(CompoundTag compound) {
        maintenanceCold=compound.getBooleanOr("recoverInput", false);
        super.readNBT(compound);
        manualInlet = inlet = compound.getBooleanOr("inlet", false);
        directionConfigured = compound.getBooleanOr("directionConfigured", compound.contains("inlet"));
    }
//?} else if =1.21.1 {
/*    protected void readNBT(CompoundTag compound) {
        maintenanceCold=compound.getBoolean("recoverInput");
        super.readNBT(compound);
        manualInlet = inlet = compound.getBoolean("inlet");
        directionConfigured = compound.contains("directionConfigured")
                ? compound.getBoolean("directionConfigured") : compound.contains("inlet");
    }
*/
//?}


    @Override
    protected CompoundTag writeNBT() {
        CompoundTag nbt = super.writeNBT();
        nbt.putBoolean("inlet", manualInlet);
        nbt.putBoolean("directionConfigured", directionConfigured);
        nbt.putBoolean("recoverInput", isRecoveringInput());
        return nbt;
    }

    @Override
    public void onAssemblyStateTransition(IValidatedMultiblock.AssemblyState oldState, IValidatedMultiblock.AssemblyState newState) {
        OnAssembly.super.onAssemblyStateTransition(oldState, newState);
        OnDisassembly.super.onAssemblyStateTransition(oldState, newState);
    }

    @Override
    public void onAssembly() {
        outputDirection = getBlockState().getValue(BlockStates.FACING);
        if (getBlockState().getValue(PORT_DIRECTION) != inlet) applyInlet(inlet);
        neighborChanged();
    }

    @Override
    public void onDisassembly() {
        outputDirection = null;
        automaticDirection = false;
        inlet = manualInlet;
        HETank = null;
        neighborChanged();
    }

    private final HeatExchangerFluidPortState state = new HeatExchangerFluidPortState(this);

    @Override
    public HeatExchangerFluidPortState getState() {
        return state;
    }

    @Override
    public void updateState() {
        state.direction = isInlet();
        state.automaticDirection = automaticDirection;
        state.maintenanceCold=isRecoveringInput();
        state.condenser = isCondenser();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(HeatExchangerFluidPortBlock.INSTANCE.getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new HeatExchangerFluidPortContainer(windowId, this.worldPosition, player);
    }

    @Override
    public void runRequest(String requestName, Object requestData) {
        if (requestName.equals("recoverInput")) {
            if (inlet && requestData instanceof Boolean value) {
                maintenanceCold = value;
                setChanged();
            }
            return;
        }
        if (requestName.equals("setDirection")) {
            // Modified 2026-10-30: reject invalid command types and domains before mutation.
            if (!(requestData instanceof Integer value) || value < 0 || value > 1) return;
            int direction = (Integer) requestData;
            setInletOtherOutlet(direction == 0);
        }

        super.runRequest(requestName, requestData);
    }
}
