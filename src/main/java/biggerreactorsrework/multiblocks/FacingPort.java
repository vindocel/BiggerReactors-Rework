package biggerreactorsrework.multiblocks;

import biggerreactorsrework.core.util.BlockStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

import static biggerreactorsrework.core.multiblock.IAssemblyStateBlock.ASSEMBLED;

public final class FacingPort {
    private FacingPort() {
    }

    @Nullable
    public static BlockEntity find(@Nullable Level level, BlockPos pos, @Nullable Direction outward) {
        if (level == null || level.isClientSide() || outward == null) return null;
        BlockPos neighbor = pos.relative(outward);
        if (!level.hasChunkAt(neighbor)) return null;
        var state = level.getBlockState(neighbor);
        if (!state.hasProperty(ASSEMBLED) || !state.getValue(ASSEMBLED)
                || !state.hasProperty(BlockStates.FACING) || state.getValue(BlockStates.FACING) != outward.getOpposite()) {
            return null;
        }
        return level.getBlockEntity(neighbor);
    }
}
