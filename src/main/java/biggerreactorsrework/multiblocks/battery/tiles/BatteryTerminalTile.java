package biggerreactorsrework.multiblocks.battery.tiles;

//? if =26.1.2 || =26.3 {
import biggerreactorsrework.core.registry.RegisterTile;
import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*import biggerreactorsrework.core.registry.RegisterTile;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalTile;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.ParametersAreNonnullByDefault;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class BatteryTerminalTile extends BatteryBaseTile implements TerminalTile {
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class BatteryTerminalTile extends BatteryBaseTile implements TerminalTile {
*/
//?}

    @RegisterTile("battery_terminal")
    public static final RegisterTile.Producer<BatteryTerminalTile> SUPPLIER = new RegisterTile.Producer<>(BatteryTerminalTile::new);

    public BatteryTerminalTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    private TerminalDisplay display = TerminalDisplay.EMPTY;

    @Override
    public TerminalDisplay terminalDisplay() {
        return display;
    }

    @Override
    public void setTerminalDisplay(TerminalDisplay display) {
        this.display = display;
    }

    @Override
    protected net.minecraft.nbt.CompoundTag writeNBT() {
        var tag = super.writeNBT();
        tag.put("display", TerminalDisplay.Tags.save(display));
        return tag;
    }

    @Override
    protected void readNBT(net.minecraft.nbt.CompoundTag tag) {
        super.readNBT(tag);
//? if =26.1.2 || =26.3 {
        display = TerminalDisplay.Tags.load(tag.getCompoundOrEmpty("display"));
//?} else if =1.21.1 {
/*        display = TerminalDisplay.Tags.load(tag.getCompound("display"));
*/
//?}
    }

    @Override
    protected net.minecraft.nbt.CompoundTag getUpdateNBT() {
        return writeNBT();
    }

    @Override
    protected void handleUpdateNBT(net.minecraft.nbt.CompoundTag tag) {
        readNBT(tag);
    }
}
