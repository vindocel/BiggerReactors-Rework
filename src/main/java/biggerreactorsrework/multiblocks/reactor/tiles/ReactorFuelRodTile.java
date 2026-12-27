//? if =26.1.2 || =26.3 {
package biggerreactorsrework.multiblocks.reactor.tiles;

import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*package biggerreactorsrework.multiblocks.reactor.tiles;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import biggerreactorsrework.core.registry.RegisterTile;

//? if =26.1.2 || =26.3 {
import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
//?} else if =1.21.1 {
/*import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
*/
//?}
public class ReactorFuelRodTile extends ReactorBaseTile {

    @RegisterTile("reactor_fuel_rod")
    public static final BlockEntityType.BlockEntitySupplier<ReactorFuelRodTile> SUPPLIER = new RegisterTile.Producer<>(ReactorFuelRodTile::new);

    public ReactorFuelRodTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    public long lastCheckedTick = 0;

    public long fuel = 0;
    public long waste = 0;
    /** Added 2026-12-24: blutonium part of this rod's fuel while the reactor is disassembled. */
    public double blutoniumShare = 0;
    /** Added 2026-12-24: how blue the fuel is drawn, 0 (uranium) to {@link #BLUTONIUM_STEPS}; set by the controller. */
    public volatile int blutoniumStep = 0;
    public static final int BLUTONIUM_STEPS = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.ROD_STEPS;

    @Override
    protected void readNBT(CompoundTag compound) {
//? if =26.1.2 || =26.3 {
        super.readNBT(compound);
        fuel = compound.getLongOr("fuel", 0L);
        waste = compound.getLongOr("waste", 0L);
        blutoniumShare = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.valid(compound.getDoubleOr("blutoniumShare", 0));
        blutoniumStep = Math.clamp(compound.getIntOr("blutoniumStep", 0), 0, BLUTONIUM_STEPS);
    }
//?} else if =1.21.1 {
/*        super.readNBT(compound);
        fuel = compound.getLong("fuel");
        waste = compound.getLong("waste");
        blutoniumShare = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.valid(compound.getDouble("blutoniumShare"));
        blutoniumStep = Math.clamp(compound.getInt("blutoniumStep"), 0, BLUTONIUM_STEPS);
    }
*/
//?}

    @Override

    protected CompoundTag writeNBT() {
        CompoundTag compound = super.writeNBT();
        compound.putLong("fuel", fuel);
        compound.putLong("waste", waste);
        compound.putDouble("blutoniumShare", blutoniumShare);
        compound.putInt("blutoniumStep", blutoniumStep);
        return compound;
    }

    @Override
    protected CompoundTag getUpdateNBT() {
        var tag = new CompoundTag();
        tag.putInt("blutoniumStep", blutoniumStep);
        return tag;
    }

    @Override
    protected void handleUpdateNBT(CompoundTag tag) {
//? if =26.1.2 || =26.3 {
        int step = Math.clamp(tag.getIntOr("blutoniumStep", 0), 0, BLUTONIUM_STEPS);
//?} else if =1.21.1 {
/*        int step = Math.clamp(tag.getInt("blutoniumStep"), 0, BLUTONIUM_STEPS);
*/
//?}
        if (step == blutoniumStep || level == null) return;
        blutoniumStep = step;
//? if =1.21.1 {
/*        requestModelDataUpdate();
*/
//?}
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
    }
}
