//? if =26.1.2 || =26.3 {
package biggerreactorsrework.core.modular.api;

import net.minecraft.world.level.block.Block;
//?} else if =1.21.1 {
/*package biggerreactorsrework.core.modular.api;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.level.block.Block;
*/
//?}
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.LinkedHashMap;
import java.util.function.BiConsumer;
//? if =26.1.2 || =26.3 {
import java.util.function.Function;

@ParametersAreNonnullByDefault
//?} else if =1.21.1 {
/*import java.util.function.Function;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
*/
//?}
public class ModuleRegistry {
    private static final LinkedHashMap<Class<? extends IModularTile>, Function<BlockEntity, TileModule<?>>> tileModuleRegistry = new LinkedHashMap<>();
    private static final LinkedHashMap<Class<? extends IModularBlock>, Function<Block, BlockModule<?>>> blockModuleRegistry = new LinkedHashMap<>();

    /**
     * Registers an ITileModule and the interface the tile class will implement to signal to create an instance at tile creation
     *
     * @param moduleInterface: Interface class that will be implemented by the tile.
     * @param constructor:     Creates an instance of an ITileModule for the given tile with the interface implemented
     */

    public synchronized static <T extends IModularTile> void registerTileModule(Class<T> moduleInterface, Function<T, TileModule<?>> constructor) {
        //noinspection unchecked
        final Function<BlockEntity, TileModule<?>> wrapped = tile -> constructor.apply((T) tile);
        tileModuleRegistry.put(moduleInterface, wrapped);
    }

    public synchronized static <B extends IModularBlock> void registerBlockModule(Class<B> moduleInterface, Function<B, BlockModule<?>> constructor) {
        //noinspection unchecked
        final Function<Block, BlockModule<?>> wrapped = block -> constructor.apply((B) block);
        blockModuleRegistry.put(moduleInterface, wrapped);
    }

    public static void forEachTileModule(BiConsumer<Class<? extends IModularTile>, Function<BlockEntity, TileModule<?>>> callback) {
        tileModuleRegistry.forEach(callback);
    }

    public static void forEachBlockModule(BiConsumer<Class<? extends IModularBlock>, Function<Block, BlockModule<?>>> callback) {
        blockModuleRegistry.forEach(callback);
    }
}
