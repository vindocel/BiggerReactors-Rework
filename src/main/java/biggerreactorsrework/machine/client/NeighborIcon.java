package biggerreactorsrework.machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
//? if <26.1 {
/*import net.minecraft.world.phys.BlockHitResult;
*///?}

/** Item of the block touching one face of a machine. */
final class NeighborIcon {
    private NeighborIcon() {}

    /** Empty for air. */
    static ItemStack of(Level level, BlockPos pos, Direction towardMachine) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return ItemStack.EMPTY;
        //? if >=26.1 {
        ItemStack stack = state.getCloneItemStack(pos, level, false, Minecraft.getInstance().player);
        //?} else {
        /*BlockHitResult hit = new BlockHitResult(pos.getCenter().relative(towardMachine, 0.5), towardMachine, pos, false);
        ItemStack stack = state.getCloneItemStack(hit, level, pos, Minecraft.getInstance().player);
        *///?}
        return stack.isEmpty() ? new ItemStack(state.getBlock()) : stack;
    }
}
