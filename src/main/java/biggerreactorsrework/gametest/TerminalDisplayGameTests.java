package biggerreactorsrework.gametest;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.core.util.BlockStates;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryTerminalTile;
import biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerTerminalTile;
import biggerreactorsrework.multiblocks.reactor.state.ReactorActivity;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorTerminalTile;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.terminal.TerminalTile;
import biggerreactorsrework.multiblocks.turbine.tiles.TurbineTerminalTile;
import biggerreactorsrework.util.GuideStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
//? if =26.1.2 || =26.3 {
import net.minecraft.gametest.framework.GameTestHelper;

/** Added 2026-12-23: terminal screens follow the real contents and conditions of assembled machines. */
public final class TerminalDisplayGameTests {
    private static <T extends BlockEntity> T tile(GameTestHelper h, BlockPos pos) {
        return GameTestSupport.be(h, pos);
    }

    private static void receive(BlockEntity copy, BlockEntity source, GameTestHelper h) {
        GameTestSupport.update(copy, source.getUpdateTag(h.getLevel().registryAccess()), h);
    }
//?} else if =1.21.1 {
/*import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

/^* Added 2026-12-23: terminal screens follow the real contents and conditions of assembled machines. ^/
@GameTestHolder(BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class TerminalDisplayGameTests {
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T tile(GameTestHelper h, BlockPos pos) {
        return (T) h.getBlockEntity(pos);
    }

    private static void receive(BlockEntity copy, BlockEntity source, GameTestHelper h) {
        copy.handleUpdateTag(source.getUpdateTag(h.getLevel().registryAccess()), h.getLevel().registryAccess());
    }
*/
//?}
    private static void shows(GameTestHelper h, BlockPos pos, TerminalStatus status) {
        var display = ((TerminalTile) tile(h, pos)).terminalDisplay();
        h.assertTrue(display.status() == status, "terminal shows " + display + " instead of " + status);
    }

    private static void gauge(GameTestHelper h, BlockPos pos, int index, int pixels) {
        var display = ((TerminalTile) tile(h, pos)).terminalDisplay();
        h.assertTrue(display.gauge(index) == pixels, "gauge " + index + " is wrong in " + display);
    }

    private static void store(Object controller, long energy) {
        try {
            var field = controller.getClass().getDeclaredField("stored");
            field.setAccessible(true);
            field.setLong(controller, energy);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void batteryTerminalRisesWithItsCharge(GameTestHelper h) {
        GuideStructures.battery().parts().forEach(h::setBlock);
        var pos = new BlockPos(0, 2, 2);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.EMPTY))
                .thenExecute(() -> {
                    h.assertTrue(h.getBlockState(pos).getValue(BlockStates.FACING) == Direction.WEST, "terminal does not face outward");
                    var controller = ((BatteryTerminalTile) tile(h, pos)).controller();
                    store(controller, controller.capacity() / 2);
                })
                .thenWaitUntil(() -> {
                    gauge(h, pos, 0, 4);
                    shows(h, pos, TerminalStatus.IDLE);
                })
                .thenExecute(() -> {
                    BatteryTerminalTile source = tile(h, pos);
                    var copy = BatteryTerminalTile.SUPPLIER.create(source.getBlockPos(), source.getBlockState());
                    h.assertTrue(copy.terminalDisplay().equals(TerminalDisplay.EMPTY), "new terminal is not dark");
                    copy.setLevel(h.getLevel());
                    receive(copy, source, h);
                    h.assertTrue(copy.terminalDisplay().equals(source.terminalDisplay()), "screen was lost in synchronization");
                    store(source.controller(), source.controller().capacity());
                })
                .thenWaitUntil(() -> {
                    gauge(h, pos, 0, 9);
                    shows(h, pos, TerminalStatus.CHARGED);
                }).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 400)
    public static void reactorTerminalShowsWhyItStopped(GameTestHelper h) {
        GuideStructures.reactor(3, false).parts().forEach(h::setBlock);
        var pos = new BlockPos(0, 1, 1);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE))
                .thenExecute(() -> ((ReactorTerminalTile) tile(h, pos)).controller().setActive(ReactorActivity.ACTIVE))
                .thenWaitUntil(() -> shows(h, pos, TerminalStatus.NO_FUEL))
                .thenExecute(() -> {
                    var controller = ((ReactorTerminalTile) tile(h, pos)).controller();
                    h.assertTrue(controller.refuel(controller.simulation().fuelTank().capacity(), false) > 0, "fuel rejected");
                })
                .thenWaitUntil(() -> {
                    shows(h, pos, TerminalStatus.ACTIVE);
                    h.assertTrue(((TerminalTile) tile(h, pos)).terminalDisplay().gauge(0) >= 6, "fuel is not shown");
                    h.assertTrue(((TerminalTile) tile(h, pos)).terminalDisplay().gauge(2) > 0, "reaction is not shown");
                })
                .thenExecute(() -> ((ReactorTerminalTile) tile(h, pos)).controller().setAllControlRodLevels(100))
                .thenWaitUntil(() -> shows(h, pos, TerminalStatus.RODS_CLOSED))
                .thenExecute(() -> ((ReactorTerminalTile) tile(h, pos)).controller().setActive(ReactorActivity.INACTIVE))
                .thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE)).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void exchangerTerminalShowsTheMissingFluid(GameTestHelper h) {
        GuideStructures.exchanger().parts().forEach(h::setBlock);
        var pos = new BlockPos(1, 1, 0);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE))
                .thenExecute(() -> {
                    var tank = ((HeatExchangerTerminalTile) tile(h, pos)).controller().evaporatorTank;
                    tank.fill(Fluids.WATER, DataComponentPatch.EMPTY, tank.perSideCapacity, false);
                })
                .thenWaitUntil(() -> {
                    shows(h, pos, TerminalStatus.NO_HOT_FLUID);
                    gauge(h, pos, 2, 6);
                }).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void turbineTerminalShowsMissingSteam(GameTestHelper h) {
        GuideStructures.turbine().parts().forEach(h::setBlock);
        var pos = new BlockPos(0, 1, 2);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE))
                .thenExecute(() -> ((TurbineTerminalTile) tile(h, pos)).controller().setActive(true))
                .thenWaitUntil(() -> shows(h, pos, TerminalStatus.NO_STEAM))
                .thenExecute(() -> ((TurbineTerminalTile) tile(h, pos)).controller().setActive(false))
                .thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE)).thenSucceed();
    }

    private static void rpm(GameTestHelper h, BlockPos pos, double value) {
        var simulation = ((TurbineTerminalTile) tile(h, pos)).controller().simulation();
        try {
            var field = simulation.getClass().getDeclaredField("rpm");
            field.setAccessible(true);
            field.setDouble(simulation, value);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    /** Added 2026-12-24: the turning rotor speed travels in steps of 100 RPM and goes back to 0 when the rotor stops. */
    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void turbineTerminalSendsTheRotorSpeedInSteps(GameTestHelper h) {
        GuideStructures.turbine().parts().forEach(h::setBlock);
        var pos = new BlockPos(0, 1, 2);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.IDLE))
                .thenExecute(() -> rpm(h, pos, 1800))
                .thenWaitUntil(() -> {
                    int step = ((TerminalTile) tile(h, pos)).terminalDisplay().gauge(4);
                    h.assertTrue(step >= 15 && step <= 18, "rotor speed step " + step + " for about 1800 RPM");
                })
                .thenExecute(() -> rpm(h, pos, 0))
                .thenWaitUntil(() -> gauge(h, pos, 4, 0)).thenSucceed();
    }

    /** Added 2026-12-24: the battery screen color follows the charge; a red battery that keeps losing energy blinks. */
    @GameTest(template = "empty_7x7x7", timeoutTicks = 600)
    public static void batteryScreenColorFollowsTheCharge(GameTestHelper h) {
        GuideStructures.battery().parts().forEach(h::setBlock);
        var pos = new BlockPos(0, 2, 2);
        var inlet = new BlockPos(2, 2, 0);
        var outlet = new BlockPos(2, 2, 4);
        h.startSequence().thenWaitUntil(() -> shows(h, pos, TerminalStatus.EMPTY))
                .thenExecute(() -> {
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, inlet)).setDirection(biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.PortDirection.INLET);
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, outlet)).setDirection(biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.PortDirection.OUTLET);
                    var c = ((BatteryTerminalTile) tile(h, pos)).controller();
                    store(c, c.capacity() * 8 / 10);
                })
                .thenWaitUntil(() -> { gauge(h, pos, 3, 0); gauge(h, pos, 5, 0); shows(h, pos, TerminalStatus.IDLE); })
                .thenExecute(() -> { var c = ((BatteryTerminalTile) tile(h, pos)).controller(); store(c, c.capacity() * 4 / 10); })
                .thenWaitUntil(() -> { gauge(h, pos, 3, 1); gauge(h, pos, 4, 0); })
                .thenExecute(() -> { var c = ((BatteryTerminalTile) tile(h, pos)).controller(); store(c, c.capacity() / 10); })
                .thenWaitUntil(() -> { gauge(h, pos, 3, 2); gauge(h, pos, 4, 0); })
                .thenWaitUntil(() -> {
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, inlet)).insertEnergy(100, false);
                    gauge(h, pos, 5, 1);
                    gauge(h, pos, 3, 2);
                    gauge(h, pos, 4, 0);
                })
                .thenWaitUntil(() -> {
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, inlet)).insertEnergy(50, false);
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, outlet)).extractEnergy(100, false);
                    gauge(h, pos, 4, 1);
                    gauge(h, pos, 3, 2);
                })
                .thenExecute(() -> { var c = ((BatteryTerminalTile) tile(h, pos)).controller(); store(c, c.capacity() * 8 / 10); })
                .thenWaitUntil(() -> {
                    ((biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile) tile(h, outlet)).extractEnergy(100, false);
                    gauge(h, pos, 3, 0);
                    gauge(h, pos, 4, 0);
                    gauge(h, pos, 5, 1);
                }).thenSucceed();
    }

    private TerminalDisplayGameTests() {
    }
}
