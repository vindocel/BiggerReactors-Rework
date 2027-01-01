package biggerreactorsrework.client.guide;

import biggerreactorsrework.calculator.design.PlantLayout;
import biggerreactorsrework.client.deps.RecipeViewerData;
import biggerreactorsrework.core.modular.block.IConnectedTexture;
import biggerreactorsrework.core.multiblock.IAssemblyStateBlock;
import biggerreactorsrework.core.multiblock.rectangular.IAxisPositionBlock.AxisPosition;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryCasing;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryCell;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort;
import biggerreactorsrework.multiblocks.battery.blocks.BatteryGlass;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerCasingBlock;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerCondenserChannelBlock;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerEvaporatorChannelBlock;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerGlassBlock;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorCasing;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorGlass;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorManifold;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineCasing;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineGlass;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorBlade;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorShaft;
import biggerreactorsrework.core.util.BlockStates;
import biggerreactorsrework.core.util.FluidPath;
import biggerreactorsrework.fluids.LiquidObsidian;
import biggerreactorsrework.fluids.Steam;
import biggerreactorsrework.util.GuideStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideStructure;
import steelframe.api.guide.GuideWalls;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The machines as structures of the 3D viewer: the examples of the book and the calculated plants. */
final class MachineStructures {
    static final int INLET = 0xFF57C75E, OUTLET = 0xFFE39A3C;
    private static final double RPM = -30;
    /** Clearance between the coolant and the grille of a manifold. */
    private static final double MANIFOLD_INSET = 0.5 / 16;
    /** What a running machine holds: rods full of fuel with some waste, and coolant part cold and part hot. */
    private static final double WASTE = 0.15, HOT = 0.4;
    /** Pixels between the fuel and the top plate of the rod, which would share a plane when the casing is hidden. */
    private static final int FUEL_GAP = 1;
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(
            Direction.UP, IConnectedTexture.Module.TOP_CONNECTED_PROPERTY,
            Direction.DOWN, IConnectedTexture.Module.BOTTOM_CONNECTED_PROPERTY,
            Direction.NORTH, IConnectedTexture.Module.NORTH_CONNECTED_PROPERTY,
            Direction.SOUTH, IConnectedTexture.Module.SOUTH_CONNECTED_PROPERTY,
            Direction.WEST, IConnectedTexture.Module.WEST_CONNECTED_PROPERTY,
            Direction.EAST, IConnectedTexture.Module.EAST_CONNECTED_PROPERTY);
    private static final Comparator<BlockPos> ORDER =
            Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getX);
    private static final Map<String, GuideWalls> WALLS = new HashMap<>();

    private record Machine(Map<BlockPos, BlockState> blocks, int width, int height, int depth, BlockPos offset) {
        BlockState at(int x, int y, int z) {
            return blocks.get(new BlockPos(x - offset.getX(), y - offset.getY(), z - offset.getZ()));
        }

        int bounds(BlockPos p) {
            return edge(p.getX(), width) + edge(p.getY(), height) + edge(p.getZ(), depth);
        }

        private static int edge(int v, int size) {
            return v == 0 || v == size - 1 ? 1 : 0;
        }
    }

    /** The coolant before and after the reactor heats it, and the water it turns into steam. */
    private record Contents(Supplier<FluidStack> cold, Supplier<FluidStack> hot, Supplier<FluidStack> water, Supplier<FluidStack> steam) {
        Contents(FluidStack cold, FluidStack hot) {
            this(() -> cold, () -> hot, always(new FluidStack(Fluids.WATER, 1000)), always(new FluidStack(Steam.INSTANCE, 1000)));
        }

        private static Supplier<FluidStack> always(FluidStack stack) {
            return () -> stack;
        }
    }

    private MachineStructures() { }

    static ModelPages pages(GuideStructures.Example e) {
        String id = "guide/" + e.id();
        var parts = new LinkedHashMap<>(e.parts());
        var ports = new ArrayList<GuideStructure.Mark>();
        var circuits = new HashSet<Block>();
        parts.keySet().stream().filter(pos -> parts.get(pos).is(HeatExchangerFluidPortBlock.INSTANCE)).sorted(ORDER).forEach(pos -> {
            var channel = Direction.stream().map(side -> parts.get(pos.relative(side))).filter(MachineStructures::channel).findFirst().orElseThrow();
            boolean inlet = circuits.add(channel.getBlock());
            parts.put(pos, parts.get(pos).setValue(BlockStates.PORT_DIRECTION, inlet)
                    .setValue(HeatExchangerFluidPortBlock.CONDENSER, channel.is(HeatExchangerCondenserChannelBlock.INSTANCE)));
            ports.add(new GuideStructure.Mark(pos.getX(), pos.getY(), pos.getZ(), inlet ? INLET : OUTLET));
        });
        FluidStack cold = new FluidStack(Fluids.WATER, 1000), hot = new FluidStack(Steam.INSTANCE, 1000);
        if (!circuits.isEmpty()) {
            for (var exchange : RecipeViewerData.heatExchanges()) {
                boolean obsidian = exchange.output().is(LiquidObsidian.INSTANCE);
                if (exchange.evaporation() || !obsidian && !cold.is(Fluids.WATER)) continue;
                cold = exchange.output();
                hot = exchange.input();
            }
        }
        var structure = structure(id, id, List.of(new Machine(parts, e.width(), e.height(), e.depth(), BlockPos.ZERO)),
                ports, new Contents(cold, hot));
        return new ModelPages(title(e.id().equals("minimal"), e.width(), e.height(), e.depth()), structure);
    }

    private static Component title(boolean minimum, int w, int h, int d) {
        return Component.translatable("guide.biggerreactorsrework.viewer." + (minimum ? "minimum" : "dimensions"), w, h, d);
    }

    /**
     * Calculated machines, with the coolant heating up in the manifolds and cooling down in the condenser channels. The
     * machines of one {@code result} share the choice of walls, seen alone or together.
     */
    static GuideStructure plant(String result, String id, List<PlantLayout.Placed> placed, FluidStack cold, FluidStack hot) {
        var machines = new ArrayList<Machine>();
        var ports = new ArrayList<GuideStructure.Mark>();
        for (var p : placed) {
            var m = p.machine();
            machines.add(new Machine(m.blocks(), m.width(), m.height(), m.depth(), p.offset()));
            for (var port : m.ports()) {
                var pos = port.pos().offset(p.offset());
                ports.add(new GuideStructure.Mark(pos.getX(), pos.getY(), pos.getZ(), port.role().inlet() ? INLET : OUTLET));
            }
        }
        return structure("calculator/" + result, "calculator/" + result + "/" + id, machines, ports, new Contents(cold, hot));
    }

    private static GuideStructure structure(String walls, String id, List<Machine> machines, List<GuideStructure.Mark> ports, Contents contents) {
        var builder = GuideStructure.builder().id(GuideIds.own(id)).wallChoice(WALLS.computeIfAbsent(walls, key -> new GuideWalls(true)));
        var owners = new HashMap<BlockPos, Machine>();
        for (var machine : machines) add(builder, machine, owners, contents);
        for (var port : ports) builder.mark(port.x(), port.y(), port.z(), port.argb());
        return builder.look((view, block, state) -> look(owners.get(new BlockPos(block.x(), block.y(), block.z())), view, block, state)).build();
    }

    private static void add(GuideStructure.Builder builder, Machine machine, Map<BlockPos, Machine> owners, Contents contents) {
        var positions = new ArrayList<>(machine.blocks().keySet());
        positions.sort(ORDER);
        var described = new HashSet<Block>();
        boolean rotor = false, inlet = false;
        for (var pos : positions) {
            var state = machine.blocks().get(pos);
            if (state.isAir()) continue;
            var at = pos.offset(machine.offset());
            int x = at.getX(), y = at.getY(), z = at.getZ(), bounds = machine.bounds(pos);
            String part = GuideIds.of(state.getBlock());
            Block glass = glass(state.getBlock());
            if (glass != null) {
                String frame = part + "/frame", walls = part + "/walls", panes = GuideIds.of(glass);
                if (described.add(state.getBlock())) {
                    builder.walls(walls, panes, glass::defaultBlockState).shell(frame);
                    describe(builder, frame, part("frame"), state.getBlock());
                    describe(builder, walls, part("walls"), state.getBlock());
                    describe(builder, panes, part("walls"), glass);
                }
                part = bounds > 1 ? frame : walls;
            } else if (described.add(state.getBlock())) {
                describe(builder, part, Component.empty(), state.getBlock());
                if (bounds > 0) builder.shell(part);
            }
            if (state.is(TurbineRotorBlade.INSTANCE)) {
                state = state.setValue(TurbineRotorBlade.BLADE_POSITION, pos.getZ() < machine.depth() / 2 ? 0
                        : pos.getZ() > machine.depth() / 2 ? 1 : pos.getX() < machine.width() / 2 ? 2 : 3);
            } else if (state.is(BatteryCell.INSTANCE)) {
                state = state.setValue(IAssemblyStateBlock.ASSEMBLED, true).setValue(BatteryCell.CHARGE, biggerreactorsrework.multiblocks.battery.state.BatteryCellCharge.IDLE);
            } else if (state.is(BatteryEnergyPort.INSTANCE)) {
                if (inlet) state = state.setValue(BatteryEnergyPort.PortDirection.PORT_DIRECTION_ENUM_PROPERTY, BatteryEnergyPort.PortDirection.OUTLET);
                inlet = true;
            } else if (state.is(ReactorManifold.INSTANCE)) {
                column(builder, machine, pos, contents);
            }
            rotor |= state.is(TurbineRotorShaft.INSTANCE);
            var shown = state;
            builder.block(x, y, z, () -> shown, part);
            owners.put(at, machine);
        }
        if (described.contains(HeatExchangerFluidPortBlock.INSTANCE)) {
            circuit(builder, machine, HeatExchangerCondenserChannelBlock.INSTANCE, contents.hot(), contents.cold());
            circuit(builder, machine, HeatExchangerEvaporatorChannelBlock.INSTANCE, contents.water(), contents.steam());
        }
        if (rotor) {
            String shaft = GuideIds.of(TurbineRotorShaft.INSTANCE), blade = GuideIds.of(TurbineRotorBlade.INSTANCE);
            builder.rotor(Direction.Axis.Y, machine.offset().getX() + machine.width() / 2, machine.offset().getY() + 1,
                    machine.offset().getZ() + machine.depth() / 2, () -> RPM, block -> (block.part().equals(shaft) || block.part().equals(blade))
                            && machine.at(block.x(), block.y(), block.z()) != null);
        }
    }

    private static Component part(String kind) {
        return Component.translatable("guide.biggerreactorsrework.viewer.part." + kind);
    }

    private static void describe(GuideStructure.Builder builder, String part, Component description, Block block) {
        builder.part(part, description, () -> new ItemStack(block));
    }

    private static Block glass(Block casing) {
        if (casing == ReactorCasing.INSTANCE) return ReactorGlass.INSTANCE;
        if (casing == TurbineCasing.INSTANCE) return TurbineGlass.INSTANCE;
        if (casing == BatteryCasing.INSTANCE) return BatteryGlass.INSTANCE;
        return casing == HeatExchangerCasingBlock.INSTANCE ? HeatExchangerGlassBlock.INSTANCE : null;
    }

    /** The coolant of the whole column of manifolds that starts at {@code pos}: the hot part below the cold one. */
    private static void column(GuideStructure.Builder builder, Machine machine, BlockPos pos, Contents contents) {
        if (manifold(machine, pos.below())) return;
        var top = pos;
        while (manifold(machine, top)) top = top.above();
        var at = pos.offset(machine.offset());
        double x = at.getX() + MANIFOLD_INSET, z = at.getZ() + MANIFOLD_INSET, end = 1 - 2 * MANIFOLD_INSET;
        double low = at.getY(), high = low + top.getY() - pos.getY(), middle = low + HOT * (high - low);
        builder.liquid(contents.hot(), x, low, z, x + end, middle, z + end);
        builder.liquid(contents.cold(), x, middle, z, x + end, high, z + end);
    }

    private static boolean manifold(Machine machine, BlockPos pos) {
        var state = machine.blocks().get(pos);
        return state != null && state.is(ReactorManifold.INSTANCE);
    }

    private static boolean channel(@Nullable BlockState state) {
        return state != null && (state.is(HeatExchangerCondenserChannelBlock.INSTANCE) || state.is(HeatExchangerEvaporatorChannelBlock.INSTANCE));
    }

    /** One circuit of a heat exchanger, from its inlet to its outlet: what goes in fills the first half, what comes out the other. */
    private static void circuit(GuideStructure.Builder builder, Machine machine, Block channel, Supplier<FluidStack> input, Supplier<FluidStack> output) {
        var path = path(machine, channel);
        for (int i = 0; i < path.size(); i++) {
            var step = path.get(i);
            var at = step.pos().offset(machine.offset());
            for (boolean product : new boolean[]{false, true}) {
                for (var box : FluidPath.boxes(step.entry(), step.exit(), FluidPath.span(0.5, 0.5, i, path.size(), product))) {
                    builder.liquid(product ? output : input, at.getX() + box.x0(), at.getY() + box.y0(), at.getZ() + box.z0(),
                            at.getX() + box.x1(), at.getY() + box.y1(), at.getZ() + box.z1());
                }
            }
        }
    }

    private record Step(BlockPos pos, Direction entry, Direction exit) { }

    private static List<Step> path(Machine machine, Block channel) {
        var blocks = machine.blocks();
        var path = new ArrayList<Step>();
        for (var port : blocks.entrySet()) {
            if (!port.getValue().is(HeatExchangerFluidPortBlock.INSTANCE) || !port.getValue().getValue(BlockStates.PORT_DIRECTION)) continue;
            for (var side : Direction.values()) {
                var pos = port.getKey().relative(side);
                var entry = side.getOpposite();
                var seen = new HashSet<BlockPos>();
                while (blocks.containsKey(pos) && blocks.get(pos).is(channel) && seen.add(pos)) {
                    Direction exit = null;
                    for (var next : Direction.values()) if (next != entry && blocks.get(pos).getValue(SIDES.get(next))) exit = next;
                    if (exit == null) break;
                    path.add(new Step(pos, entry, exit));
                    pos = pos.relative(exit);
                    entry = exit.getOpposite();
                }
            }
        }
        return path;
    }

    /** The whole view shows the assembled machine; a single layer shows each block on its own, facing the right way. */
    private static BlockState look(Machine machine, GuideStructure.View view, GuideStructure.Block block, BlockState state) {
        if (state.is(HeatExchangerCondenserChannelBlock.INSTANCE) || state.is(HeatExchangerEvaporatorChannelBlock.INSTANCE)) return state;
        for (var side : SIDES.entrySet()) {
            if (!state.hasProperty(side.getValue())) continue;
            var to = side.getKey();
            int x = block.x() + to.getStepX(), y = block.y() + to.getStepY(), z = block.z() + to.getStepZ();
            state = state.setValue(side.getValue(), view.whole() && machine.at(x, y, z) != null && view.at(x, y, z).is(state.getBlock()));
        }
        int x = block.x() - machine.offset().getX(), y = block.y() - machine.offset().getY(), z = block.z() - machine.offset().getZ();
        int w = machine.width(), h = machine.height(), d = machine.depth();
        if (view.whole() && state.is(ReactorFuelRod.INSTANCE)) {
            int rod = 16 * (h - 2), below = 16 * (y - 1);
            return state.setValue(ReactorFuelRod.FUEL_HEIGHT_PROPERTY, Math.clamp(rod - FUEL_GAP - below, 0, 16))
                    .setValue(ReactorFuelRod.WASTE_HEIGHT_PROPERTY, Math.clamp(Math.round(rod * WASTE) - below, 0, 16));
        }
        if (machine.bounds(new BlockPos(x, y, z)) == 0) return state;
        var outward = x == 0 ? Direction.WEST : x == w - 1 ? Direction.EAST : z == 0 ? Direction.NORTH
                : z == d - 1 ? Direction.SOUTH : y == 0 ? Direction.DOWN : Direction.UP;
        for (Property<?> property : state.getProperties())
            if (property.getName().equals("facing") && property.getPossibleValues().contains(outward)) state = with(state, property, outward);
        if (!view.whole()) return state;
        if (state.hasProperty(IAssemblyStateBlock.ASSEMBLED)) state = state.setValue(IAssemblyStateBlock.ASSEMBLED, true);
        if (state.hasProperty(AxisPosition.X_AXIS_POSITION)) {
            state = state.setValue(AxisPosition.X_AXIS_POSITION, axis(x, w)).setValue(AxisPosition.Y_AXIS_POSITION, axis(y, h))
                    .setValue(AxisPosition.Z_AXIS_POSITION, axis(z, d));
        }
        return state;
    }

    private static AxisPosition axis(int v, int size) {
        return v == 0 ? AxisPosition.LOWER : v == size - 1 ? AxisPosition.UPPER : AxisPosition.MIDDLE;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, (T) value);
    }

    /** Forgets the walls chosen in calculated machines. */
    static void forgetPlants() {
        WALLS.keySet().removeIf(id -> id.startsWith("calculator/"));
    }
}
