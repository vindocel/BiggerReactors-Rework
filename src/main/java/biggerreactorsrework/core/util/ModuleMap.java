package biggerreactorsrework.core.util;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
//? if =26.1.2 || =26.3 {
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.world.level.block.entity.BlockEntity;
import biggerreactorsrework.core.modular.api.IModularTile;
import biggerreactorsrework.core.modular.api.TileModule;
import org.joml.Vector3i;
import org.joml.Vector3ic;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.function.Consumer;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class ModuleMap<ModuleType extends TileModule<TileType>, TileType extends BlockEntity & IModularTile> {
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ModuleMap<ModuleType extends TileModule<TileType>, TileType extends BlockEntity & IModularTile> {
*/
//?}

    private final ObjectArrayList<ModuleType> modules;
    @SuppressWarnings("unchecked")
    private final ObjectArrayList<TileType> tiles = ObjectArrayList.wrap((TileType[]) new BlockEntity[0]);
    private final LongArrayList poses = new LongArrayList();
    private final Long2IntLinkedOpenHashMap indexMap = new Long2IntLinkedOpenHashMap();

    {
        indexMap.defaultReturnValue(-1);
    }

    public ModuleMap(ModuleType[] moduleArray) {
        modules = ObjectArrayList.wrap(moduleArray);
    }

    public boolean addModule(final ModuleType module) {
        final TileType tile = module.iface;
        final long posLong = tile.getBlockPos().asLong();
        final int previousIndex = indexMap.put(posLong, modules.size());
        // dont duplicate positions, just overwrite it
        if (previousIndex != -1) {
            indexMap.put(posLong, previousIndex);
            final var oldModule = modules.set(previousIndex, module);
            tiles.set(previousIndex, tile);
            poses.set(previousIndex, posLong);
            return oldModule != module;
        }
        modules.add(module);
        tiles.add(tile);
        poses.add(tile.getBlockPos().asLong());
        return true;
    }

    public void addAll(ModuleMap<ModuleType, TileType> otherMap) {
        otherMap.forEachModule(this::addModule);
    }

    public boolean removeModule(final ModuleType module) {
        final TileType tile = module.iface;
        final long posLong = tile.getBlockPos().asLong();
        final int index = indexMap.remove(posLong);
        if (index == -1) {
            return false;
        }
        final var previousEndModule = modules.remove(modules.size() - 1);
        final var previousEndTile = tiles.remove(tiles.size() - 1);
        final var previousEndPos = poses.removeLong(poses.size() - 1);
        if (index != modules.size()) {
            // shuffle the end to our current position
            indexMap.put(previousEndPos, index);
            modules.set(index, previousEndModule);
            tiles.set(index, previousEndTile);
            poses.set(index, previousEndPos);
        }
        return true;
    }

    public boolean containsPos(BlockPos pos) {
        return getModule(pos) != null;
    }

    public boolean containsPos(Vector3i pos) {
        return getModule(pos) != null;
    }

    @Nullable
    public ModuleType getModule(int x, int y, int z) {
        int index = indexMap.get(BlockPos.asLong(x, y, z));
        if (index == -1) {
            return null;
        }
        return modules.get(index);
    }

    @Nullable
    public ModuleType getModule(BlockPos pos) {
        return getModule(pos.getX(), pos.getY(), pos.getZ());
    }

    @Nullable
    public ModuleType getModule(Vector3ic pos) {
        return getModule(pos.x(), pos.y(), pos.z());
    }

    @Nullable
    public TileType getTile(int x, int y, int z) {
        int index = indexMap.get(BlockPos.asLong(x, y, z));
        if (index == -1) {
            return null;
        }
        return tiles.get(index);
    }

    @Nullable
    public TileType getTile(BlockPos pos) {
        return getTile(pos.getX(), pos.getY(), pos.getZ());
    }

    @Nullable
    public TileType getTile(Vector3ic pos) {
        return getTile(pos.x(), pos.y(), pos.z());

    }

    public void forEachModule(Consumer<ModuleType> consumer) {
        for (int i = 0; i < modules.size(); i++) {
            consumer.accept(modules.get(i));
        }
    }

    public void forEachPos(Consumer<BlockPos> consumer) {
        forEachModule((module) -> consumer.accept(module.iface.getBlockPos()));
    }

    public boolean isEmpty() {
        return modules.isEmpty();
    }

    public int size() {
        return modules.size();
    }

    public TileType[] tileElements() {
        return tiles.elements();
    }

    public ModuleType[] moduleElements() {
        return modules.elements();
    }

    public long[] posElements() {
        return poses.elements();
    }

    @Nullable
    public ModuleType getOne() {
        return modules.get(0);
    }

    public void clear() {
        modules.clear();
        poses.clear();
        tiles.clear();
        indexMap.clear();
    }
}
