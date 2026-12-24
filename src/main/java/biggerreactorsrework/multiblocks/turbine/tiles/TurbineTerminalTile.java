//? if =26.1.2 || =26.3 {
package biggerreactorsrework.multiblocks.turbine.tiles;

import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*package biggerreactorsrework.multiblocks.turbine.tiles;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineTerminal;
import biggerreactorsrework.multiblocks.turbine.containers.TurbineTerminalContainer;
import biggerreactorsrework.multiblocks.turbine.state.TurbineState;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalTile;
import biggerreactorsrework.core.client.gui.api.IHasUpdatableState;
import biggerreactorsrework.core.registry.RegisterTile;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class TurbineTerminalTile extends TurbineBaseTile implements MenuProvider, IHasUpdatableState<TurbineState>, TerminalTile {
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TurbineTerminalTile extends TurbineBaseTile implements MenuProvider, IHasUpdatableState<TurbineState>, TerminalTile {
*/
//?}

    @RegisterTile("turbine_terminal")
    public static final RegisterTile.Producer<TurbineTerminalTile> SUPPLIER = new RegisterTile.Producer<>(TurbineTerminalTile::new);

    public TurbineTerminalTile(BlockEntityType<?> TYPE, BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    public final TurbineState turbineState = new TurbineState(this);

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

    @Override
    public TurbineState getState() {
        this.updateState();
        return new TurbineState(this);
    }

    @Override
    public void updateState() {
        if (nullableController() != null) {
            controller().updateDataPacket(turbineState);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(TurbineTerminal.INSTANCE.getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new TurbineTerminalContainer(windowId, this.worldPosition, playerInventory.player);
    }
}
