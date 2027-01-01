package biggerreactorsrework.gametest;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.multiblocks.battery.blocks.*;
import biggerreactorsrework.multiblocks.battery.containers.BatteryTerminalContainer;
import biggerreactorsrework.multiblocks.battery.state.BatteryState;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryBaseTile;
//? if =26.1.2 || =26.3 {
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** Added 2026-10-29: terminal and body menus retain their origins but share one synced appearance identity. */
public final class BatteryAppearanceGameTests {
//?} else if =1.21.1 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/^* Added 2026-10-29: terminal and body menus retain their origins but share one synced appearance identity. ^/
@GameTestHolder(BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class BatteryAppearanceGameTests {
*/
//?}
    @GameTest(template = "empty_7x7x7", timeoutTicks = 160)
    public static void allBatteryEntryPointsShareTheTerminalAppearance(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++)
            h.setBlock(x, y, z, x == 2 && y == 2 && z == 2 ? BatteryCell.INSTANCE : BatteryCasing.INSTANCE);
        var terminal = new BlockPos(1, 2, 2);
        var secondTerminal = new BlockPos(3, 2, 2);
        var body = new BlockPos(1, 1, 1);
        var glass = new BlockPos(2, 3, 2);
        h.setBlock(terminal, BatteryTerminal.INSTANCE);
        h.setBlock(secondTerminal, BatteryTerminal.INSTANCE);
        h.setBlock(glass, BatteryGlass.INSTANCE);
        h.setBlock(2, 2, 1, BatteryEnergyPort.INSTANCE);
        h.setBlock(2, 2, 3, BatteryEnergyPort.INSTANCE);
        var sensorPos = new BlockPos(2, 1, 2);
//? if =26.1.2 || =26.3 {
        h.setBlock(sensorPos, BatteryRedstonePort.INSTANCE);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(((BatteryBaseTile) GameTestSupport.be(h,terminal)).isBatteryAssembled(), "battery not ready"))
                .thenExecute(() -> {
//?} else if =1.21.1 {
/*        h.setBlock(sensorPos, BatteryRedstonePort.INSTANCE);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(((BatteryBaseTile) h.getBlockEntity(terminal)).isBatteryAssembled(), "battery not ready"))
                .thenExecute(() -> {
*/
//?}
                    var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
                    var expected = h.absolutePos(terminal);
//? if =26.1.2 || =26.3 {
                    for (var relative : java.util.List.of(terminal, secondTerminal, body, glass)) {
                        var tile = (BatteryBaseTile) GameTestSupport.be(h,relative);
                        var menu = new BatteryTerminalContainer(42, tile.getBlockPos(), player);
//?} else if =1.21.1 {
/*                    for (var relative : java.util.List.of(terminal, secondTerminal, body, glass)) {
                        var tile = (BatteryBaseTile) h.getBlockEntity(relative);
                        var menu = new BatteryTerminalContainer(42, tile.getBlockPos(), player);
*/
//?}
                        var packet = (BatteryState) menu.getGuiPacket();
                        var data = packet.write();
                        h.assertTrue(expected.asLong() == (Long) data.get("appearancePos"), "appearance depends on clicked block " + relative);
                        h.assertTrue(menu.machinePos().equals(tile.getBlockPos()), "appearance identity changed the menu/network origin");
                        var received = new BatteryState(tile);
                        h.assertTrue(!received.appearanceReady, "appearance was editable before its identity arrived");
                        received.read(data);
                        h.assertTrue(received.appearanceReady && received.appearancePos.equals(expected), "appearance identity was lost in synchronization");
//? if =26.1.2 || =26.3 {
                    }
                    h.assertTrue(GameTestSupport.be(h,new BlockPos(2, 2, 1)) instanceof net.minecraft.world.MenuProvider, "energy port lost its own menu");
                    var sensor = (biggerreactorsrework.multiblocks.battery.tiles.BatteryRedstonePortTile) GameTestSupport.be(h,sensorPos);
                    var sensorMenu = new biggerreactorsrework.multiblocks.battery.containers.BatteryRedstonePortContainer(43, sensor.getBlockPos(), player);
//?} else if =1.21.1 {
/*                    }
                    h.assertTrue(h.getBlockEntity(new BlockPos(2, 2, 1)) instanceof net.minecraft.world.MenuProvider, "energy port lost its own menu");
                    var sensor = (biggerreactorsrework.multiblocks.battery.tiles.BatteryRedstonePortTile) h.getBlockEntity(sensorPos);
                    var sensorMenu = new biggerreactorsrework.multiblocks.battery.containers.BatteryRedstonePortContainer(43, sensor.getBlockPos(), player);
*/
//?}
                    var snapshot = sensorMenu.getGuiPacket().write();
                    h.assertTrue(expected.asLong() == (Long) snapshot.get("appearancePos"), "sensor uses a different appearance identity");
                    var receivedSensor = biggerreactorsrework.multiblocks.battery.tiles.BatteryRedstonePortTile.SUPPLIER.create(sensor.getBlockPos(), sensor.getBlockState());
                    receivedSensor.read(snapshot);
                    h.assertTrue(receivedSensor.batteryState().appearanceReady && receivedSensor.batteryState().appearancePos.equals(expected), "sensor lost the battery theme identity on synchronization");
                    h.assertTrue(sensorMenu.machinePos().equals(sensor.getBlockPos()), "theme sharing changed the sensor request origin");
                }).thenSucceed();
    }

    /** Added 2026-12-31: the cells show empty, charging, discharging or idle from the real energy flow. */
    @GameTest(template = "empty_7x7x7", timeoutTicks = 160)
    public static void cellsFollowTheEnergyFlow(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++)
            h.setBlock(x, y, z, x == 2 && y == 2 && z == 2 ? BatteryCell.INSTANCE : BatteryCasing.INSTANCE);
        var terminal = new BlockPos(1, 2, 2);
        var cell = new BlockPos(2, 2, 2);
        h.setBlock(terminal, BatteryTerminal.INSTANCE);
        h.setBlock(2, 2, 1, BatteryEnergyPort.INSTANCE);
        h.setBlock(2, 2, 3, BatteryEnergyPort.INSTANCE);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(tile(h, terminal).isBatteryAssembled(), "battery not ready"))
                .thenExecute(() -> {
                    var c = tile(h, terminal).controller();
                    var hold = biggerreactorsrework.multiblocks.battery.state.BatteryCellFlow.HOLD;
                    expect(h, cell, "EMPTY", "assembled without energy");
                    h.assertTrue(c.insert(1000, false) >= 500, "battery refused the test energy");
                    c.tick();
                    expect(h, cell, "CHARGING", "first energy in");
                    for (int i = 0; i < hold - 1; i++) c.tick();
                    expect(h, cell, "CHARGING", "one tick short of the hold");
                    c.tick();
                    expect(h, cell, "IDLE", "no flow");
                    for (int i = 0; i < hold; i++) {
                        c.extract(10, false);
                        c.tick();
                    }
                    expect(h, cell, "DISCHARGING", "more out than in");
                    for (int i = 0; i < hold; i++) {
                        c.insert(10, false);
                        c.extract(10, false);
                        c.tick();
                    }
                    expect(h, cell, "IDLE", "balanced flow");
                    for (int i = 0; i < 1000 && c.stored() > 0; i++) {
                        c.extract(c.stored(), false);
                        c.tick();
                    }
                    expect(h, cell, "EMPTY", "drained to zero");
                }).thenSucceed();
    }

    private static void expect(GameTestHelper h, BlockPos cell, String charge, String when) {
        var shown = h.getBlockState(cell).getValue(BatteryCell.CHARGE);
        h.assertTrue(shown.name().equals(charge), "cell shows " + shown + " instead of " + charge + ": " + when);
    }

//? if =26.1.2 || =26.3 {
    private static BatteryBaseTile tile(GameTestHelper h, BlockPos pos) {
        return (BatteryBaseTile) GameTestSupport.be(h, pos);
    }
//?} else if =1.21.1 {
/*    private static BatteryBaseTile tile(GameTestHelper h, BlockPos pos) {
        return (BatteryBaseTile) h.getBlockEntity(pos);
    }
*/
//?}
}
