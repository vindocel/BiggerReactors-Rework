//? if =26.1.2 || =26.3 {
package biggerreactorsrework.multiblocks.turbine.blocks;

import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*package biggerreactorsrework.multiblocks.turbine.blocks;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import biggerreactorsrework.multiblocks.turbine.tiles.TurbineTerminalTile;
import biggerreactorsrework.core.multiblock.IAssemblyStateBlock;
import biggerreactorsrework.core.multiblock.rectangular.IFaceDirectionBlock;
import biggerreactorsrework.core.registry.RegisterBlock;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class TurbineTerminal extends TurbineBaseBlock implements IAssemblyStateBlock, IFaceDirectionBlock {
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TurbineTerminal extends TurbineBaseBlock implements IAssemblyStateBlock, IFaceDirectionBlock {
*/
//?}

//? if =26.1.2 || =26.3 {
    @RegisterBlock(name = "turbine_terminal", tileEntityClass = TurbineTerminalTile.class)
    public static final TurbineTerminal INSTANCE = biggerreactorsrework.core.registry.RegistryIds.named("turbine_terminal", () -> new TurbineTerminal());

    public TurbineTerminal() {
//?} else if =1.21.1 {
/*    @RegisterBlock(name = "turbine_terminal", tileEntityClass = TurbineTerminalTile.class)
    public static final TurbineTerminal INSTANCE = new TurbineTerminal();

    public TurbineTerminal() {
*/
//?}
        super();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return TurbineTerminalTile.SUPPLIER.create(pos, state);
    }

    @Override
    public boolean usesTurbineState() {
        return true;
    }

    /** Faces the player until the multiblock is assembled. */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(biggerreactorsrework.core.util.BlockStates.FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }

    /** Added 2026-12-24: lights the room but not its own faces, which take the light in front like the wall around. */
    @Override
    public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return biggerreactorsrework.multiblocks.MachineLighting.ownPosition(state, level, pos);
    }
}
