package biggerreactorsrework.multiblocks.turbine;

// Modified 2026-10-26: protect inventories and identify existing output as gross generation.

//? if =26.1.2 || =26.3 {
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import biggerreactorsrework.Config;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineBaseBlock;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorBlade;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorShaft;
import biggerreactorsrework.multiblocks.turbine.simulation.ITurbineSimulation;
import biggerreactorsrework.multiblocks.turbine.simulation.modern.ModernTurbineSimulation;
import biggerreactorsrework.multiblocks.turbine.state.TurbineActivity;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalRotor;
import biggerreactorsrework.multiblocks.terminal.TerminalRules;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.turbine.state.TurbineState;
import biggerreactorsrework.multiblocks.turbine.state.VentState;
import biggerreactorsrework.multiblocks.turbine.tiles.*;
import biggerreactorsrework.registries.TurbineCoilRegistry;
import biggerreactorsrework.core.CoreEvents;
import biggerreactorsrework.core.debug.DebugInfo;
import biggerreactorsrework.core.multiblock.MultiblockController;
import biggerreactorsrework.core.multiblock.ValidationException;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.common.IPersistentMultiblock;
import biggerreactorsrework.core.multiblock.rectangular.IRectangularMultiblock;
import biggerreactorsrework.core.multiblock.touching.ITouchingMultiblock;
import biggerreactorsrework.core.util.Util;
import org.joml.*;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.lang.Math;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

//? if =26.1.2 || =26.3 {
@ParametersAreNonnullByDefault
public class TurbineMultiblockController extends MultiblockController<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController> implements
//?} else if =1.21.1 {
/*@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TurbineMultiblockController extends MultiblockController<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController> implements
*/
//?}
        IRectangularMultiblock<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController>,
        IPersistentMultiblock<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController>,
        ITouchingMultiblock<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController>,
        IEventMultiblock<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController>,
        biggerreactorsrework.core.multiblock.common.ITickablePartsMultiblock<TurbineBaseTile, TurbineBaseBlock, TurbineMultiblockController> {
    @Override
    protected void onPartBroken(@Nonnull TurbineBaseTile tile) { setActive(false); }

    public TurbineMultiblockController(Level world) {
        super(world, TurbineBaseTile.class, TurbineBaseBlock.class);
    }

    @Nullable
    @Override
    public Vector3ic minSize() {
        return new Vector3i(5, 4, 5);
    }

    @Nullable
    @Override
    public Vector3ic maxSize() {
        return new Vector3i(Config.CONFIG.Turbine.MaxLength, Config.CONFIG.Turbine.MaxHeight, Config.CONFIG.Turbine.MaxWidth);
    }

    @Override
    public void validateStage1() throws ValidationException {
        if (rotorBearings.size() != 2) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.rotor_bearing_count");
        }
    }

    @Override
    public boolean allowedInteriorBlock(Block block) {
        return block.defaultBlockState().isAir() || TurbineCoilRegistry.isBlockAllowed(block);
    }

    @Override
    public void rectangularValidationStarted() {
        foundShafts = 0;
        foundBlades = 0;
    }

    @Override
    public void rectangularBlockValidated(Block block) {
        if (block == TurbineRotorShaft.INSTANCE) {
            foundShafts++;
        }
        if (block == TurbineRotorBlade.INSTANCE) {
            foundBlades++;
        }
    }

    @Override
    public void validateStage2() throws ValidationException {
        if (foundShafts != rotorShafts.size()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.dangling_internal_part");
        }
        if (foundBlades != attachedBladeCount) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.dangling_internal_part");
        }
    }

    @Override
    public void validateStage3() throws ValidationException {
        Iterator<TurbineRotorBearingTile> iterator = rotorBearings.iterator();
        TurbineRotorBearingTile primaryBearing = iterator.next();
        TurbineRotorBearingTile secondaryBearing = iterator.next();
        BlockPos bearingPosition = primaryBearing.getBlockPos();
        Direction marchDirection;
        if (bearingPosition.getX() == min().x()) {
            marchDirection = Direction.EAST;
        } else if (bearingPosition.getX() == max().x()) {
            marchDirection = Direction.WEST;
        } else if (bearingPosition.getY() == min().y()) {
            marchDirection = Direction.UP;
        } else if (bearingPosition.getY() == max().y()) {
            marchDirection = Direction.DOWN;
        } else if (bearingPosition.getZ() == min().z()) {
            marchDirection = Direction.SOUTH;
        } else if (bearingPosition.getZ() == max().z()) {
            marchDirection = Direction.NORTH;
        } else {
            throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.rotor_bearing_position_undefined");
        }
        int marchedBlocks = 0;
        {
            int x = bearingPosition.getX();
            int y = bearingPosition.getY();
//? if =26.1.2 || =26.3 {
            int z = bearingPosition.getZ();
            final int marchX = marchDirection.getUnitVec3i().getX();
            final int marchY = marchDirection.getUnitVec3i().getY();
            final int marchZ = marchDirection.getUnitVec3i().getZ();
            marchedBlocks--;
//?} else if =1.21.1 {
/*            int z = bearingPosition.getZ();
            final int marchX = marchDirection.getNormal().getX();
            final int marchY = marchDirection.getNormal().getY();
            final int marchZ = marchDirection.getNormal().getZ();
            marchedBlocks--;
*/
//?}
            do {
                x += marchX;
                y += marchY;
                z += marchZ;
                marchedBlocks++;
            } while (blocks.getTile(x, y, z) instanceof TurbineRotorShaftTile);
            if (rotorShafts.size() != marchedBlocks) {
                throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.rotor_shaft_off_shaft");
            }
            if (!(blocks.getTile(x, y, z) instanceof TurbineRotorBearingTile)) {
                throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.rotor_shaft_bearing_ends");
            }
        }

        marchedBlocks = 0;

        final Vec3i[] bladeDirections = new Vec3i[4];

        {
            int i = 0;
            for (Direction value : Direction.values()) {
//? if =26.1.2 || =26.3 {
                if (value != marchDirection && value != marchDirection.getOpposite()) {
                    bladeDirections[i++] = value.getUnitVec3i();
                }
//?} else if =1.21.1 {
/*                if (value != marchDirection && value != marchDirection.getOpposite()) {
                    bladeDirections[i++] = value.getNormal();
                }
*/
//?}
            }
        }


        for (int i = 0; i < rotorShafts.size(); i++) {
            final var rotorShaftPos = rotorShafts.get(i).getBlockPos();
            for (int j = 0; j < 4; j++) {
                int x = rotorShaftPos.getX();
                int y = rotorShaftPos.getY();
                int z = rotorShaftPos.getZ();
                final var bladeDirection = bladeDirections[j];
                final int marchX = bladeDirection.getX();
                final int marchY = bladeDirection.getY();
                final int marchZ = bladeDirection.getZ();
                marchedBlocks--;
                do {
                    x += marchX;
                    y += marchY;
                    z += marchZ;
                    marchedBlocks++;
                } while (blocks.getTile(x, y, z) instanceof TurbineRotorBladeTile);
            }
        }

        if (marchedBlocks != attachedBladeCount) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.rotor_blade_off_blade");
        }

        Vector3i sliceMin = new Vector3i(min()).add(1, 1, 1);
        Vector3i sliceMax = new Vector3i(max()).sub(1, 1, 1);

        final int layerCount = rotorShafts.size();
        int[] layerFlags = new int[layerCount];
        final int axisComponent = marchDirection.getAxis().choose(0, 1, 2);
        final int axisPosOffset = sliceMin.get(axisComponent);

        Util.chunkCachedBlockStateIteration(sliceMin, sliceMax, level, (state, pos) -> {
            if (state.isAir()) {
                return;
            }
            Block block = state.getBlock();
            if (block == TurbineRotorShaft.INSTANCE) {
                return;
            }
            int axisPos = pos.get(axisComponent);
            int layerIndex = axisPos - axisPosOffset;
            if (block == TurbineRotorBlade.INSTANCE) {
                layerFlags[layerIndex] |= 1;
            } else {
                layerFlags[layerIndex] |= 2;
            }
        });

        boolean inBlades = false;
        boolean inCoils = false;
        boolean bladesLower = false;
        int switches = 0;
        for (int i = 0; i < layerCount; i++) {
            switch (layerFlags[i]) {
                case 0 -> {
                }
                case 1 -> {
                    if (inCoils) {
                        switches++;
                        bladesLower = true;
                    }
                    if (!inBlades && switches >= 2) {
                        throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.multiple_groups");
                    }
                    inBlades = true;
                    inCoils = false;
                }
                case 2 -> {
                    if (inBlades) {
                        switches++;
                        bladesLower = false;
                    }
                    if (inBlades && switches >= 2) {
                        throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.multiple_groups");
                    }
                    inBlades = false;
                    inCoils = true;
                }
                case 3 -> throw new ValidationException("multiblock.error.biggerreactorsrework.turbine.mixed_blades_and_coil");
            }
        }

        int primaryAxisPos = primaryBearing.getBlockPos().get(marchDirection.getAxis());
        int secondaryAxisPos = secondaryBearing.getBlockPos().get(marchDirection.getAxis());
        if ((primaryAxisPos < secondaryAxisPos) ^ bladesLower) {
            primaryBearing.isRenderBearing = true;
            secondaryBearing.isRenderBearing = false;
        } else {
            primaryBearing.isRenderBearing = false;
            secondaryBearing.isRenderBearing = true;
        }

        if (switches <= 1) {
            if (primaryAxisPos > secondaryAxisPos) {
                primaryBearing.isRenderBearing = true;
                secondaryBearing.isRenderBearing = false;
            } else {
                primaryBearing.isRenderBearing = false;
                secondaryBearing.isRenderBearing = true;
            }
        }
    }

    private int foundShafts = 0;
    private int foundBlades = 0;

    private boolean updateBlockStates = false;

    private final Set<TurbineTerminalTile> terminals = new HashSet<>();
    private final biggerreactorsrework.multiblocks.terminal.TerminalMonitor terminalMonitor = new biggerreactorsrework.multiblocks.terminal.TerminalMonitor();
    private int terminalRotorStep;

    public net.minecraft.core.BlockPos appearancePos(net.minecraft.core.BlockPos fallback) {
        net.minecraft.core.BlockPos anchor = null;
        for (var terminal : terminals) {
            var pos = terminal.getBlockPos();
            if (anchor == null || pos.compareTo(anchor) < 0) anchor = pos;
        }
        return anchor == null ? fallback : anchor.immutable();
    }
    private final Set<TurbineFluidPortTile> fluidPorts = new HashSet<>();
    private final Set<TurbineRotorBearingTile> rotorBearings = new HashSet<>();
    private final ObjectArrayList<TurbineRotorShaftTile> rotorShafts = new ObjectArrayList<>();
    private int attachedBladeCount = 0;
    private final Set<TurbinePowerTapTile> powerTaps = new HashSet<>();
    private long glassCount = 0;
    private final Set<BlockPos> steamGlass = new HashSet<>();

    // Modified 2026-10-31: window layout travels only with full rotor geometry, never every frame/tick.
    public int[] steamGlassPositions(BlockPos origin) {
        int[] positions = new int[steamGlass.size() * 3];
        int i = 0;
        for (var pos : steamGlass) {
            positions[i++] = pos.getX() - origin.getX();
            positions[i++] = pos.getY() - origin.getY();
            positions[i++] = pos.getZ() - origin.getZ();
        }
        return positions;
    }

    @Override
    protected void onPartAdded(TurbineBaseTile tile) {
        if (tile instanceof TurbineTerminalTile) {
            terminals.add((TurbineTerminalTile) tile);
        }
        if (tile instanceof TurbineFluidPortTile) {
            fluidPorts.add((TurbineFluidPortTile) tile);
        }
        if (tile instanceof TurbineRotorBearingTile) {
            rotorBearings.add((TurbineRotorBearingTile) tile);
        }
        if (tile instanceof TurbineRotorShaftTile) {
            rotorShafts.add((TurbineRotorShaftTile) tile);
        }
        if (tile instanceof TurbineRotorBladeTile) {
            attachedBladeCount++;
        }
        if (tile instanceof TurbinePowerTapTile) {
            powerTaps.add((TurbinePowerTapTile) tile);
        }
        if (tile instanceof TurbineGlassTile) {
            glassCount++;
            steamGlass.add(tile.getBlockPos().immutable());
        }
    }

    @Override
    protected void onPartRemoved(TurbineBaseTile tile) {
        if (tile instanceof TurbineTerminalTile) {
            terminals.remove(tile);
        }
        if (tile instanceof TurbineFluidPortTile) {
            fluidPorts.remove(tile);
        }
        if (tile instanceof TurbineRotorBearingTile) {
            rotorBearings.remove(tile);
        }
        if (tile instanceof TurbineRotorShaftTile) {
            int index = rotorShafts.indexOf(tile);
            final var endFuelRod = rotorShafts.pop();
            if (index != rotorShafts.size()) {
                rotorShafts.set(index, endFuelRod);
            }
        }
        if (tile instanceof TurbineRotorBladeTile) {
            attachedBladeCount--;
        }
        if (tile instanceof TurbinePowerTapTile) {
            powerTaps.remove(tile);
        }
        if (tile instanceof TurbineGlassTile) {
            glassCount--;
            steamGlass.remove(tile.getBlockPos());
        }
    }

    public void updateBlockStates() {
        terminals.forEach(terminal -> {
            level.setBlockAndUpdate(terminal.getBlockPos(), terminal.getBlockState().setValue(TurbineActivity.TURBINE_STATE_ENUM_PROPERTY, simulation.active() ? TurbineActivity.ACTIVE : TurbineActivity.INACTIVE));
            terminal.setChanged();
        });
    }

    public final ArrayList<Vector4i> rotorConfiguration = new ArrayList<>();
    public Vec3i rotationAxis = new Vec3i(0, 0, 0);

    private final ITurbineSimulation simulation = createSimulation();
    // Added 2026-11-01: advancement reporting and cached server-side rotor contact volumes.
    private final biggerreactorsrework.advancement.ReworkAdvancements.Reporter advancements = new biggerreactorsrework.advancement.ReworkAdvancements.Reporter();
    private final TurbineRotorHazard rotorHazard = new TurbineRotorHazard();
    private final biggerreactorsrework.core.networking.RpmSyncTracker rpmSync = new biggerreactorsrework.core.networking.RpmSyncTracker();
    private float lastSteamDensity;
    private final biggerreactorsrework.util.TurbineAtmosphere.CondensationTimer condensationTimer =
            new biggerreactorsrework.util.TurbineAtmosphere.CondensationTimer();
    private boolean lastCondensationReady;
    public boolean condensationReady() { return condensationTimer.ready(); }

    private static ITurbineSimulation createSimulation() {
        return new ModernTurbineSimulation();
    }

    public ITurbineSimulation simulation() {
        return simulation;
    }

    @Override
    public void onDisassembled() {
        biggerreactorsrework.audio.MachineAudio.publish(2, min(), max(), terminals, false, 0);
        terminalMonitor.reset();
        if(capacityEstimate!=null)capacityEstimate.cancel(true);
        capacityEstimate=null;statisticsKey="";
        rpmSync.reset();
        simulation.reset();
        rotorHazard.clear();
        condensationTimer.reset();
        for (TurbineRotorBearingTile rotorBearing : rotorBearings) {
            level.sendBlockUpdated(rotorBearing.getBlockPos(), rotorBearing.getBlockState(), rotorBearing.getBlockState(), 0);
        }
    }

    @Override
    public void onStateTransition(AssemblyState oldAssemblyState, AssemblyState newAssemblyState) {
        IRectangularMultiblock.super.onStateTransition(oldAssemblyState, newAssemblyState);
        if (newAssemblyState == AssemblyState.ASSEMBLED) {
            onValidationPassed();
        }
    }

    protected void onValidationPassed() {
        if(capacityEstimate!=null)capacityEstimate.cancel(true);
        capacityEstimate=null;statisticsKey="";
        rpmSync.reset();
        Vector3i internalVolume = new Vector3i().add(max()).sub(min()).sub(1, 1, 1);
        condensationTimer.reset();


        BlockPos bearingPos = rotorBearings.iterator().next().getBlockPos();
        if (bearingPos.getX() == min().x() || bearingPos.getX() == max().x()) {
            internalVolume.y ^= internalVolume.x;
            internalVolume.x ^= internalVolume.y;
            internalVolume.y ^= internalVolume.x;
        }
        if (bearingPos.getZ() == min().z() || bearingPos.getZ() == max().z()) {
            internalVolume.y ^= internalVolume.z;
            internalVolume.z ^= internalVolume.y;
            internalVolume.y ^= internalVolume.z;
        }

        simulation.resize(internalVolume.x, internalVolume.y, internalVolume.z);

        for (TurbineRotorBearingTile rotorBearing : rotorBearings) {
            if (!rotorBearing.isRenderBearing) {
                continue;
            }

            for (Direction value : Direction.values()) {
                BlockPos possibleRotorPos = rotorBearing.getBlockPos().relative(value);
//? if =26.1.2 || =26.3 {
                if (level.getBlockState(possibleRotorPos).getBlock() == TurbineRotorShaft.INSTANCE) {

                    rotationAxis = value.getUnitVec3i();

                    rotorConfiguration.clear();
//?} else if =1.21.1 {
/*                if (level.getBlockState(possibleRotorPos).getBlock() == TurbineRotorShaft.INSTANCE) {

                    rotationAxis = value.getNormal();

                    rotorConfiguration.clear();
*/
//?}

                    Direction.Axis shaftAxis = value.getAxis();
                    BlockPos currentRotorPosition = possibleRotorPos;
                    BlockPos currentBladePosition;
                    while (level.getBlockState(currentRotorPosition).getBlock() == TurbineRotorShaft.INSTANCE) {
                        Vector4i shaftSectionConfiguration = new Vector4i();
                        int i = 0;
                        for (Direction bladeDirection : Direction.values()) {
                            if (bladeDirection.getAxis() == shaftAxis) {
                                continue;
                            }

                            int bladeCount = 0;

                            currentBladePosition = currentRotorPosition;
                            currentBladePosition = currentBladePosition.relative(bladeDirection);
                            while (level.getBlockState(currentBladePosition).getBlock() == TurbineRotorBlade.INSTANCE) {
                                bladeCount++;
                                currentBladePosition = currentBladePosition.relative(bladeDirection);
                            }

                            shaftSectionConfiguration.setComponent(i, bladeCount);

                            i++;
                        }

                        rotorConfiguration.add(shaftSectionConfiguration);
                        currentRotorPosition = currentRotorPosition.relative(value);
                    }

                    break;
                }
            }

        }

        simulation.setRotorConfiguration(rotorConfiguration);
        for (var bearing : rotorBearings) if (bearing.isRenderBearing) {
            rotorHazard.rebuild(bearing.getBlockPos(), rotationAxis, rotorConfiguration);
            break;
        }

        if (glassCount <= 0) {
            for (TurbineRotorBearingTile rotorBearing : rotorBearings) {
                rotorBearing.isRenderBearing = false;
            }
        }

        // Modified 2026-11-02: floating world-space rotations/truncation changed coil radius at large coordinates.
        int shaftAxis=rotationAxis.getX()!=0?0:rotationAxis.getY()!=0?1:2;
        Util.chunkCachedBlockStateIteration(new Vector3i(1).add(min()), new Vector3i(-1).add(max()), level, (blockState, pos) -> {
            Block block = blockState.getBlock();
            if (block instanceof AirBlock) {
                return;
            }
            TurbineCoilRegistry.CoilData coilData = TurbineCoilRegistry.getCoilData(block);
            if (coilData != null) {
                var radial=biggerreactorsrework.multiblocks.turbine.simulation.CoilCoordinates.relative(
                    pos.x(),pos.y(),pos.z(),bearingPos.getX(),bearingPos.getY(),bearingPos.getZ(),shaftAxis);
                simulation.setCoilData(radial.first(),radial.second(),coilData);
            }
        });
        simulation.updateInternalValues();
    }

    public boolean balancedOutputs;
    private int outputCursor;

    @Override
    public void tick() {
        fluidPorts.forEach(TurbineFluidPortTile::configureFluidConnection);
        if (updateBlockStates) {
            updateBlockStates = false;
            updateBlockStates();
        }

        simulation.tick();
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel && simulation.RPM() > 0 && level.getGameTime() % 10 == 0) {
            rotorHazard.tick(serverLevel, new net.minecraft.world.phys.AABB(min().x()+1, min().y()+1, min().z()+1, max().x(), max().y(), max().z()), simulation.RPM());
        }
        if (simulation.FEGeneratedLastTick() > 0) advancements.report(level, min(), max(), "turbine_power");
        condensationTimer.tick(simulation.active(), simulation.flowLastTick(), simulation.RPM());
        // Modified 2026-10-28: coast-down follows actual speed, independent of the toggle.
        biggerreactorsrework.audio.MachineAudio.publish(2, min(), max(), terminals, simulation.RPM() > 20, simulation.RPM());

        biggerreactorsrework.core.energy.PowerDistribution.distribute(simulation.battery().stored(), powerTaps,
                TurbinePowerTapTile::distributePower, simulation.battery()::extract);

        if (balancedOutputs) {
            var tank = simulation.fluidTank();
            var targets = fluidPorts.stream().sorted(java.util.Comparator.comparing(TurbineFluidPortTile::getBlockPos))
                    .<java.util.function.LongUnaryOperator>map(p -> p::offerFluid).toList();
            var result = biggerreactorsrework.thermal.BalancedOutput.distribute(tank.liquidAmount(), targets, outputCursor);
            if (result.accepted() > 0) tank.drain(tank.liquidType(), net.minecraft.core.component.DataComponentPatch.EMPTY, result.accepted(), false);
            outputCursor = result.nextCursor();
        } else for (TurbineFluidPortTile coolantPort : fluidPorts) {
            if (simulation.fluidTank().liquidAmount() < 0) {
                break;
            }
            coolantPort.pushFluid();
        }

        updateTerminals();

        float steamDensity = biggerreactorsrework.util.TurbineAtmosphere.density(
                simulation.fluidTank().vaporAmount(), simulation.fluidTank().perSideCapacity(),
                simulation.active(), simulation.flowLastTick(), simulation.nominalFlowRate());
        boolean atmosphereChanged = ((steamDensity == 0) != (lastSteamDensity == 0)) ||
                (CoreEvents.tickNumber() % 10 == 0 && Math.abs(steamDensity - lastSteamDensity) >= 0.01F);
        if (rpmSync.sample(CoreEvents.tickNumber(), simulation.RPM()) || atmosphereChanged ||
                lastCondensationReady != condensationTimer.ready() || rotorBearings.stream().anyMatch(TurbineRotorBearingTile::needsFullUpdate)) {
            lastSteamDensity = steamDensity;
            lastCondensationReady = condensationTimer.ready();
            for (TurbineRotorBearingTile rotorBearing : rotorBearings) {
                level.sendBlockUpdated(rotorBearing.getBlockPos(), rotorBearing.getBlockState(), rotorBearing.getBlockState(), 0);
            }
        }

        if (CoreEvents.tickNumber() % 2 == 0) {
            dirty();
        }
    }

    private void updateTerminals() {
        var tank = simulation.fluidTank();
        var battery = simulation.battery();
        boolean waterBlocked = simulation.ventState() == VentState.CLOSED && tank.liquidAmount() >= tank.perSideCapacity();
        var found = simulation.active() ? TerminalRules.turbine(simulation.coilWorking(), simulation.flowLastTick(), simulation.nominalFlowRate(),
                tank.vaporAmount(), waterBlocked, battery.stored() >= battery.capacity(), simulation.speedSettled(), simulation.bladeEfficiencyLastTick()) : null;
        terminalMonitor.tick(level, terminals, simulation.active(), found, this::terminalDisplay);
    }

    /** Gauges: rotor speed, steam, water, energy, speed step of the turning rotor. */
    private TerminalDisplay terminalDisplay(TerminalStatus status) {
        var tank = simulation.fluidTank();
        var battery = simulation.battery();
        terminalRotorStep = TerminalRotor.speedStep(simulation.RPM(), terminalRotorStep);
        return TerminalDisplay.of(status, true, TerminalDisplay.reading(simulation.RPM(), ITurbineSimulation.MAX_RPM, 9),
                TerminalDisplay.pixels(tank.vaporAmount(), tank.perSideCapacity(), 9),
                TerminalDisplay.pixels(tank.liquidAmount(), tank.perSideCapacity(), 9),
                TerminalDisplay.pixels(battery.stored(), battery.capacity(), 18), terminalRotorStep);
    }

    public void updateDataPacket(TurbineState turbineState) {
        turbineState.turbineActivity = simulation.active() ? TurbineActivity.ACTIVE : TurbineActivity.INACTIVE;
        turbineState.ventState = simulation.ventState();
        turbineState.coilStatus = simulation.coilEngaged();
        turbineState.balancedOutputs = balancedOutputs;

        turbineState.flowRate = simulation.nominalFlowRate();
        turbineState.efficiencyRate = simulation.bladeEfficiencyLastTick();
        turbineState.turbineOutputRate = simulation.FEGeneratedLastTick();

        turbineState.currentRPM = simulation.RPM();
        turbineState.maxRPM = ITurbineSimulation.MAX_RPM;

        turbineState.intakeStored = simulation.fluidTank().vaporAmount();
        turbineState.intakeCapacity = simulation.fluidTank().perSideCapacity();
        turbineState.intakeResourceLocation = BuiltInRegistries.FLUID.getKey(simulation().fluidTank().vaporType()).toString();

        turbineState.exhaustStored = simulation.fluidTank().liquidAmount();
        turbineState.exhaustCapacity = simulation.fluidTank().perSideCapacity();
        turbineState.exhaustResourceLocation = BuiltInRegistries.FLUID.getKey(simulation().fluidTank().liquidType()).toString();

        turbineState.energyStored = simulation.battery().stored();
        turbineState.energyCapacity = simulation.battery().capacity();
    }

    private java.util.concurrent.CompletableFuture<biggerreactorsrework.core.util.Statistics.Potential> capacityEstimate;
    private String statisticsKey="";
    public java.util.List<java.util.Map<String,Object>> statistics() {
        var rows=new java.util.ArrayList<java.util.Map<String,Object>>();
//? if =26.1.2 || =26.3 {
        if(simulation==null)return rows;
        String key=simulation.nominalFlowRate()+"/"+simulation.flowRateLimit()+"/"+simulation.serializeNBT().getBooleanOr("coilEngaged", false)+"/"+rotorShafts.size()+"/"+simulation.fluidTank().vaporType();
        if(!key.equals(statisticsKey)){if(capacityEstimate!=null)capacityEstimate.cancel(true);capacityEstimate=null;statisticsKey=key;}
//?} else if =1.21.1 {
/*        if(simulation==null)return rows;
        String key=simulation.nominalFlowRate()+"/"+simulation.flowRateLimit()+"/"+simulation.serializeNBT().getBoolean("coilEngaged")+"/"+rotorShafts.size()+"/"+simulation.fluidTank().vaporType();
        if(!key.equals(statisticsKey)){if(capacityEstimate!=null)capacityEstimate.cancel(true);capacityEstimate=null;statisticsKey=key;}
*/
//?}
        if(capacityEstimate==null && simulation instanceof biggerreactorsrework.multiblocks.turbine.simulation.modern.ModernTurbineSimulation modern)
            capacityEstimate=biggerreactorsrework.core.util.Statistics.estimate(modern.capacityStudy());
        var potential=capacityEstimate!=null && capacityEstimate.isDone() && !capacityEstimate.isCompletedExceptionally()?capacityEstimate.getNow(null):null;
        rows.add(biggerreactorsrework.core.util.Statistics.row("dimensions",(max().x()-min().x()+1)+" \u00D7 "+(max().y()-min().y()+1)+" \u00D7 "+(max().z()-min().z()+1)));
        rows.add(biggerreactorsrework.core.util.Statistics.row("rotor_shafts",rotorShafts.size()));
        rows.add(biggerreactorsrework.core.util.Statistics.pair(simulation.fluidTank()));
        rows.add(biggerreactorsrework.core.util.Statistics.rate("flow_structural",simulation.flowRateLimit()));
        rows.add(biggerreactorsrework.core.util.Statistics.rate("flow_selected",simulation.nominalFlowRate()));
        rows.add(biggerreactorsrework.core.util.Statistics.rate("conversion_current",simulation.flowLastTick()));
        rows.add(biggerreactorsrework.core.util.Statistics.row("rpm",String.format(java.util.Locale.ROOT,"%.1f RPM",simulation.RPM())));
        rows.add(biggerreactorsrework.core.util.Statistics.row("efficiency",String.format(java.util.Locale.ROOT,"%.1f %%",100*simulation.bladeEfficiencyLastTick())));
        if(simulation instanceof biggerreactorsrework.multiblocks.turbine.simulation.modern.ModernTurbineSimulation modern){
            rows.add(biggerreactorsrework.core.util.Statistics.rate("blade_capacity",(long)modern.bladeCapacity()));
            rows.add(biggerreactorsrework.core.util.Statistics.rate("coil_capacity",modern.coilCapacity()));
            rows.add(biggerreactorsrework.core.util.Statistics.row("fe_per_mb",String.format(java.util.Locale.ROOT,"%.2f FE/mB",modern.fePerMB())));
        }
        rows.add(biggerreactorsrework.core.util.Statistics.power("power_gross",simulation.FEGeneratedLastTick()));
        if(potential!=null){rows.add(biggerreactorsrework.core.util.Statistics.rate("conversion_potential",potential.converted()));rows.add(biggerreactorsrework.core.util.Statistics.rate("flow_efficient",potential.burn()));rows.add(biggerreactorsrework.core.util.Statistics.power("power_potential",potential.power()));}
        else rows.add(biggerreactorsrework.core.util.Statistics.row("power_potential","@status:calculating"));
        rows.add(biggerreactorsrework.core.util.Statistics.quantity("steam_stored",simulation.fluidTank().vaporAmount()));
        rows.add(biggerreactorsrework.core.util.Statistics.quantity("water_stored",simulation.fluidTank().liquidAmount()));
        if(simulation.fluidTank() instanceof biggerreactorsrework.multiblocks.turbine.simulation.modern.FluidTank tank){rows.add(biggerreactorsrework.core.util.Statistics.rate("input_current",tank.inputRate));rows.add(biggerreactorsrework.core.util.Statistics.rate("output_current",tank.outputRate));rows.add(biggerreactorsrework.core.util.Statistics.rate("water_discarded",tank.discardedLastTick));}
        rows.add(biggerreactorsrework.core.util.Statistics.row("vent","@status:vent_"+simulation.ventState().name().toLowerCase(java.util.Locale.ROOT)));
        String reason=!simulation.active()?"inactive":simulation.fluidTank().vaporAmount()==0?"no_steam":simulation.ventState()==biggerreactorsrework.multiblocks.turbine.state.VentState.CLOSED && simulation.fluidTank().liquidAmount()>=simulation.fluidTank().perSideCapacity()?"cold_blocked":"normal";
        rows.add(biggerreactorsrework.core.util.Statistics.row("status","@status:"+reason));
        return rows;
    }

    @SuppressWarnings("UnnecessaryReturnStatement")
    public void runRequest(String requestName, @Nullable Object requestData) {
        // Modified 2026-10-30: validate enum domains before invoking simulation controls.
        switch (requestName) {
            // Set the turbine to ACTIVE or INACTIVE.
            case "setActive": {
                if (!(requestData instanceof Integer value) || value < 0 || value > 1) {
                    return;
                }
                setActive(TurbineActivity.fromInt((Integer) requestData) == TurbineActivity.ACTIVE);
                return;
            }
            // Change flow rate by value.
            case "changeFlowRate": {
                if (!(requestData instanceof Long)) {
                    return;
                }
                long current = simulation.nominalFlowRate();
                long delta = (Long) requestData;
                long target = delta > 0 && current > Long.MAX_VALUE - delta ? Long.MAX_VALUE
                        : delta < 0 && current < Long.MIN_VALUE - delta ? Long.MIN_VALUE : current + delta;
                simulation.setNominalFlowRate(target);
                return;
            }
            // Set coils to engaged or disengaged.
            case "setCoilEngaged": {
                if (!(requestData instanceof Integer value) || value < 0 || value > 1) {
                    return;
                }
                setCoilEngaged(((Integer) requestData != 0));
                return;
            }
            // Set vent state to OVERFLOW, ALL, or CLOSED.
            case "setVentState": {
                if (!(requestData instanceof Integer value) || value < 0 || value > 2) {
                    return;
                }
                setVentState(VentState.fromInt((int) requestData));
                return;
            }
            case "balancedOutputs": {
                if (requestData instanceof Boolean value) {
                    balancedOutputs = value;
                    dirty();
                }
                return;
            }
        }
    }

    private void setVentState(VentState newVentState) {
        simulation.setVentState(newVentState);
    }

    public void setCoilEngaged(boolean engaged) {
        simulation.setCoilEngaged(engaged);
    }

    @Override
    protected boolean hasStoredContents() { return simulation!=null && (simulation.battery().stored()>0 || simulation.fluidTank().liquidAmount()>0 || simulation.fluidTank().vaporAmount()>0
                || simulation.fluidTank() instanceof biggerreactorsrework.util.FluidTransitionTank tank && tank.hasStoredContents()); }

    @Override
    public CompoundTag mergeNBTs(CompoundTag nbtA, CompoundTag nbtB) {
        return nbtA;
    }

    @Nonnull
    public CompoundTag write() {
        var nbt = simulation().serializeNBT();
        nbt.putBoolean("balancedOutputs", balancedOutputs);
        nbt.putInt("outputCursor", outputCursor);
        return nbt;
    }

    public void read(CompoundTag compound) {
//? if =26.1.2 || =26.3 {
        simulation.deserializeNBT(compound);
        balancedOutputs = compound.getBooleanOr("balancedOutputs", false);
        outputCursor = compound.getIntOr("outputCursor", 0);
        updateBlockStates = true;
//?} else if =1.21.1 {
/*        simulation.deserializeNBT(compound);
        balancedOutputs = compound.getBoolean("balancedOutputs");
        outputCursor = compound.getInt("outputCursor");
        updateBlockStates = true;
*/
//?}
    }

    public void toggleActive() {
        setActive(!simulation.active());
    }

    public void setActive(boolean active) {
        if (simulation.active() != active) {
            simulation.setActive(active);
            updateBlockStates = true;
        }
    }

    @Nonnull
    @Override
    public DebugInfo getControllerDebugInfo() {
        return new DebugInfo("Turbine Simulation").add(simulation.debugString());
    }
}
