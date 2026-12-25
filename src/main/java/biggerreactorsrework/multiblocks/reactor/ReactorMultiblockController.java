// Modified 2026-11-02: fuel-paid thermal model, persistent output balancing and preserved overfill.
package biggerreactorsrework.multiblocks.reactor;

// Modified 2026-10-26: protect independently stored inventories when joining controllers.

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import biggerreactorsrework.Config;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorBaseBlock;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorManifold;
import biggerreactorsrework.multiblocks.reactor.simulation.IReactorSimulation;
import biggerreactorsrework.multiblocks.reactor.simulation.SimulationConfiguration;
import biggerreactorsrework.multiblocks.reactor.simulation.SimulationDescription;
import biggerreactorsrework.multiblocks.reactor.state.ReactorActivity;
import biggerreactorsrework.multiblocks.reactor.state.ReactorState;
import biggerreactorsrework.multiblocks.reactor.state.ReactorType;
import biggerreactorsrework.multiblocks.reactor.tiles.*;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalRules;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.reactor.util.ReactorTransitionTank;
import biggerreactorsrework.registries.ReactorModeratorRegistry;
import biggerreactorsrework.core.CoreEvents;
import biggerreactorsrework.core.debug.DebugInfo;
import biggerreactorsrework.core.multiblock.MultiblockController;
import biggerreactorsrework.core.multiblock.ValidationException;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.common.IPersistentMultiblock;
import biggerreactorsrework.core.multiblock.common.ITickablePartsMultiblock;
import biggerreactorsrework.core.multiblock.rectangular.IRectangularMultiblock;
import biggerreactorsrework.core.multiblock.touching.ITouchingMultiblock;
import biggerreactorsrework.core.serialization.DataCompound;
import biggerreactorsrework.core.util.NonnullDefault;
import biggerreactorsrework.core.util.Util;
import org.joml.Vector3i;
import org.joml.Vector3ic;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.*;

@NonnullDefault
@ParametersAreNonnullByDefault
public class ReactorMultiblockController extends MultiblockController<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController> implements
        IRectangularMultiblock<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController>,
        IPersistentMultiblock<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController>,
        ITouchingMultiblock<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController>,
        IEventMultiblock<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController>,
        ITickablePartsMultiblock<ReactorBaseTile, ReactorBaseBlock, ReactorMultiblockController> {

    public ReactorMultiblockController(Level level) {
        super(level, ReactorBaseTile.class, ReactorBaseBlock.class);
    }

    @Nullable
    @Override
    public Vector3ic minSize() {
        return new Vector3i(3);
    }

    @Nullable
    @Override
    public Vector3ic maxSize() {
        return new Vector3i(Config.CONFIG.Reactor.MaxLength, Config.CONFIG.Reactor.MaxHeight, Config.CONFIG.Reactor.MaxWidth);
    }

    @Override
    public void rectangularValidationStarted() {
        foundRods = 0;
        foundManifolds = 0;
    }

    @Override
    public void rectangularBlockValidated(Block block) {
        if (block == ReactorFuelRod.INSTANCE) {
            foundRods++;
        }
        if (block == ReactorManifold.INSTANCE) {
            foundManifolds++;
        }
    }

    @Override
    public boolean allowedInteriorBlock(Block block) {
        return block instanceof net.minecraft.world.level.block.AirBlock ||
                (!(block instanceof net.minecraft.world.level.block.LiquidBlock) && block.defaultBlockState().getFluidState().isEmpty() && ReactorModeratorRegistry.isBlockAllowed(block));
    }

    @Override
    public void validateStage1() throws ValidationException {
        if (terminals.isEmpty()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.no_terminal");
        }
        if (controlRods.isEmpty()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.no_rods");
        }
        if (!powerPorts.isEmpty() && !coolantPorts.isEmpty()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.coolant_and_power_ports");
        }
    }

    @Override
    public void validateStage2() throws ValidationException {
        final int[] contacts={0};
        Util.chunkCachedBlockStateIteration(min().add(1,1,1,new Vector3i()),max().sub(1,1,1,new Vector3i()),level,(state,position)->{
            if(!state.getFluidState().isEmpty()) throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.reactor.free_fluid",position.toString()));
            if(state.getBlock()==ReactorFuelRod.INSTANCE) for(Direction direction: new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST})
                if(level.getBlockState(new BlockPos(position.x,position.y,position.z).relative(direction)).getBlock()==ReactorManifold.INSTANCE) contacts[0]++;
        });
        // Modified 2026-11-02: isolated rods burn and lose heat instead of invalidating assembly.
        if (foundRods > fuelRods.size()) {
            Util.chunkCachedBlockStateIteration(min().add(1, 1, 1, new Vector3i()), max().sub(1, 1, 1, new Vector3i()), level, (state, position) -> {
                if (!(state.getBlock() instanceof ReactorFuelRod)) {
                    return;
                }
                final var tile = blocks.getTile(position);
                if (tile == null || (tile instanceof ReactorFuelRodTile fuelRodTile &&fuelRodTile.controller() != this)){
                    throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.reactor.dangling_rod", position.toString()));
                }
            });
            throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.reactor.dangling_rod_unknown_position"));
        }
        if (foundManifolds > manifolds.size()) {
            Util.chunkCachedBlockStateIteration(min().add(1, 1, 1, new Vector3i()), max().sub(1, 1, 1, new Vector3i()), level, (state, position) -> {
                if (!(state.getBlock() instanceof ReactorManifold)) {
                    return;
                }
                final var tile = blocks.getTile(position);
                if (tile == null || (tile instanceof ReactorManifoldTile manifoldTile && manifoldTile.controller() != this)) {
                    throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.reactor.dangling_manifold", position.toString()));
                }
            });
            throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.reactor.dangling_manifold_unknown_position"));
        }

        final long tick = CoreEvents.tickNumber();

        final int maxY = max().y();
        final int internalMinY = min().y() + 1;

        int rodCount = 0;

        //noinspection ForLoopReplaceableByForEach
        for (int j = 0; j < controlRods.size(); j++) {
            var controlRodPos = controlRods.get(j).getBlockPos();
            if (controlRodPos.getY() != max().y()) {
                throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.control_rod_not_on_top", controlRodPos.getX(), controlRodPos.getY(), controlRodPos.getZ()));
            }
            final int x = controlRodPos.getX(), z = controlRodPos.getZ();
            for (int i = internalMinY; i < maxY; i++) {
                final var tile = blocks.getTile(x, i, z);

                if (!(tile instanceof ReactorFuelRodTile)) {
                    throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.fuel_rod_gap", controlRodPos.getX(), i, controlRodPos.getZ()));
                }

                ((ReactorFuelRodTile) tile).lastCheckedTick = tick;
                rodCount++;
            }
        }

        if (rodCount != fuelRods.size()) {
            //noinspection ForLoopReplaceableByForEach
            for (int i = 0; i < fuelRods.size(); i++) {
                final var fuelRod = fuelRods.get(i);
                if (fuelRod.lastCheckedTick != tick) {
                    throw new ValidationException(Component.translatable("multiblock.error.biggerreactorsrework.no_control_rod_for_fuel_rod", fuelRod.getBlockPos().getX(), fuelRod.getBlockPos().getZ()));
                }
            }
        }

        // Modified 2026-11-02: manifolds share logical buffers; no casing connection or circulation is required.

    }

    private int foundRods = 0;
    private int foundManifolds = 0;

    private boolean updateBlockStates = false;

    private ReactorActivity reactorActivity = ReactorActivity.INACTIVE;

    private final Set<ReactorTerminalTile> terminals = new HashSet<>();
    private final biggerreactorsrework.multiblocks.terminal.TerminalMonitor terminalMonitor = new biggerreactorsrework.multiblocks.terminal.TerminalMonitor();

    public net.minecraft.core.BlockPos appearancePos(net.minecraft.core.BlockPos fallback) {
        net.minecraft.core.BlockPos anchor = null;
        for (var terminal : terminals) {
            var pos = terminal.getBlockPos();
            if (anchor == null || pos.compareTo(anchor) < 0) anchor = pos;
        }
        return anchor == null ? fallback : anchor.immutable();
    }
    private long soundActiveUntil;
    private final ObjectArrayList<ReactorControlRodTile> controlRods = new ObjectArrayList<>();
    private final ObjectArrayList<ReactorFuelRodTile> fuelRods = new ObjectArrayList<>();
    // because class cast exception when getting elements, wrapping is required
    @SuppressWarnings("unchecked")
    private final ObjectArrayList<ObjectArrayList<ReactorFuelRodTile>> fuelRodsByLevel = ObjectArrayList.wrap(new ObjectArrayList[0]);
    ;
    private final Set<ReactorPowerTapTile> powerPorts = new HashSet<>();
    private final Set<ReactorAccessPortTile> accessPorts = new HashSet<>();
    private final Set<ReactorCoolantPortTile> coolantPorts = new HashSet<>();
    private final ObjectArrayList<ReactorManifoldTile> manifolds = new ObjectArrayList<>();

    @Override
    protected synchronized void onPartAdded(ReactorBaseTile tile) {
        if (tile instanceof ReactorTerminalTile) {
            tile.index = terminals.size();
            terminals.add((ReactorTerminalTile) tile);
        }
        if (tile instanceof ReactorControlRodTile) {
            tile.index = controlRods.size();
            controlRods.add((ReactorControlRodTile) tile);
        }
        if (tile instanceof ReactorFuelRodTile) {
            tile.index = fuelRods.size();
            fuelRods.add((ReactorFuelRodTile) tile);
        }
        if (tile instanceof ReactorPowerTapTile) {
            tile.index = powerPorts.size();
            powerPorts.add((ReactorPowerTapTile) tile);
        }
        if (tile instanceof ReactorAccessPortTile) {
            tile.index = accessPorts.size();
            accessPorts.add((ReactorAccessPortTile) tile);
        }
        if (tile instanceof ReactorCoolantPortTile) {
            tile.index = coolantPorts.size();
            coolantPorts.add((ReactorCoolantPortTile) tile);
        }
        if (tile instanceof ReactorManifoldTile) {
            tile.index = manifolds.size();
            manifolds.add((ReactorManifoldTile) tile);
        }
    }

    @Override
    protected synchronized void onPartRemoved(ReactorBaseTile tile) {
        if (tile instanceof ReactorTerminalTile) {
            terminals.remove(tile);
        }
        if (tile instanceof ReactorControlRodTile) {
            // because order doesnt matter after a reactor is disassembled
            // should help with chunk unload times
            // yes this is specific to the arraylist
            int index = tile.index;
            var endControlRod = controlRods.pop();
            if (index != controlRods.size()) {
                endControlRod.index = index;
                controlRods.set(index, endControlRod);
            }
        }
        if (tile instanceof ReactorFuelRodTile) {
            int index = tile.index;
            final var endFuelRod = fuelRods.pop();
            if (index != fuelRods.size()) {
                endFuelRod.index = index;
                fuelRods.set(index, endFuelRod);
            }
        }
        if (tile instanceof ReactorPowerTapTile) {
            powerPorts.remove(tile);
        }
        if (tile instanceof ReactorAccessPortTile) {
            accessPorts.remove(tile);
        }
        if (tile instanceof ReactorCoolantPortTile) {
            coolantPorts.remove(tile);
        }
        if (tile instanceof ReactorManifoldTile) {
            int index = tile.index;
            final var endManifold = manifolds.pop();
            if (index != manifolds.size()) {
                endManifold.index = index;
                manifolds.set(index, endManifold);
            }
        }
    }

    public void updateBlockStates() {
        terminals.forEach(terminal -> {
            level.setBlock(terminal.getBlockPos(), terminal.getBlockState().setValue(ReactorActivity.REACTOR_ACTIVITY_ENUM_PROPERTY, reactorActivity), 3);
            terminal.setChanged();
        });
    }

    public synchronized void setActive(ReactorActivity newState) {
        if (reactorActivity != newState) {
            reactorActivity = newState;
            updateBlockStates = true;
        }
    }

    public void toggleActive() {
        setActive(reactorActivity == ReactorActivity.ACTIVE ? ReactorActivity.INACTIVE : ReactorActivity.ACTIVE);
    }

    public boolean isActive() {
        return reactorActivity == ReactorActivity.ACTIVE;
    }

    @Override
    protected boolean hasStoredContents() { return simulation!=null && (simulation.fuelTank().totalStored()>0 || simulation.battery()!=null && simulation.battery().stored()>0)
                || coolantTank!=null && coolantTank.hasStoredContents()
                || fuelRods.stream().anyMatch(rod->rod.fuel>0 || rod.waste>0); }

    @Override
    public CompoundTag mergeNBTs(CompoundTag nbtA, CompoundTag nbtB) {
        return nbtA;
    }

    @Override
//? if =26.1.2 || =26.3 {
    public void read(CompoundTag compound) {
        balancedOutputs=compound.getBooleanOr("balancedOutputs", false);outputCursor=compound.getIntOr("outputCursor", 0);maintenanceCursor=compound.getIntOr("maintenanceCursor", 0);
        if (compound.contains("reactorState")) {
            // Modified 2026-10-30: tolerate invalid saved activity and reject invalid command values.
            reactorActivity = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorActivity.class, compound.getStringOr("reactorState", "").toUpperCase(Locale.US), ReactorActivity.INACTIVE);
        }
//?} else if =1.21.1 {
/*    public void read(CompoundTag compound) {
        balancedOutputs=compound.getBoolean("balancedOutputs");outputCursor=compound.getInt("outputCursor");maintenanceCursor=compound.getInt("maintenanceCursor");
        if (compound.contains("reactorState")) {
            // Modified 2026-10-30: tolerate invalid saved activity and reject invalid command values.
            reactorActivity = biggerreactorsrework.core.util.SavedValues.enumValue(ReactorActivity.class, compound.getString("reactorState").toUpperCase(Locale.US), ReactorActivity.INACTIVE);
        }
*/
//?}

        if (compound.contains("simulationData")) {
//? if =26.1.2 || =26.3 {
            simulation = null;
            simulationData = new DataCompound(compound.getByteArray("simulationData").orElseGet(() -> new byte[0]));
        }
        if (compound.contains("coolantTankWrapper")) {
            coolantTankNBT = compound.getCompoundOrEmpty("coolantTankWrapper");
        }
//?} else if =1.21.1 {
/*            simulation = null;
            simulationData = new DataCompound(compound.getByteArray("simulationData"));
        }
        if (compound.contains("coolantTankWrapper")) {
            coolantTankNBT = compound.getCompound("coolantTankWrapper");
        }
*/
//?}

        updateBlockStates = true;
    }

    @Nonnull
    public CompoundTag write() {
        CompoundTag compound = new CompoundTag();
        compound.putBoolean("balancedOutputs",balancedOutputs);compound.putInt("outputCursor",outputCursor);compound.putInt("maintenanceCursor",maintenanceCursor);
        {
            compound.putString("reactorState", reactorActivity.toString());
            if (simulation != null) {
                var phosCompound = simulation.save();
//? if =26.1.2 || =26.3 {
                if (phosCompound != null) {
                    compound.putByteArray("simulationData", phosCompound.toROBN().toByteArray());
                }
            } else if (simulationData != null) {
                compound.putByteArray("simulationData", simulationData.toROBN().toByteArray());
            }
//?} else if =1.21.1 {
/*                if (phosCompound != null) {
                    compound.putByteArray("simulationData", phosCompound.toROBN());
                }
            } else if (simulationData != null) {
                compound.putByteArray("simulationData", simulationData.toROBN());
            }
*/
//?}
            if (coolantTank != null) {
                compound.put("coolantTankWrapper", coolantTank.serializeNBT());
            } else if (coolantTankNBT != null) {
                compound.put("coolantTankWrapper", coolantTankNBT.copy());
            }
        }
        return compound;
    }


    @Override
    protected void merge(ReactorMultiblockController other) {
        distributeFuel();
        other.distributeFuel();
    }

    @Override
    public void onStateTransition(AssemblyState oldAssemblyState, AssemblyState newAssemblyState) {
        IRectangularMultiblock.super.onStateTransition(oldAssemblyState, newAssemblyState);
        if(newAssemblyState == AssemblyState.ASSEMBLED){
            onValidationPassed();
            advancements.report(level, min(), max(), "reactor_formed");
        }
        for (ReactorCoolantPortTile coolantPort : coolantPorts) {
            coolantPort.onAssemblyStateTransition(oldAssemblyState, newAssemblyState);
        }
    }

    protected void onValidationPassed() {
        SimulationDescription simulationDescription = new SimulationDescription();
        simulationDescription.setSize(max().x() - min().x() - 1, max().y() - min().y() - 1, max().z() - min().z() - 1);
        Vector3i start = new Vector3i(1).add(min());
        Vector3i end = new Vector3i(-1).add(max());
        Util.chunkCachedBlockStateIteration(start, end, level, (state, pos) -> {
            if (!(state.getBlock() instanceof ReactorBaseBlock)) {
                pos.sub(start);
                simulationDescription.setModeratorProperties(pos.x, pos.y, pos.z, ReactorModeratorRegistry.blockModeratorProperties(state.getBlock()));
            }
        });
        //noinspection ForLoopReplaceableByForEach
        for (int i = 0; i < manifolds.size(); i++) {
            BlockPos manifoldPos = manifolds.get(i).getBlockPos();
            simulationDescription.setManifold(manifoldPos.getX() - start.x, manifoldPos.getY() - start.y, manifoldPos.getZ() - start.z, true);
        }
        //noinspection ForLoopReplaceableByForEach
        for (int i = 0; i < controlRods.size(); i++) {
            BlockPos rodPos = controlRods.get(i).getBlockPos();
            simulationDescription.setControlRod(rodPos.getX() - start.x, rodPos.getZ() - start.z, true);
        }
        var airProperties = ReactorModeratorRegistry.blockModeratorProperties(Blocks.AIR);
        if (airProperties == null) {
            airProperties = ReactorModeratorRegistry.ModeratorProperties.EMPTY_MODERATOR;
        }
        simulationDescription.setDefaultIModeratorProperties(airProperties);
        // Modified 2026-10-27: keep the fluid identity paired with the saved simulation volumes.
        if (simulation != null) simulationData = simulation.save();
        if (coolantTank != null) coolantTankNBT = coolantTank.serializeNBT();
        final var simulationBuilder = new SimulationDescription.Builder(Config.CONFIG.Reactor.useFullPassSimulation, Config.CONFIG.Reactor.allowOffThreadSimulation, Config.CONFIG.Reactor.allowMultiThreadSimulation);
        final var simulationConfiguration = new SimulationConfiguration(Config.CONFIG.Reactor, 293.15, coolantPorts.isEmpty());
        simulation = simulationBuilder.build(simulationDescription, simulationConfiguration);
        statisticsDescription=simulationDescription;
        if(capacityEstimate!=null)capacityEstimate.cancel(true);
        capacityEstimate=null;
        if (simulationData != null) {
            simulation.load(simulationData);
        }
        var simCoolantTank = simulation.coolantTank();
        coolantTank=null;
        if (simCoolantTank != null) {
            coolantTank = new ReactorTransitionTank(simCoolantTank);
            if (coolantTankNBT != null) {
                coolantTank.deserializeNBT(coolantTankNBT);
            }
        }

        updateControlRodLevels();
        collectFuel();

        int levels = this.max().y() - this.min().y() - 1;
        final int rodsPerLevel = fuelRods.size() / levels;
        fuelRodsByLevel.clear();
        fuelRodsByLevel.ensureCapacity(levels);
        for (int i = 0; i < levels; i++) {
            var newList = new ObjectArrayList<ReactorFuelRodTile>(rodsPerLevel);
            fuelRodsByLevel.add(newList);
        }
        final var levelArrays = fuelRodsByLevel.elements();
        final int minY = this.min().y() + 1;
        //noinspection ForLoopReplaceableByForEach
        for (int i = 0; i < fuelRods.size(); i++) {
            final var rod = fuelRods.get(i);
            int rodLevel = rod.getBlockPos().getY();
            rodLevel -= minY;
            levelArrays[rodLevel].add(rod);
        }

        updateFuelRenderingLevel(true);
        if(!terminals.isEmpty()) {
            var anchor=terminals.iterator().next().getBlockPos();
            var columns=new java.util.HashMap<BlockPos,ReactorManifoldTile>();
            for(var manifold:manifolds)columns.put(manifold.getBlockPos(),manifold);
            for(var base:manifolds){
                var p=base.getBlockPos();if(columns.containsKey(p.below()))continue;
                int height=1;while(columns.containsKey(p.above(height)))height++;
                for(int i=0;i<height;i++){
                    var manifold=columns.get(p.above(i));manifold.coolantAnchor=anchor;
                    manifold.coolantColumnBottom=p.getY();manifold.coolantColumnHeight=height;
                    manifold.setChanged();level.sendBlockUpdated(manifold.getBlockPos(),manifold.getBlockState(),manifold.getBlockState(),2);
                }
            }
        }
    }

    @Override
    protected void onPartBroken(@Nonnull ReactorBaseTile tile) {
        setActive(ReactorActivity.INACTIVE);
    }

    @Override
    public void onDisassembled() {
        biggerreactorsrework.audio.MachineAudio.publish(0, min(), max(), terminals, false, 0);
        terminalMonitor.reset();
        manifolds.forEach(manifold->setManifoldLight(manifold,false));
        if(capacityEstimate!=null)capacityEstimate.cancel(true);
        capacityEstimate=null;statisticsProfile="";
        distributeFuel();
        if (simulation != null) {
            simulationData = simulation.save();
            if (coolantTank != null) coolantTankNBT = coolantTank.serializeNBT();
            simulation = null;
        }
    }

    @Nullable
    private IReactorSimulation simulation;
    @Nullable
    DataCompound simulationData;
    @Nullable
    ReactorTransitionTank coolantTank;
    private biggerreactorsrework.multiblocks.reactor.simulation.SimulationDescription statisticsDescription;
    private String statisticsProfile="";
    private java.util.concurrent.CompletableFuture<biggerreactorsrework.core.util.Statistics.Potential> capacityEstimate;

    public java.util.List<java.util.Map<String,Object>> statistics() {
        var rows=new java.util.ArrayList<java.util.Map<String,Object>>();
        if(simulation==null || statisticsDescription==null) return rows;
        var s=simulation;
        rows.add(biggerreactorsrework.core.util.Statistics.row("dimensions",(statisticsDescription.x()+2)+" \u00D7 "+(statisticsDescription.y()+2)+" \u00D7 "+(statisticsDescription.z()+2)));
        rows.add(biggerreactorsrework.core.util.Statistics.quantity("fuel_capacity",s.fuelTank().capacity()));
        rows.add(biggerreactorsrework.core.util.Statistics.quantity("fuel_stored",s.fuelTank().fuel()));
        rows.add(biggerreactorsrework.core.util.Statistics.quantity("waste",s.fuelTank().waste()));
        rows.add(biggerreactorsrework.core.util.Statistics.row("fuel_rods",fuelRods.size()));
        rows.add(biggerreactorsrework.core.util.Statistics.row("contacts",s.manifoldContacts()));
        var profile=coolantTank==null?null:coolantTank.activeTransition();
        String key=profile==null?(coolantTank==null?"solid":"empty"):biggerreactorsrework.registries.CoolantComponents.fingerprint(profile);
        if(!key.equals(statisticsProfile)) {if(capacityEstimate!=null)capacityEstimate.cancel(true);capacityEstimate=null;statisticsProfile=key;}
        if(capacityEstimate==null && (coolantTank==null || profile!=null)) {
            var snapshot=statisticsDescription;
            var config=new SimulationConfiguration(Config.CONFIG.Reactor,simulation.ambientTemperature(),coolantTank==null);
            capacityEstimate=biggerreactorsrework.core.util.Statistics.estimate(()->biggerreactorsrework.multiblocks.reactor.simulation.ReactorCapacity.measure(snapshot,config,profile));
        }
        var potential=capacityEstimate!=null && capacityEstimate.isDone() && !capacityEstimate.isCompletedExceptionally()?capacityEstimate.getNow(null):null;
        rows.add(potential==null ? biggerreactorsrework.core.util.Statistics.row("burn_potential",profile==null && coolantTank!=null?"@status:awaiting_fluid":"@status:calculating") : biggerreactorsrework.core.util.Statistics.rate("burn_potential",potential.burn()));
        double manual=controlRods.stream().mapToDouble(r->1-r.getInsertion()/100).average().orElse(0);
        if(potential!=null) rows.add(biggerreactorsrework.core.util.Statistics.rate("manual_limit",potential.burn()*manual));
        rows.add(biggerreactorsrework.core.util.Statistics.rate("burn_current",s.fuelTank().burnedLastTick()));
        var thermal=s.thermal();
        for(var entry:thermal.values().entrySet()) {
            String keyName=entry.getKey();Object value=entry.getValue();
            String unit=keyName.endsWith("RF")?" RF/t":java.util.Set.of("generated","capturable","isolated","structural","processed","useful","processLoss","missingCoolant","blockedOutput","rounding").contains(keyName)?" kJ/t":
                    keyName.equals("usableFuel")?" mB":java.util.Set.of("burnPerRod","requestedBurn").contains(keyName)?" mB/t":"";
            if(keyName.endsWith("Efficiency") || keyName.equals("occupancy"))value=String.format(java.util.Locale.ROOT,"%.2f%%",((Number)value).doubleValue()*100);
            else if(value instanceof Double number)value=String.format(java.util.Locale.ROOT,"%.4f%s",number,unit);
            else if(!unit.isEmpty())value=value+unit;
            rows.add(biggerreactorsrework.core.util.Statistics.row("thermal_"+keyName,value));
        }
        rows.add(biggerreactorsrework.core.util.Statistics.row("thermal_conversion",String.format(java.util.Locale.ROOT,"%.2f%%",thermal.generated()>0?100*thermal.processed()/thermal.generated():0)));
        String reason=reactorActivity!=ReactorActivity.ACTIVE?"inactive":s.fuelTank().fuel()==0?"no_fuel":manual<=0?"manual":"normal";
        if(coolantTank!=null) {
            rows.add(biggerreactorsrework.core.util.Statistics.pair(coolantTank));
            rows.add(biggerreactorsrework.core.util.Statistics.quantity("cold_capacity",coolantTank.perSideCapacity()));
            rows.add(biggerreactorsrework.core.util.Statistics.quantity("cold_stored",coolantTank.liquidAmount()));
            rows.add(biggerreactorsrework.core.util.Statistics.quantity("hot_stored",coolantTank.vaporAmount()));
            rows.add(biggerreactorsrework.core.util.Statistics.row("output_occupancy",String.format(java.util.Locale.ROOT,"%.1f%%",coolantTank.perSideCapacity()<=0?0:100d*coolantTank.vaporAmount()/coolantTank.perSideCapacity())));
            if(potential!=null) rows.add(biggerreactorsrework.core.util.Statistics.rate("conversion_potential",potential.converted()));
            rows.add(biggerreactorsrework.core.util.Statistics.rate("conversion_current",s.coolantTank().transitionedLastTick()));
            rows.add(biggerreactorsrework.core.util.Statistics.rate("input_current",coolantTank.inputRate));
            rows.add(biggerreactorsrework.core.util.Statistics.rate("output_current",coolantTank.outputRate));
            if(reactorActivity==ReactorActivity.ACTIVE && manual>0 && s.fuelTank().fuel()>0) {
                if(profile==null || coolantTank.liquidAmount()==0)reason="cold_shortage";
                else if(coolantTank.vaporAmount()>=coolantTank.perSideCapacity())reason="hot_blocked";
                else if(s.outputLimit()<.999)reason=s.retainedOutputFraction()>0?"hot_accumulation":"output_recovering";
                else if(s.burnFraction()<.999)reason="partial_supply";
                else if(s.thermal().structuralEfficiency()<.999)reason="structural_loss";
                else if(manual<.999)reason="manual";
            }
            if(profile==null && (coolantTank.liquidAmount()>0 || coolantTank.vaporAmount()>0))reason=coolantTank.hasUnresolvedProfile()?"invalid_coolant":"unidentified_coolant";
        } else {
            if(potential!=null)rows.add(biggerreactorsrework.core.util.Statistics.power("power_potential",potential.power()));
            rows.add(biggerreactorsrework.core.util.Statistics.power("power_current",s.battery().generatedLastTick()));
        }
        rows.add(biggerreactorsrework.core.util.Statistics.row("status","@status:"+reason));
        rows.add(biggerreactorsrework.core.util.Statistics.row("reference","@status:ideal_supply"));
        return rows;
    }
    @Nullable
    CompoundTag coolantTankNBT;

    @Nullable
    public IReactorSimulation simulation() {
        return simulation;
    }

    @Nullable
    public ReactorTransitionTank coolantTank() {
        return coolantTank;
    }

    public boolean balancedOutputs;
    private int outputCursor,maintenanceCursor;
    private boolean forceDirty = false;
    // Added 2026-11-01: native milestones observe actual assembly and simulation output.
    private final biggerreactorsrework.advancement.ReworkAdvancements.Reporter advancements = new biggerreactorsrework.advancement.ReworkAdvancements.Reporter();

    @Override
    public synchronized void tick() {

        if (updateBlockStates) {
            updateBlockStates = false;
            updateBlockStates();
        }

        if (simulation == null) {
            return;
        }

        accessPorts.forEach(ReactorAccessPortTile::pullAutomaticFuel);
        simulation.tick(reactorActivity == ReactorActivity.ACTIVE);
        if (simulation.battery() != null && simulation.battery().generatedLastTick() > 0) advancements.report(level, min(), max(), "reactor_power");
        if (simulation.coolantTank() != null && simulation.coolantTank().transitionedLastTick() > 0) advancements.report(level, min(), max(), "liquid_cooling");
        // Modified 2026-10-28: observe actual burning, allowing short operation gaps.
        if (simulation.fuelTank().burnedLastTick() > 0) soundActiveUntil = CoreEvents.tickNumber() + 10;
        biggerreactorsrework.audio.MachineAudio.publish(0, min(), max(), terminals,
                reactorActivity == ReactorActivity.ACTIVE && CoreEvents.tickNumber() < soundActiveUntil, 0);
        if(coolantTank!=null)coolantTank.sampleFlows();
        if(CoreEvents.tickNumber()%10==0)updateCoolantRendering();
        accessPorts.forEach(ReactorAccessPortTile::pushAutomaticOutput);

        var battery = simulation.battery();
        if (battery != null) {
            biggerreactorsrework.core.energy.PowerDistribution.distribute(battery.stored(), powerPorts,
                    ReactorPowerTapTile::distributePower, battery::extract);

        }

        if (coolantTank != null) {
            if (balancedOutputs) {
                for (boolean maintenance : new boolean[]{false,true}) {
                    int phase=maintenance?0:1;
                    var targets=coolantPorts.stream().filter(p->p.isRecoveringInput()==maintenance)
                            .sorted(java.util.Comparator.comparing(ReactorCoolantPortTile::getBlockPos))
                            .<java.util.function.LongUnaryOperator>map(p->p::offerFluid).toList();
                    var result=biggerreactorsrework.thermal.BalancedOutput.distribute(coolantTank.fluidAmountInTank(phase),targets,maintenance?maintenanceCursor:outputCursor);
                    coolantTank.maintenanceDrain(phase,coolantTank.maintenanceFluid(phase),coolantTank.maintenanceComponents(phase),result.accepted(),false);
                    if(maintenance)maintenanceCursor=result.nextCursor();else outputCursor=result.nextCursor();
                }
            } else coolantPorts.forEach(ReactorCoolantPortTile::pushFluid);
        }

        updateFuelRenderingLevel();
        updateTerminals();

        if (CoreEvents.tickNumber() % 2 == 0 || forceDirty) {
            forceDirty = false;
            dirty();
        }
    }

    private void updateTerminals() {
        var fuel = simulation.fuelTank();
        var thermal = simulation.thermal();
        boolean active = isActive();
        var found = active ? TerminalRules.reactor(fuel.usableFuel(), controlRods.stream().allMatch(rod -> rod.getInsertion() >= 100),
                thermal.missingCoolant(), simulation.battery() != null ? thermal.discardedRF() : thermal.blockedOutput(),
                fuel.waste(), Config.CONFIG.Reactor.FuelMBPerIngot, fuel.capacity()) : null;
        terminalMonitor.tick(level, terminals, active, found, this::terminalDisplay);
    }

    /** Blutonium part of the fuel, in mB; never more than the fuel. */
    public static long blutonium(biggerreactorsrework.multiblocks.reactor.simulation.IReactorSimulation.IFuelTank tank) {
        long fuel = tank.fuel();
        return fuel <= 0 ? 0 : Math.min(fuel, Math.round(fuel * tank.blutoniumShare()));
    }

    /** Gauges: fuel with waste, waste, reaction, output, coolant, waste with blutonium (index 4 is 0 on a solid reactor). */
    private TerminalDisplay terminalDisplay(TerminalStatus status) {
        var fuel = simulation.fuelTank();
        var thermal = simulation.thermal();
        var battery = simulation.battery();
        var coolant = simulation.coolantTank();
        var config = Config.CONFIG.Reactor;
        double fullHeat = thermal.rods() * thermal.burnPerRod() * config.Thermal.snapshot(config.PerFuelRodCapacity, config.CoolantTankAmountPerFuelRod).heatPerFuel();
        int waste = TerminalDisplay.pixels(fuel.waste(), fuel.capacity(), 7);
        int stored = TerminalDisplay.pixels(fuel.totalStored(), fuel.capacity(), 7);
        if (fuel.usableFuel() > 0 && stored == waste) {
            if (stored < 7) stored++;
            else waste--;
        }
        long blutonium = blutonium(fuel);
        int blutoniumRows = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.terminalRows(waste, stored, fuel.waste(), blutonium, fuel.fuel() - blutonium, fuel.capacity(), 7);
        int reaction = TerminalDisplay.pixels(thermal.generated(), fullHeat, 18);
        if (battery != null || coolant == null)
            return TerminalDisplay.of(status, false, stored, waste, reaction, battery == null ? 0 : TerminalDisplay.pixels(battery.stored(), battery.capacity(), 9), 0, blutoniumRows);
        return TerminalDisplay.of(status, true, stored, waste, reaction, TerminalDisplay.pixels(coolant.vaporAmount(), coolant.perSideCapacity(), 9),
                TerminalDisplay.pixels(coolant.liquidAmount(), coolant.perSideCapacity(), 9), blutoniumRows);
    }

    long currentFuelRenderLevel = 0;
    private void updateCoolantRendering(){
        if(terminals.isEmpty())return;
        var terminal=terminals.iterator().next();
        String cold=coolantTank==null?"minecraft:empty":BuiltInRegistries.FLUID.getKey(coolantTank.liquidType()).toString();
        String hot=coolantTank==null?"minecraft:empty":BuiltInRegistries.FLUID.getKey(coolantTank.vaporType()).toString();
        String origin=coolantTank==null?"":biggerreactorsrework.registries.CoolantComponents.origin(coolantTank.fluidComponentsInTank(1));
        var view=coolantTank==null?biggerreactorsrework.core.fluids.FluidRenderSnapshot.EMPTY:
            biggerreactorsrework.core.fluids.FluidRenderSnapshot.capture(coolantTank);
        double coldFill=view.inputFill(),hotFill=view.outputFill();
        boolean glow=coolantTank!=null && (coldFill>0 && coolantTank.getFluidInTank(0).getFluidType().getLightLevel(coolantTank.getFluidInTank(0))>0
                || hotFill>0 && coolantTank.getFluidInTank(1).getFluidType().getLightLevel(coolantTank.getFluidInTank(1))>0);
        manifolds.forEach(manifold->setManifoldLight(manifold,glow));
        if(cold.equals(terminal.renderCold) && hot.equals(terminal.renderHot) && origin.equals(terminal.renderOrigin) && coldFill==terminal.renderColdFill && hotFill==terminal.renderHotFill)return;
        terminal.renderCold=cold;terminal.renderHot=hot;terminal.renderOrigin=origin;terminal.renderColdFill=coldFill;terminal.renderHotFill=hotFill;
        level.sendBlockUpdated(terminal.getBlockPos(),terminal.getBlockState(),terminal.getBlockState(),2);
    }
    private void setManifoldLight(ReactorManifoldTile manifold,boolean lit){
        var state=manifold.getBlockState();var property=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        if(state.hasProperty(property) && state.getValue(property)!=lit)level.setBlock(manifold.getBlockPos(),state.setValue(property,lit),3);
    }
    long currentWasteRenderLevel = 0;

    private void updateFuelRenderingLevel() {
        updateFuelRenderingLevel(false);
    }

    private void updateFuelRenderingLevel(boolean forceFullUpdate) {

        if (simulation == null || simulation.fuelTank().capacity() == 0) {
            return;
        }
        updateBlutoniumStep(forceFullUpdate);

        long capacity = simulation.fuelTank().capacity();
        long rodPixels = fuelRodsByLevel.size() * 16L;
        // Modified 2026-11-15: an overfilled tank renders as full instead of indexing levels above the reactor.
        long fuelPixels = Math.min(simulation.fuelTank().totalStored(), capacity) * rodPixels / capacity;
        long wastePixels = Math.min(simulation.fuelTank().waste(), capacity) * rodPixels / capacity;

        if (!forceFullUpdate && fuelPixels == currentFuelRenderLevel && wastePixels == currentWasteRenderLevel) {
            return;
        }

        long lowerFuelPixel = Math.min(currentFuelRenderLevel, fuelPixels);
        long upperFuelPixel = Math.max(currentFuelRenderLevel, fuelPixels);

        long lowerWastePixel = Math.min(currentWasteRenderLevel, wastePixels);
        long upperWastePixel = Math.max(currentWasteRenderLevel, wastePixels);

        if (forceFullUpdate) {
            lowerFuelPixel = lowerWastePixel = 0;
            upperFuelPixel = upperWastePixel = rodPixels;
        }

        long lowerFuelUpdateLevel = lowerFuelPixel / 16;
        long upperFuelUpdateLevel = upperFuelPixel / 16 + (((upperFuelPixel % 16) > 0) ? 1 : 0);

        long lowerWasteUpdateLevel = lowerWastePixel / 16;
        long upperWasteUpdateLevel = upperWastePixel / 16 + (((upperWastePixel % 16) > 0) ? 1 : 0);

        Long2ObjectLinkedOpenHashMap<BlockState> newStates = new Long2ObjectLinkedOpenHashMap<>();

        if (lowerFuelPixel != upperFuelPixel) {
            for (long i = lowerFuelUpdateLevel; i < upperFuelUpdateLevel; i++) {
                long levelBasePixel = i * 16;
                int levelFuelPixel = (int) Math.max(Math.min(fuelPixels - levelBasePixel, 16), 0);

                final var rodLevel = fuelRodsByLevel.get((int) i);
                BlockState state = rodLevel.get(0).getBlockState();
                BlockState newState = state.setValue(ReactorFuelRod.FUEL_HEIGHT_PROPERTY, levelFuelPixel);

                final var levelRodCount = rodLevel.size();
                //noinspection ForLoopReplaceableByForEach
                for (int j = 0; j < levelRodCount; j++) {
                    final var currentFuelRod = rodLevel.get(j);
                    if (currentFuelRod.getBlockState() != newState) {
                        newStates.put(currentFuelRod.getBlockPos().asLong(), newState);
                        //noinspection deprecation
                        currentFuelRod.setBlockState(newState);
                    }
                }
            }
        }

        if (lowerWastePixel != upperWastePixel) {
            for (long i = lowerWasteUpdateLevel; i < upperWasteUpdateLevel; i++) {
                long levelBasePixel = i * 16;
                int levelWastePixel = (int) Math.max(Math.min(wastePixels - levelBasePixel, 16), 0);
                final var rodLevel = fuelRodsByLevel.get((int) i);
                final var baseFuelRod = fuelRodsByLevel.get((int) i).get(0);
                BlockState state = baseFuelRod.getBlockState();
                state = newStates.getOrDefault(baseFuelRod.getBlockPos().asLong(), state);
                BlockState newState = state.setValue(ReactorFuelRod.WASTE_HEIGHT_PROPERTY, levelWastePixel);

                final var levelRodCount = rodLevel.size();
                //noinspection ForLoopReplaceableByForEach
                for (int j = 0; j < levelRodCount; j++) {
                    final var currentFuelRod = rodLevel.get(j);
                    if (currentFuelRod.getBlockState() != newState) {
                        newStates.put(currentFuelRod.getBlockPos().asLong(), newState);
                        //noinspection deprecation
                        currentFuelRod.setBlockState(newState);
                    }
                }

            }
        }

        Util.setBlockStates(newStates, level);

        currentFuelRenderLevel = fuelPixels;
        currentWasteRenderLevel = wastePixels;
    }

    int currentBlutoniumStep = 0;

    /** Added 2026-12-24: tells the rods how blue to draw the fuel, only when the visible step changes. */
    private void updateBlutoniumStep(boolean force) {
        var tank = simulation.fuelTank();
        int step = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.rodStep(tank.fuel(), tank.blutoniumShare());
        if (!force && step == currentBlutoniumStep) return;
        currentBlutoniumStep = step;
        for (var rod : fuelRods) {
            if (rod.blutoniumStep == step) continue;
            rod.blutoniumStep = step;
            level.sendBlockUpdated(rod.getBlockPos(), rod.getBlockState(), rod.getBlockState(), 2);
        }
    }

    private void distributeFuel() {
        if (simulation == null) {
            return;
        }
        simulation.settle();
        if (simulation.fuelTank().totalStored() > 0 && !fuelRods.isEmpty()) {
            double share = simulation.fuelTank().blutoniumShare();
            for (var rod : fuelRods) rod.blutoniumShare = share;
            // Transfer only whole, unconsumed units; the fractional unit stays with persistent simulationData.
            long fuelToDistribute = simulation.fuelTank().extractFuel(Long.MAX_VALUE, false);
            long fuelLeft = fuelToDistribute;
            long wasteToDistribute = simulation.fuelTank().extractWaste(Long.MAX_VALUE, false);
            long wasteLeft = wasteToDistribute;
            fuelToDistribute /= fuelRods.size();
            wasteToDistribute /= fuelRods.size();
            //noinspection ForLoopReplaceableByForEach
            for (int i = 0; i < fuelRods.size(); i++) {
                final var fuelRod = fuelRods.get(i);
                fuelRod.fuel = fuelToDistribute;
                fuelLeft -= fuelToDistribute;
                fuelRod.waste = wasteToDistribute;
                wasteLeft -= wasteToDistribute;
            }
            if (fuelLeft > 0 || wasteLeft > 0) {
                // got some residual, hose it out to whatever rod still has room
                final var fuelRodCapacity = Config.CONFIG.Reactor.PerFuelRodCapacity;
                for (int i = 0; i < fuelRods.size(); i++) {
                    final var fuelRod = fuelRods.get(i);
                    long spaceLeft = fuelRodCapacity - fuelRod.waste - fuelRod.fuel;
                    if (spaceLeft <= 0) {
                        continue;
                    }
                    long fuelToAdd = Math.min(spaceLeft, fuelLeft);
                    fuelLeft -= fuelToAdd;
                    spaceLeft -= fuelToAdd;
                    fuelRod.fuel += fuelToAdd;
                    long wasteToAdd = Math.min(spaceLeft, wasteLeft);
                    wasteLeft -= wasteToAdd;
                    fuelRod.waste += wasteToAdd;
                    if (fuelLeft <= 0 && wasteLeft <= 0) {
                        break;
                    }
                }
            }
            // A reduced capacity never deletes legacy overfill.
            fuelRods.getFirst().fuel+=fuelLeft;fuelRods.getFirst().waste+=wasteLeft;
            dirty();
        }
    }

    private void collectFuel() {
        if (simulation == null) {
            return;
        }
        long totalFuel = 0;
        long totalWaste = 0;
        double share = 0;
        //noinspection ForLoopReplaceableByForEach
        for (int i = 0; i < fuelRods.size(); i++) {
            final var fuelRod = fuelRods.get(i);
            share = biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.mix(totalFuel, share, fuelRod.fuel, fuelRod.blutoniumShare);
            totalFuel += fuelRod.fuel;
            totalWaste += fuelRod.waste;
            fuelRod.fuel = 0;
            fuelRod.waste = 0;
            fuelRod.blutoniumShare = 0;
        }
        var preserved=simulation.save();var savedTank=preserved.getCompound("fuelTank");
        long fuel=simulation.fuelTank().fuel(),waste=simulation.fuelTank().waste();
        savedTank.put("blutoniumShare",biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.mix(fuel,simulation.fuelTank().blutoniumShare(),totalFuel,share));
        savedTank.put("fuel",fuel>Long.MAX_VALUE-totalFuel?Long.MAX_VALUE:fuel+totalFuel);
        savedTank.put("waste",waste>Long.MAX_VALUE-totalWaste?Long.MAX_VALUE:waste+totalWaste);
        preserved.put("fuelTank",savedTank);simulation.load(preserved);
        dirty();
//? if =26.1.2 || =26.3 {
    }


    public synchronized void ejectWaste() {
//?} else if =1.21.1 {
/*    }

    public synchronized void ejectWaste() {
*/
//?}
        if (simulation != null) {
            accessPorts.forEach(ReactorAccessPortTile::ejectWaste);
        }
    }

    public synchronized long extractWaste(long mb, boolean simulated) {
        if (simulation == null || assemblyState() != AssemblyState.ASSEMBLED) {
            return 0;
        }
        long wasteExtracted = simulation.fuelTank().extractWaste(mb, simulated);
        forceDirty |= wasteExtracted > 0 && !simulated;
        return wasteExtracted;
    }

    public synchronized long extractFuel(long mb, boolean simulated) {
        if (simulation == null || assemblyState() != AssemblyState.ASSEMBLED) {
            return 0;
        }
        long fuelExtracted = simulation.fuelTank().extractFuel(mb, simulated);
        forceDirty |= fuelExtracted > 0 && !simulated;
        return fuelExtracted;
    }

    /**
     * Added 2026-12-25: whole uranium or blutonium ingots taken out in the order of the mix; once no whole fuel ingot is
     * left, fuel and waste smaller than an ingot become one cyanite ingot (see FuelTank.nextIngots). force skips both.
     */
    public synchronized biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.IngotRun extractFuelIngots(int max, @Nullable Boolean force, boolean simulated) {
        if (simulation == null || assemblyState() != AssemblyState.ASSEMBLED || !(simulation.fuelTank() instanceof biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank tank)) {
            return biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.IngotRun.NONE;
        }
        long ingot = Config.CONFIG.Reactor.FuelMBPerIngot;
        var run = simulated ? tank.nextIngots(ingot, max, force, true) : tank.takeIngots(ingot, max, force, true);
        forceDirty |= run.count() > 0 && !simulated;
        return run;
    }

    public synchronized long refuel(long mb, boolean simulated) {
        return refuel(mb, 0, simulated);
    }

    /** share: blutonium part of the inserted fuel, 0 to 1; it only changes how the fuel is drawn. */
    public synchronized long refuel(long mb, double share, boolean simulated) {
        if (simulation == null || assemblyState() != AssemblyState.ASSEMBLED) {
            return 0;
        }
        long fuelInserted = simulation.fuelTank().insertFuel(mb, share, simulated);
        forceDirty |= fuelInserted > 0 && !simulated;
        return fuelInserted;
    }

    public void updateReactorState(ReactorState reactorState) {
        if (simulation == null) {
            return;
        }

        final var battery = simulation.battery();
        final var coolantTank = simulation.coolantTank();
        final var coolantTankWrapper = this.coolantTank;
        if (battery == null && (coolantTank == null || coolantTankWrapper == null)) {
            return;
        }

        reactorState.reactorActivity = reactorActivity;
        reactorState.reactorType = simulation.battery() != null ? ReactorType.PASSIVE : ReactorType.ACTIVE;

        reactorState.balancedOutputs=balancedOutputs;
        var thermal=simulation.thermal();
        reactorState.heatGenerated=thermal.generated();reactorState.heatCapturable=thermal.capturable();reactorState.structuralEfficiency=thermal.structuralEfficiency();
        var cfg=Config.CONFIG.Reactor;var preset=cfg.Thermal.snapshot(cfg.PerFuelRodCapacity,cfg.CoolantTankAmountPerFuelRod);
        reactorState.heatScale=thermal.rods()*preset.burnPerRod(thermal.rods())*preset.heatPerFuel();

        if (battery != null) {
            reactorState.energyStored = battery.stored();
            reactorState.energyCapacity = battery.capacity();
        } else {
            reactorState.energyStored = 0;
            reactorState.energyCapacity = 0;
        }

        reactorState.exhaustOrigin=coolantTankWrapper==null?"":biggerreactorsrework.registries.CoolantComponents.origin(coolantTankWrapper.fluidComponentsInTank(1));
        reactorState.wasteStored = simulation.fuelTank().waste();
        reactorState.fuelStored = simulation.fuelTank().fuel();
        reactorState.blutoniumStored = blutonium(simulation.fuelTank());
        reactorState.fuelCapacity = simulation.fuelTank().capacity();

        if (coolantTank != null && coolantTankWrapper != null) {
            reactorState.coolantStored = coolantTank.liquidAmount();
            reactorState.coolantCapacity = coolantTank.perSideCapacity();
            coolantTankWrapper.liquidType();
            reactorState.coolantResourceLocation = Objects.requireNonNull(BuiltInRegistries.FLUID.getKey(coolantTankWrapper.liquidType())).toString();

            reactorState.exhaustStored = coolantTank.vaporAmount();
            reactorState.exhaustCapacity = coolantTank.perSideCapacity();
            coolantTankWrapper.vaporType();
            reactorState.exhaustResourceLocation = Objects.requireNonNull(BuiltInRegistries.FLUID.getKey(coolantTankWrapper.vaporType())).toString();
        } else {
            reactorState.coolantStored = 0;
            reactorState.coolantCapacity = 0;
            reactorState.coolantResourceLocation = Objects.requireNonNull(BuiltInRegistries.FLUID.getKey(Fluids.EMPTY)).toString();

            reactorState.exhaustStored = 0;
            reactorState.exhaustCapacity = 0;
            reactorState.exhaustResourceLocation = Objects.requireNonNull(BuiltInRegistries.FLUID.getKey(Fluids.EMPTY)).toString();
        }
        reactorState.caseHeatStored = simulation.stackHeat();
        reactorState.fuelHeatStored = simulation.fuelHeat();

        reactorState.reactivityRate = simulation.fertility();
        reactorState.fuelUsageRate = simulation.fuelTank().burnedLastTick();
        reactorState.reactorOutputRate = battery != null ? battery.generatedLastTick() : coolantTank.transitionedLastTick();
    }

    public void runRequest(String requestName, @Nullable Object requestData) {
        switch (requestName) {
            case "balancedOutputs" -> { if(requestData instanceof Boolean value) { balancedOutputs=value;dirty(); } }
            // Set the reactor to ACTIVE or INACTIVE.
            case "setActive" -> {
                if (!(requestData instanceof Integer value) || value < 0 || value > 1) {
                    return;
                }
                setActive(ReactorActivity.fromInt((Integer) requestData));
//? if =26.1.2 || =26.3 {
            }

            // Enable or disable waste ejection.

            // Manually eject waste.
            case "ejectWaste" -> ejectWaste();
//?} else if =1.21.1 {
/*            }

            // Enable or disable waste ejection.
            // Manually eject waste.
            case "ejectWaste" -> ejectWaste();
*/
//?}

            // Manually dump tanks.
            case "dumpTanks" -> {
                if (coolantTank != null) {
                    coolantTank.dumpLiquid();
                    coolantTank.dumpVapor();
                }
            }
        }
    }

    @Nullable
    @Override
    public DebugInfo getControllerDebugInfo() {
        final var info = new DebugInfo("Reactor Controller");
        info.add("State: " + reactorActivity);
        if (simulation == null) {
            info.add("Simulation is null");
        } else {
            info.add(simulation.getDebugInfo());
        }
        return info;
    }

    public synchronized void setAllControlRodLevels(double newLevel) {
        controlRods.forEach(rod -> {
            rod.setInsertion(newLevel);
        });
        updateControlRodLevels();
    }

    public synchronized void setControlRodLevel(int index, double newLevel) {
        controlRods.get(index).setInsertion(newLevel);
        updateControlRodLevels();
    }

    public double controlRodLevel(int index) {
        return controlRods.get(index).getInsertion();
    }

    public void updateControlRodLevels() {
        controlRods.forEach(rod -> {
            BlockPos pos = rod.getBlockPos();
            if (simulation != null) {
                var simRod = simulation.controlRodAt(pos.getX() - min().x() - 1, pos.getZ() - min().z() - 1);
                if (simRod != null) {
                    simRod.setInsertion(rod.getInsertion());
                }
            }
        });
    }

    public int controlRodCount() {
        return controlRods.size();
    }

    public String controlRodName(int index) {
        synchronized (controlRods) {
            return controlRods.get(index).getName();
        }
    }

    public void setControlRodName(int index, String newName) {
        synchronized (controlRods) {
            controlRods.get(index).setName(newName);
        }
    }
}
