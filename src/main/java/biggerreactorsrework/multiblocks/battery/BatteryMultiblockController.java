package biggerreactorsrework.multiblocks.battery;

// Modified 2026-10-26: protect independently stocked batteries when joining controllers.

import biggerreactorsrework.Config;
import biggerreactorsrework.core.CoreEvents;
import biggerreactorsrework.core.debug.DebugInfo;
import biggerreactorsrework.core.energy.PowerDistribution;
import biggerreactorsrework.core.modular.block.IConnectedTexture;
import biggerreactorsrework.core.multiblock.MultiblockController;
import biggerreactorsrework.core.multiblock.ValidationException;
import biggerreactorsrework.core.multiblock.common.IEventMultiblock;
import biggerreactorsrework.core.multiblock.common.IPersistentMultiblock;
import biggerreactorsrework.core.multiblock.rectangular.IRectangularMultiblock;
//? if =26.1.2 || =26.3 {
import biggerreactorsrework.core.multiblock.touching.ITouchingMultiblock;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryBaseBlock;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryCell;
import biggerreactorsrework.core.util.Statistics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.PortDirection;
//?} else if =1.21.1 {
/*import biggerreactorsrework.core.multiblock.touching.ITouchingMultiblock;
import biggerreactorsrework.core.util.Statistics;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryBaseBlock;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryCell;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.PortDirection;
*/
//?}
import biggerreactorsrework.multiblocks.battery.state.BatteryActivity;
import biggerreactorsrework.multiblocks.battery.state.BatteryCellCharge;
import biggerreactorsrework.multiblocks.battery.state.BatteryCellFlow;
import biggerreactorsrework.multiblocks.battery.state.BatteryState;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalRules;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryBaseTile;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryCellTile;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile;
//? if =26.1.2 || =26.3 {
import biggerreactorsrework.multiblocks.battery.tiles.BatteryTerminalTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
//?} else if =1.21.1 {
/*import biggerreactorsrework.multiblocks.battery.tiles.BatteryTerminalTile;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
*/
//?}
import net.minecraft.world.Containers;
//? if =26.1.2 || =26.3 {
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//?} else if =1.21.1 {
/*import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
*/
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//? if =26.1.2 || =26.3 {
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import biggerreactorsrework.core.transfer.EnergyStore;
import org.joml.Vector3i;
//?} else if =1.21.1 {
/*import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.joml.Vector3i;
*/
//?}
import org.joml.Vector3ic;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.LinkedHashSet;
//? if =26.1.2 || =26.3 {
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Battery multiblock. Every cell adds {@code CellCapacity} FE of storage and {@code CellTransferRate} FE/t to both the
 * input and the output limit.
 * <p>
 * The running total is kept here and split evenly across the cells before they are saved or dropped and whenever a
 * block joins or leaves, so a broken cell keeps its share and brings it into the next battery.
 */
@ParametersAreNonnullByDefault
//?} else if =1.21.1 {
/*import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/^*
 * Battery multiblock. Every cell adds {@code CellCapacity} FE of storage and {@code CellTransferRate} FE/t to both the
 * input and the output limit.
 * <p>
 * The running total is kept here and split evenly across the cells before they are saved or dropped and whenever a
 * block joins or leaves, so a broken cell keeps its share and brings it into the next battery.
 ^/
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
*/
//?}
public class BatteryMultiblockController extends MultiblockController<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController> implements
        IRectangularMultiblock<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController>,
        IPersistentMultiblock<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController>,
        ITouchingMultiblock<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController>,
        IEventMultiblock<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController>,
        biggerreactorsrework.core.multiblock.common.ITickablePartsMultiblock<BatteryBaseTile, BatteryBaseBlock, BatteryMultiblockController> {

    /**
     * Ticks without transfer before the terminals go idle, so bursty loads do not flicker them.
     */
    private static final int IDLE_DELAY = 20;

    private final Set<BatteryCellTile> cells = new LinkedHashSet<>();
    private final Set<BatteryEnergyPortTile> energyPorts = new LinkedHashSet<>();
    private final Set<BatteryTerminalTile> terminals = new LinkedHashSet<>();
    private final List<BatteryEnergyPortTile> outlets = new ArrayList<>();
    private final biggerreactorsrework.multiblocks.terminal.TerminalMonitor terminalMonitor = new biggerreactorsrework.multiblocks.terminal.TerminalMonitor();
    private int terminalBand = -1;
    private int drainTicks;

    public final BatteryItemHandler items = new BatteryItemHandler(this::dirty);

    private long stored = 0;
    /**
     * Set when the total changed since the cells last received their shares.
     */
    private boolean cellsDirty = false;
    private long capacity = 0;
    private long transferLimit = 0;

    private long inputThisTick = 0;
    private long outputThisTick = 0;
    private long lastInput = 0;
    private long lastOutput = 0;

    private int ticksSinceTransfer = IDLE_DELAY;
    private BatteryActivity activity = BatteryActivity.IDLE;
    private final BatteryCellFlow.Tracker cellCharge = new BatteryCellFlow.Tracker();
    private boolean updateBlockStates = false;

    public BatteryMultiblockController(Level level) {
        super(level, BatteryBaseTile.class, BatteryBaseBlock.class);
    }

    @Nullable
    @Override
    public Vector3ic minSize() {
        return new Vector3i(3, 3, 3);
    }

    @Nullable
    @Override
    public Vector3ic maxSize() {
        return new Vector3i(Config.CONFIG.Battery.MaxLength, Config.CONFIG.Battery.MaxHeight, Config.CONFIG.Battery.MaxWidth);
    }

    @Override
    public boolean allowedInteriorBlock(Block block) {
        return block.defaultBlockState().isAir();
    }

    @Override
    public void validateStage1() throws ValidationException {
        if (terminals.isEmpty()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.battery.missing_terminal");
        }
        if (energyPorts.size() < 2) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.battery.missing_ports");
        }
        if (cells.isEmpty()) {
            throw new ValidationException("multiblock.error.biggerreactorsrework.battery.missing_cell");
        }
    }

    @Override
    protected void onPartAdded(BatteryBaseTile tile) {
        if (tile instanceof BatteryCellTile cell) {
            syncCells();
            cells.add(cell);
            stored = saturatedAdd(stored, cell.energy());
        }
        if (tile instanceof BatteryEnergyPortTile port) {
            energyPorts.add(port);
        }
        if (tile instanceof BatteryTerminalTile terminal) {
            terminals.add(terminal);
        }
    }

    @Override
    protected void onPartRemoved(BatteryBaseTile tile) {
        if (tile instanceof BatteryCellTile cell) {
            syncCells();
            cells.remove(cell);
            stored = Math.max(0, stored - cell.energy());
        }
        if (tile instanceof BatteryEnergyPortTile port) {
            energyPorts.remove(port);
        }
        if (tile instanceof BatteryTerminalTile terminal) {
            terminals.remove(terminal);
        }
    }

    @Override
    protected void onPartBroken(BatteryBaseTile tile) {
        // The slots have no block of their own, so breaking any part drops their items.
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, tile.getBlockPos().getX(), tile.getBlockPos().getY(), tile.getBlockPos().getZ(), stack.copy());
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public void onAssembled() {
        validationPassed();
        advancements.report(level, min(), max(), "battery_formed");
    }

    @Override
    public void onReassembled() {
        validationPassed();
        advancements.report(level, min(), max(), "battery_formed");
    }

    @Override
    public void onDisassembled() {
        syncCells();
        capacity = 0;
        transferLimit = 0;
        lastInput = 0;
        lastOutput = 0;
        outlets.clear();
        activity = BatteryActivity.IDLE;
        terminalMonitor.reset();
        terminalBand = -1;
        drainTicks = 0;
    }

    private void validationPassed() {
        capacity = saturatedMultiply(cells.size(), Config.CONFIG.Battery.CellCapacity);
        transferLimit = saturatedMultiply(cells.size(), Config.CONFIG.Battery.CellTransferRate);
        syncCells();
        long total = 0;
        for (BatteryCellTile cell : cells) {
            total = saturatedAdd(total, cell.energy());
        }
        // Modified 2026-11-01: reduced configuration capacity blocks input without deleting saved cell energy.
        stored = total;
        cellsDirty = false;

        // Give a new battery an outlet without changing a previously configured port.
        boolean anyInlet = false;
        boolean anyOutlet = false;
        for (BatteryEnergyPortTile port : energyPorts) {
            anyInlet |= port.direction() == PortDirection.INLET;
            anyOutlet |= port.direction() == PortDirection.OUTLET;
        }
        if (!anyInlet || !anyOutlet) {
            energyPorts.stream().filter(port -> !port.isDirectionConfigured())
                    .min(java.util.Comparator.comparing(BatteryEnergyPortTile::getBlockPos))
                    .ifPresent(port -> port.setDirection(port.direction().opposite()));
        }
        refreshOutlets();
        refreshCellConnections();

        cellCharge.reset(stored);
        updateBlockStates = true;
    }

    private static long saturatedAdd(long a, long b) {
        long sum = a + b;
        return sum < 0 ? Long.MAX_VALUE : sum;
    }

    /**
     * Splits the total evenly across the cells if it changed since the last split.
     */
    public void syncCells() {
        if (!cellsDirty || cells.isEmpty()) {
            return;
        }
        cellsDirty = false;
        long share = stored / cells.size();
        long remainder = stored % cells.size();
        for (BatteryCellTile cell : cells) {
            cell.setEnergy(share + (remainder-- > 0 ? 1 : 0));
        }
    }

    /**
     * A cell of this battery was placed from an item that carried energy.
     */
    public void addCellEnergy(BatteryCellTile cell, long energy) {
        syncCells();
        stored = saturatedAdd(Math.max(0, stored - cell.energy()), energy);
        cell.setEnergy(energy);
        dirty();
    }

    /**
     * Keeps configs with huge per-cell values from wrapping the totals past a long.
     */
    private static long saturatedMultiply(long a, long b) {
        long high = Math.multiplyHigh(a, b);
        long low = a * b;
        if ((high == 0 && low >= 0) || (high == -1 && low < 0)) {
            return low;
        }
        return Long.MAX_VALUE;
    }

    public void refreshOutlets() {
        outlets.clear();
        for (BatteryEnergyPortTile port : energyPorts) {
            if (port.direction() == PortDirection.OUTLET) {
                outlets.add(port);
            }
        }
    }

    public long insert(long amount, boolean simulate) {
        if (amount <= 0 || assemblyState() != AssemblyState.ASSEMBLED) {
            return 0;
        }
        long accepted = Math.min(amount, Math.min(transferLimit - inputThisTick, capacity - stored));
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            stored += accepted;
            inputThisTick += accepted;
            cellsDirty = true;
        }
        return accepted;
    }

    public long extract(long amount, boolean simulate) {
        if (amount <= 0 || assemblyState() != AssemblyState.ASSEMBLED) {
            return 0;
        }
        long extracted = Math.min(amount, Math.min(transferLimit - outputThisTick, stored));
        if (extracted <= 0) {
            return 0;
        }
        if (!simulate) {
            stored -= extracted;
            outputThisTick += extracted;
            cellsDirty = true;
        }
        return extracted;
    }

    public long stored() {
        return stored;
//? if =26.1.2 || =26.3 {
    }

    public long[] transferState() {
        return new long[]{stored, inputThisTick, outputThisTick};
    }

    public void restoreTransferState(long[] state) {
        stored = state[0];
        inputThisTick = state[1];
        outputThisTick = state[2];
    }

    public long capacity() {
//?} else if =1.21.1 {
/*    }

    public long capacity() {
*/
//?}
        return capacity;
    }
    // Added 2026-11-01: assembled battery milestone, without changes to saved charge.
    private final biggerreactorsrework.advancement.ReworkAdvancements.Reporter advancements = new biggerreactorsrework.advancement.ReworkAdvancements.Reporter();

    private void configureTurbineConnections() {
        boolean hasTurbine = false;
        boolean hasManualOutlet = false;
        BatteryEnergyPortTile freePort = null;
        for (var port : energyPorts) {
            if (port.facesTurbineOutput()) {
                hasTurbine = true;
                port.applyAutomaticDirection(PortDirection.INLET);
                continue;
            }
            hasManualOutlet |= port.manualDirection() == PortDirection.OUTLET;
            if (freePort == null || port.getBlockPos().compareTo(freePort.getBlockPos()) < 0) {
                if (freePort != null) freePort.applyAutomaticDirection(null);
                freePort = port;
            } else {
                port.applyAutomaticDirection(null);
            }
        }
        if (freePort != null) {
            freePort.applyAutomaticDirection(hasTurbine && !hasManualOutlet ? PortDirection.OUTLET : null);
        }
    }

    @Override
    public void tick() {
        configureTurbineConnections();
        chargeItems();

        long available = Math.min(stored, transferLimit - outputThisTick);
        PowerDistribution.distribute(available, outlets, BatteryEnergyPortTile::distributePower, amount -> extract(amount, false));

        lastInput = inputThisTick;
        lastOutput = outputThisTick;
        inputThisTick = 0;
        outputThisTick = 0;

        if (lastInput > 0 || lastOutput > 0) {
            ticksSinceTransfer = 0;
        } else if (ticksSinceTransfer < IDLE_DELAY) {
            ticksSinceTransfer++;
        }
        BatteryActivity newActivity = ticksSinceTransfer < IDLE_DELAY ? BatteryActivity.ACTIVE : BatteryActivity.IDLE;
        if (newActivity != activity) {
            activity = newActivity;
            updateTerminalStates();
        }

        if (cellCharge.update(stored, lastInput, lastOutput)) {
            updateCellStates();
        }

        if (updateBlockStates) {
            updateBlockStates = false;
            updateTerminalStates();
            updateCellStates();
        }

        terminalBand = TerminalRules.batteryBand(capacity > 0 ? stored / (double) capacity : 0, terminalBand);
        drainTicks = TerminalRules.batteryDrainTicks(drainTicks, lastInput, lastOutput);
        terminalMonitor.tick(level, terminals, activity == BatteryActivity.ACTIVE, TerminalRules.battery(energyPorts.size() - outlets.size(),
                outlets.size(), stored, capacity, lastInput, lastOutput, transferLimit), this::terminalDisplay);

        if (CoreEvents.tickNumber() % 2 == 0) {
            dirty();
        }
    }

    /** Gauges: charge, input, output, color band, losing energy while red (1/0), moving energy (1/0). */
    private TerminalDisplay terminalDisplay(TerminalStatus status) {
        return TerminalDisplay.of(status, false, TerminalDisplay.pixels(stored, capacity, 9),
                TerminalDisplay.pixels(lastInput, transferLimit, 9), TerminalDisplay.pixels(lastOutput, transferLimit, 9),
                Math.max(terminalBand, 0), TerminalRules.batteryDraining(terminalBand, drainTicks) ? 1 : 0, activity == BatteryActivity.ACTIVE ? 1 : 0);
    }

    /**
     * Item energy is counted in ints, so each move is capped.
     */
    private void chargeItems() {
        ItemStack discharge = items.getStackInSlot(BatteryItemHandler.DISCHARGE_SLOT);
        if (discharge.is(BatteryCell.INSTANCE.asItem())) {
            long energy = BatteryCell.storedEnergy(discharge);
            long moved = insert(energy, false);
//? if =26.1.2 || =26.3 {
            if (moved > 0) {
                var updated = discharge.copy();
                var data = updated.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (moved == energy) data.remove(BatteryCellTile.ENERGY_KEY);
//?} else if =1.21.1 {
/*            if (moved > 0) {
                ItemStack updated = discharge.copy();
                CompoundTag data = updated.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (moved == energy) data.remove(BatteryCellTile.ENERGY_KEY);
*/
//?}
                else data.putLong(BatteryCellTile.ENERGY_KEY, energy - moved);
                if (data.isEmpty()) updated.remove(DataComponents.CUSTOM_DATA);
                else updated.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                items.setStackInSlot(BatteryItemHandler.DISCHARGE_SLOT, updated);
            }
//? if =26.1.2 || =26.3 {
        } else {
            EnergyStore source = BatteryItemHandler.energy(discharge);
            if (source != null && source.canExtract()) {
//?} else if =1.21.1 {
/*        } else {
            IEnergyStorage source = BatteryItemHandler.energy(discharge);
            if (source != null && source.canExtract()) {
*/
//?}
                int room = (int) Math.min(Integer.MAX_VALUE, insert(Long.MAX_VALUE, true));
                if (room > 0) {
                    insert(source.extractEnergy(room, false), false);
                }
            }
        }
        chargeItem(items.getStackInSlot(BatteryItemHandler.CHARGE_SLOT));
    }

    public List<Map<String, Object>> statistics() {
        double charge = capacity > 0 ? Math.min(100, 100.0 * stored / capacity) : 0;
//? if =26.1.2 || =26.3 {
        return List.of(
                Statistics.row("battery_charge", String.format(java.util.Locale.ROOT, "%.1f%%", charge)),
                Statistics.row("battery_cells", cells.size()),
//?} else if =1.21.1 {
/*        return List.of(
                Statistics.row("battery_charge", String.format(Locale.ROOT, "%.1f%%", charge)),
                Statistics.row("battery_cells", cells.size()),
*/
//?}
                Statistics.row("battery_stored", stored + " FE"),
                Statistics.row("battery_capacity", capacity + " FE"),
                Statistics.row("battery_input", lastInput + " FE/t"),
                Statistics.row("battery_output", lastOutput + " FE/t"),
                Statistics.row("battery_max_input", transferLimit + " FE/t"),
                Statistics.row("battery_max_output", transferLimit + " FE/t"));
    }

    /** Modified 2026-10-27: item slots and open-menu equipment share the battery's output budget. */
//? if =26.1.2 || =26.3 {
    public int chargeItem(ItemStack stack) {
        EnergyStore target = BatteryItemHandler.energy(stack);
        if (target == null || !target.canReceive()) return 0;
//?} else if =1.21.1 {
/*    public int chargeItem(ItemStack stack) {
        IEnergyStorage target = BatteryItemHandler.energy(stack);
        if (target == null || !target.canReceive()) return 0;
*/
//?}
        int available = (int) Math.min(Integer.MAX_VALUE, extract(Long.MAX_VALUE, true));
        if (available <= 0) return 0;
        int received = Math.clamp(target.receiveEnergy(available, false), 0, available);
        if (received > 0) extract(received, false);
        return received;
    }

    private void updateTerminalStates() {
        for (BatteryTerminalTile terminal : terminals) {
            BlockState state = terminal.getBlockState();
            if (state.getValue(BatteryActivity.BATTERY_STATE_ENUM_PROPERTY) != activity) {
                level.setBlockAndUpdate(terminal.getBlockPos(), state.setValue(BatteryActivity.BATTERY_STATE_ENUM_PROPERTY, activity));
            }
        }
    }

    /**
     * Connections only update when a cell or its neighbour changes; this catches cells changed while unloaded.
     */
    private void refreshCellConnections() {
        for (BatteryCellTile cell : cells) {
            BlockPos pos = cell.getBlockPos();
            BlockState state = cell.getBlockState();
            BlockState connected = state;
            for (Direction direction : Direction.values()) {
                connected = connected.setValue(connectedProperty(direction), level.getBlockState(pos.relative(direction)).is(BatteryCell.INSTANCE));
            }
            if (connected != state) {
                level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static BooleanProperty connectedProperty(Direction direction) {
        return switch (direction) {
            case UP -> IConnectedTexture.Module.TOP_CONNECTED_PROPERTY;
            case DOWN -> IConnectedTexture.Module.BOTTOM_CONNECTED_PROPERTY;
            case NORTH -> IConnectedTexture.Module.NORTH_CONNECTED_PROPERTY;
            case SOUTH -> IConnectedTexture.Module.SOUTH_CONNECTED_PROPERTY;
            case EAST -> IConnectedTexture.Module.EAST_CONNECTED_PROPERTY;
            case WEST -> IConnectedTexture.Module.WEST_CONNECTED_PROPERTY;
        };
    }

    private void updateCellStates() {
        BatteryCellCharge shown = BatteryCellCharge.of(cellCharge.shown());
        for (BatteryCellTile cell : cells) {
            BlockState state = cell.getBlockState();
            if (state.getValue(BatteryCell.CHARGE) != shown) {
                level.setBlock(cell.getBlockPos(), state.setValue(BatteryCell.CHARGE, shown), Block.UPDATE_CLIENTS);
            }
        }
    }

    public void updateDataPacket(BatteryState state) {
        // Modified 2026-10-29: preserve the terminal's existing theme when opening through any battery part.
        terminals.stream().map(BatteryTerminalTile::getBlockPos).min(BlockPos::compareTo)
                .ifPresent(position -> {
                    state.appearancePos = position.immutable();
                    state.appearanceReady = true;
                });
        state.energyStored = stored;
        state.energyCapacity = capacity;
        state.lastInput = lastInput;
        state.lastOutput = lastOutput;
        state.transferLimit = transferLimit;
        state.cellCount = cells.size();
        int inlets = 0;
        for (BatteryEnergyPortTile port : energyPorts) {
            if (port.direction() == PortDirection.INLET) {
                inlets++;
            }
        }
        state.inletCount = inlets;
        state.outletCount = energyPorts.size() - inlets;
    }

    public void runRequest(String requestName, @Nullable Object requestData) {
    }

    @Override
    protected boolean hasStoredContents() { return stored>0
                || !items.getStackInSlot(0).isEmpty() || !items.getStackInSlot(1).isEmpty(); }

    @Override
    public CompoundTag mergeNBTs(CompoundTag nbtA, CompoundTag nbtB) {
        // Energy is saved in the cells; only the item slots are saved here.
        return nbtA.copy();
    }

    @Override
    public void read(CompoundTag nbt) {
//? if =26.1.2 || =26.3 {
        if (nbt.contains("items")) {
            items.deserializeNBT(level.registryAccess(), nbt.getCompoundOrEmpty("items"));
        }
//?} else if =1.21.1 {
/*        if (nbt.contains("items")) {
            items.deserializeNBT(level.registryAccess(), nbt.getCompound("items"));
        }
*/
//?}
        updateBlockStates = true;
    }

    @Nonnull
    @Override
    public CompoundTag write() {
        CompoundTag nbt = new CompoundTag();
        nbt.put("items", items.serializeNBT(level.registryAccess()));
        return nbt;
    }

    @Nonnull
    @Override
    public DebugInfo getControllerDebugInfo() {
        return new DebugInfo("Battery")
                .add("Cells: " + cells.size())
                .add("Stored: " + stored + " / " + capacity + " FE")
                .add("Transfer limit: " + transferLimit + " FE/t")
                .add("Last input: " + lastInput + " FE/t")
                .add("Last output: " + lastOutput + " FE/t");
    }
}
