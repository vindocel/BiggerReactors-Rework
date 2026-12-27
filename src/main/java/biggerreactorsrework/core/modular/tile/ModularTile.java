package biggerreactorsrework.core.modular.tile;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if =26.1.2 || =26.3 {
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import biggerreactorsrework.core.transfer.TagValues;
import net.neoforged.neoforge.common.NeoForge;
//?} else if =1.21.1 {
/*import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
*/
//?}
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import biggerreactorsrework.core.debug.DebugInfo;
import biggerreactorsrework.core.debug.IDebuggable;
import biggerreactorsrework.core.modular.api.IModularTile;
import biggerreactorsrework.core.modular.api.ModuleRegistry;
import biggerreactorsrework.core.modular.api.TileModule;
import biggerreactorsrework.core.util.NonnullDefault;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@NonnullDefault
public class ModularTile extends BlockEntity implements IModularTile, IDebuggable {
    // Modified 2026-10-28: audio snapshots are synchronized, not persisted simulation data.
    public biggerreactorsrework.audio.MachineAudioState machineAudio = biggerreactorsrework.audio.MachineAudioState.EMPTY;
//? if =26.1.2 || =26.3 {
    private void readMachineAudio(CompoundTag tag) {
        if (tag.contains("machine_audio")) machineAudio = biggerreactorsrework.audio.MachineAudioState.load(tag.getCompoundOrEmpty("machine_audio"));
        if (level != null && level.isClientSide() && biggerreactorsrework.audio.MachineAudio.supported(this))
            biggerreactorsrework.audio.MachineAudio.clientUpdate.accept(this);
//?} else if =1.21.1 {
/*    private void readMachineAudio(CompoundTag tag) {
        if (tag.contains("machine_audio")) machineAudio = biggerreactorsrework.audio.MachineAudioState.load(tag.getCompound("machine_audio"));
        if (level != null && level.isClientSide && biggerreactorsrework.audio.MachineAudio.supported(this))
            biggerreactorsrework.audio.MachineAudio.clientUpdate.accept(this);
*/
//?}
    }
    private boolean writeMachineAudio(CompoundTag tag) {
        if (!biggerreactorsrework.audio.MachineAudio.supported(this)) return false;
        tag.put("machine_audio", machineAudio.save());
        return true;
    }

    public static final Logger MODULE_LOGGER = LogManager.getLogger("BiggerReactors-Rework/ModularTile");

    boolean removed = false;
    private final Object2ObjectOpenHashMap<Class<?>, TileModule<?>> modules = new Object2ObjectOpenHashMap<>();
    private final ArrayList<TileModule<?>> moduleList = new ArrayList<>();
    private final List<TileModule<?>> moduleListRO = Collections.unmodifiableList(moduleList);

    public ModularTile(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, pos, state);
        Class<?> thisClazz = this.getClass();
        ModuleRegistry.forEachTileModule((clazz, constructor) -> {
            if (clazz.isAssignableFrom(thisClazz)) {
                TileModule<?> module = constructor.apply(this);
                modules.put(clazz, module);
                moduleList.add(module);
            }
        });
        moduleList.forEach(TileModule::postModuleConstruction);
    }

    @Nullable
    public TileModule<?> module(Class<?> interfaceClazz) {
        return modules.get(interfaceClazz);
    }

    @Override
    public List<TileModule<?>> modules() {
        return moduleListRO;
    }

    @Override
    public final void clearRemoved() {
        super.clearRemoved();
    }

    private static final Object2ObjectOpenHashMap<Level, ObjectArrayList<ModularTile>> clientWorldUnloadEventTiles = new Object2ObjectOpenHashMap<>();
    private static final Object2ObjectOpenHashMap<Level, ObjectArrayList<ModularTile>> serverWorldUnloadEventTiles = new Object2ObjectOpenHashMap<>();
    private int index = -1;

    static {
        NeoForge.EVENT_BUS.addListener(ModularTile::serverStopEvent);
        NeoForge.EVENT_BUS.addListener(ModularTile::worldUnloadEvent);
    }

    private static void worldUnloadEvent(LevelEvent.Unload unload) {
        var removed = (unload.getLevel().isClientSide() ? clientWorldUnloadEventTiles : serverWorldUnloadEventTiles).remove((Level) unload.getLevel());
        if (removed != null) {
            for (int i = 0; i < removed.size(); i++) {
                removed.get(i).remove(true);
            }
        }
    }

    private static void serverStopEvent(ServerStoppedEvent stoppedEvent) {
        serverWorldUnloadEventTiles.clear();
    }

    @Override
    public final void onLoad() {
        assert level != null;
        super.onLoad();
        // Modified 2026-10-30: a revived tile must release its modules again on the next unload.
        removed = false;
        moduleList.forEach(TileModule::onAdded);
//? if =26.1.2 || =26.3 {
        onAdded();
        if (level.isClientSide() && biggerreactorsrework.audio.MachineAudio.supported(this))
            biggerreactorsrework.audio.MachineAudio.clientUpdate.accept(this);
//?} else if =1.21.1 {
/*        onAdded();
        if (level.isClientSide && biggerreactorsrework.audio.MachineAudio.supported(this))
            biggerreactorsrework.audio.MachineAudio.clientUpdate.accept(this);
*/
//?}
        var worldUnloadTiles = (level.isClientSide() ? clientWorldUnloadEventTiles : serverWorldUnloadEventTiles).computeIfAbsent(level, __ -> new ObjectArrayList<>());
        index = worldUnloadTiles.size();
        worldUnloadTiles.add(this);
    }

    public void onAdded() {
    }

    @Override
    public final void setRemoved() {
        super.setRemoved();
        remove(false);
    }

    @Override
    public final void onChunkUnloaded() {
        super.onChunkUnloaded();
        remove(true);
    }

    private void remove(boolean chunkUnload) {
        if (removed) {
            return;
        }
        assert level != null;
        onRemoved(chunkUnload);
        moduleList.forEach(module -> module.onRemoved(chunkUnload));
        removed = true;
        if (index == -1) {
            return;
        }
        var worldUnloadTiles = (level.isClientSide() ? clientWorldUnloadEventTiles : serverWorldUnloadEventTiles).get(level);
        // Modified 2026-12-24: the list may already be cleared when a level unloads after a crash.
        if (worldUnloadTiles != null && index < worldUnloadTiles.size()) {
            var arrayTile = worldUnloadTiles.get(index);
            if (arrayTile == this) {
                var removed = worldUnloadTiles.pop();
                if (removed != this) {
                    removed.index = index;
                    worldUnloadTiles.set(index, removed);
                }
                this.index = -1;
            }
        }
    }

    public void onRemoved(@SuppressWarnings("unused") boolean chunkUnload) {
    }

//? if =26.1.2 || =26.3 {
    @Override
    protected final void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        nbtRegistries = input.lookup();
        CompoundTag compound = TagValues.read(input);
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompoundOrEmpty("local");
            readNBT(local);
        }
        CompoundTag subNBTs = compound.getCompoundOrEmpty("sub");
        for (var module : moduleList) {
//?} else if =1.21.1 {
/*    @Override
    protected final void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        nbtRegistries = registries;
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompound("local");
            readNBT(local);
        }
        CompoundTag subNBTs = compound.getCompound("sub");
        for (var module : moduleList) {
*/
//?}
            String key = module.saveKey();
//? if =26.1.2 || =26.3 {
            if (key != null && subNBTs.contains(key)) {
                CompoundTag nbt = subNBTs.getCompoundOrEmpty(key);
                module.readNBT(nbt);
//?} else if =1.21.1 {
/*            if (key != null && subNBTs.contains(key)) {
                CompoundTag nbt = subNBTs.getCompound(key);
                module.readNBT(nbt);
*/
//?}
            }
        }
    }

    @Nullable
    private CompoundTag subNBTs(Function<TileModule<?>, CompoundTag> nbtSupplier) {
        CompoundTag subNBTs = new CompoundTag();
        for (var module : moduleList) {
            CompoundTag nbt = nbtSupplier.apply(module);
            if (nbt != null) {
                String key = module.saveKey();
                if (key != null) {
                    if (subNBTs.contains(key)) {
                        MODULE_LOGGER.warn("Multiple modules with the same save key \"" + key + "\" for tile type \"" + getClass().getSimpleName() + "\" at " + getBlockPos());
                    }
                    subNBTs.put(key, nbt);
                }
            }
        }
        if (subNBTs.isEmpty()) {
            return null;
        }
        return subNBTs;
    }

//? if =26.1.2 || =26.3 {
    @Override
    protected final void saveAdditional(ValueOutput output) {
        CompoundTag subNBTs = subNBTs(TileModule::writeNBT);
        if (subNBTs != null) {
            output.store("sub", CompoundTag.CODEC, subNBTs);
        }

        CompoundTag localNBT = writeNBT();
        if (!localNBT.isEmpty()) {
            output.store("local", CompoundTag.CODEC, localNBT);
        }
//?} else if =1.21.1 {
/*    @Override
    protected final void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        nbtRegistries = registries;
        CompoundTag subNBTs = subNBTs(TileModule::writeNBT);
        if (subNBTs != null) {
            nbt.put("sub", subNBTs);
        }

        CompoundTag localNBT = writeNBT();
        if (!localNBT.isEmpty()) {
            nbt.put("local", localNBT);
        }
*/
//?}
    }

    protected void readNBT(CompoundTag compound) {
    }

    protected CompoundTag writeNBT() {
        return new CompoundTag();
    }

    private static final CompoundTag EMPTY_TAG = new CompoundTag();

    /**
     * Registry access for the NBT callbacks (item stacks and other registry-backed values need it in 1.21).
     * Set by every save/load/sync entry point before the callbacks run.
     */
    @Nullable
    protected HolderLookup.Provider nbtRegistries;

    protected HolderLookup.Provider registries() {
        if (nbtRegistries != null) {
            return nbtRegistries;
        }
        assert level != null;
        return level.registryAccess();
    }

//? if =26.1.2 || =26.3 {
    @Override
    public final void handleUpdateTag(ValueInput input) {
        nbtRegistries = input.lookup();
        applyUpdateTag(TagValues.read(input));
    }

    protected final void applyUpdateTag(CompoundTag compound) {
        readMachineAudio(compound);
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompoundOrEmpty("local");
            handleDataNBT(local);
        }
        CompoundTag subNBTs = compound.getCompoundOrEmpty("sub");
        for (var module : moduleList) {
//?} else if =1.21.1 {
/*    @Override
    public final void handleUpdateTag(CompoundTag compound, HolderLookup.Provider registries) {
        super.handleUpdateTag(compound, registries);
        nbtRegistries = registries;
        readMachineAudio(compound);
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompound("local");
            handleDataNBT(local);
        }
        CompoundTag subNBTs = compound.getCompound("sub");
        for (var module : moduleList) {
*/
//?}
            String key = module.saveKey();
            if (key != null) {
                CompoundTag nbt = EMPTY_TAG;
//? if =26.1.2 || =26.3 {
                if (subNBTs.contains(key)) {
                    nbt = subNBTs.getCompoundOrEmpty(key);
                }
//?} else if =1.21.1 {
/*                if (subNBTs.contains(key)) {
                    nbt = subNBTs.getCompound(key);
                }
*/
//?}
                module.handleDataNBT(nbt);
                if (nbt == EMPTY_TAG && !nbt.isEmpty()) {
//? if =26.1.2 || =26.3 {
                    MODULE_LOGGER.warn("Module " + key + " wrote to NBT in read!");
                    for (var str : EMPTY_TAG.keySet().toArray(new String[0])) {
                        EMPTY_TAG.remove(str);
//?} else if =1.21.1 {
/*                    MODULE_LOGGER.warn("Module " + key + " wrote to NBT in read!");
                    for (var str : EMPTY_TAG.getAllKeys().toArray(new String[0])) {
                        EMPTY_TAG.remove(str);
*/
//?}
                    }
                }
            }
        }
    }

    @Override
    public final CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag nbt = super.getUpdateTag(registries);
        nbtRegistries = registries;
        writeMachineAudio(nbt);
        CompoundTag subNBTs = subNBTs(TileModule::getDataNBT);
        if (subNBTs != null) {
            nbt.put("sub", subNBTs);
        }
        CompoundTag localNBT = getDataNBT();
        if (!localNBT.isEmpty()) {
            nbt.put("local", localNBT);
        }
        return nbt;
    }

    protected void handleDataNBT(CompoundTag nbt) {
        // mimmicks behavior of IForgeTileEntity
        readNBT(nbt);
    }

    protected CompoundTag getDataNBT() {
        return writeNBT();
    }

//? if =26.1.2 || =26.3 {
    @Override
    public final void onDataPacket(Connection net, ValueInput input) {
        nbtRegistries = input.lookup();
        CompoundTag compound = TagValues.read(input);
        readMachineAudio(compound);
        assert level != null;
        // getters are client only, so, cant grab it on the server even if i want to
        if (!level.isClientSide()) {
            return;
        }
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompoundOrEmpty("local");
            handleUpdateNBT(local);
        }
        CompoundTag subNBTs = compound.getCompoundOrEmpty("sub");
        for (var module : moduleList) {
//?} else if =1.21.1 {
/*    @Override
    public final void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        nbtRegistries = registries;
        readMachineAudio(pkt.getTag());
        assert level != null;
        // getters are client only, so, cant grab it on the server even if i want to
        if (!level.isClientSide) {
            return;
        }
        CompoundTag compound = pkt.getTag();
        if (compound.contains("local")) {
            CompoundTag local = compound.getCompound("local");
            handleUpdateNBT(local);
        }
        CompoundTag subNBTs = compound.getCompound("sub");
        for (var module : moduleList) {
*/
//?}
            String key = module.saveKey();
//? if =26.1.2 || =26.3 {
            if (key != null && subNBTs.contains(key)) {
                CompoundTag nbt = subNBTs.getCompoundOrEmpty(key);
                module.handleUpdateNBT(nbt);
//?} else if =1.21.1 {
/*            if (key != null && subNBTs.contains(key)) {
                CompoundTag nbt = subNBTs.getCompound(key);
                module.handleUpdateNBT(nbt);
*/
//?}
            }
        }
    }

    @Nullable
    @Override
    public final ClientboundBlockEntityDataPacket getUpdatePacket() {
        boolean sendPacket = false;
        CompoundTag subNBTs = subNBTs(TileModule::getUpdateNBT);
        CompoundTag nbt = new CompoundTag();
        sendPacket = writeMachineAudio(nbt);
        if (subNBTs != null) {
            nbt.put("sub", subNBTs);
        }
        CompoundTag localNBT = getUpdateNBT();
        if (localNBT != null) {
            sendPacket = true;
            nbt.put("local", localNBT);
        }
        if (!sendPacket) {
            return null;
        }
        return ClientboundBlockEntityDataPacket.create(this, (e, registries) -> nbt);
    }

    protected void handleUpdateNBT(@SuppressWarnings("unused") CompoundTag nbt) {
    }

    @Nullable
    protected CompoundTag getUpdateNBT() {
        return null;
    }

    @Nonnull
    @Override
    public DebugInfo getDebugInfo() {
        final var moduleInfo = new DebugInfo("Module Debug Info");

        for (final var moduleEntry : modules.entrySet()) {
            final var moduleDebugInfo = moduleEntry.getValue().getDebugInfo();
            if (moduleDebugInfo == null) {
                final var interfaceClass = moduleEntry.getKey();
                moduleInfo.add(new DebugInfo(interfaceClass.getCanonicalName().substring(interfaceClass.getPackageName().length() + 1)));
                continue;
            }
            moduleInfo.add(moduleDebugInfo);
        }

        final var debugInfo = new DebugInfo(this.getClass().getSimpleName());
        if (!modules.isEmpty()) {
            debugInfo.add(moduleInfo);
        }
        return debugInfo;
    }
}
