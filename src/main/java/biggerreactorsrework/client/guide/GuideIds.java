package biggerreactorsrework.client.guide;

import biggerreactorsrework.BiggerReactors;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

/** Registry entries by their text ids; unknown ids give empty stacks. */
final class GuideIds {
    private GuideIds() { }

    static String own(String path) {
        return BiggerReactors.modid + ":" + path;
    }

    static String of(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    static ItemStack block(String id) {
        return new ItemStack(registered(id));
    }

    //? if >=26.1 {
    static ItemStack item(String id) {
        var key = Identifier.tryParse(id);
        return key != null && BuiltInRegistries.ITEM.containsKey(key) ? new ItemStack(BuiltInRegistries.ITEM.getValue(key)) : ItemStack.EMPTY;
    }

    static Block registered(String id) {
        var key = Identifier.tryParse(id);
        return key != null && BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.getValue(key) : Blocks.AIR;
    }

    static FluidStack fluid(String id) {
        var key = Identifier.tryParse(id);
        return key != null && BuiltInRegistries.FLUID.containsKey(key) ? new FluidStack(BuiltInRegistries.FLUID.getValue(key), 1000) : FluidStack.EMPTY;
    }
    //?} else {
    /*static ItemStack item(String id) {
        var key = ResourceLocation.tryParse(id);
        return key != null && BuiltInRegistries.ITEM.containsKey(key) ? new ItemStack(BuiltInRegistries.ITEM.get(key)) : ItemStack.EMPTY;
    }

    static Block registered(String id) {
        var key = ResourceLocation.tryParse(id);
        return key != null && BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.get(key) : Blocks.AIR;
    }

    static FluidStack fluid(String id) {
        var key = ResourceLocation.tryParse(id);
        return key != null && BuiltInRegistries.FLUID.containsKey(key) ? new FluidStack(BuiltInRegistries.FLUID.get(key), 1000) : FluidStack.EMPTY;
    }
    *///?}
}
