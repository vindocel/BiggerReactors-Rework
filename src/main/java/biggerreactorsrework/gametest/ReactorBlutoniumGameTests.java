package biggerreactorsrework.gametest;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.items.ingots.BlutoniumIngot;
import biggerreactorsrework.items.ingots.UraniumIngot;
import biggerreactorsrework.multiblocks.reactor.blocks.*;
import biggerreactorsrework.multiblocks.reactor.state.ReactorActivity;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorAccessPortTile;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorFuelRodTile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if =26.1.2 || =26.3 {

/** Added 2026-12-24: the blutonium share only changes how the fuel is drawn. */
public final class ReactorBlutoniumGameTests {
    private static <T extends BlockEntity> T tile(GameTestHelper h, BlockPos pos) {
        return GameTestSupport.be(h, pos);
    }

    private static void reload(GameTestHelper h, BlockEntity tile) {
        GameTestSupport.load(tile, tile.saveWithFullMetadata(h.getLevel().registryAccess()), h);
    }
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.gametest.*;

/^* Added 2026-12-24: the blutonium share only changes how the fuel is drawn. ^/
@GameTestHolder(BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class ReactorBlutoniumGameTests {
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T tile(GameTestHelper h, BlockPos pos) {
        return (T) h.getBlockEntity(pos);
    }

    private static void reload(GameTestHelper h, BlockEntity tile) {
        tile.loadWithComponents(tile.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
    }
*/
//?}
    /** A 3x3x3 reactor with its corner at x; access port on the east wall, terminal on the west wall. */
    private static BlockPos reactor(GameTestHelper h, int x) {
        for (int dx = 0; dx < 3; dx++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++)
            if (dx != 1 || y != 2 || z != 2) h.setBlock(x + dx, y, z, ReactorCasing.INSTANCE);
        h.setBlock(x + 1, 2, 2, ReactorFuelRod.INSTANCE);
        h.setBlock(x + 1, 3, 2, ReactorControlRod.INSTANCE);
        h.setBlock(x, 2, 2, ReactorTerminal.INSTANCE);
        var port = new BlockPos(x + 2, 2, 2);
        h.setBlock(port, ReactorAccessPort.INSTANCE);
        return port;
    }

    private static ReactorAccessPortTile port(GameTestHelper h, BlockPos pos) {
        ReactorAccessPortTile port = tile(h, pos);
        h.assertTrue(port != null && port.nullableController() != null && port.controller().simulation() != null, "reactor not assembled");
        return port;
    }

    private static void insert(GameTestHelper h, BlockPos pos, ItemStack stack) {
        var left = port(h, pos).insertItem(ReactorAccessPortTile.FUEL_INSERT_SLOT, stack, false);
        h.assertTrue(left.isEmpty(), "port refused " + stack);
    }

    private static void near(GameTestHelper h, double actual, double expected, String what) {
        h.assertTrue(Math.abs(actual - expected) < 1e-9, what + ": " + actual + " instead of " + expected);
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void blutoniumMixesThroughThePortAndSurvivesReassembly(GameTestHelper h) {
        var portPos = reactor(h, 1);
        var rodPos = new BlockPos(2, 2, 2);
        var casing = new BlockPos(1, 1, 1);
        long[] fuel = new long[1];
        h.startSequence().thenWaitUntil(() -> port(h, portPos))
                .thenExecute(() -> {
                    insert(h, portPos, new ItemStack(BlutoniumIngot.INSTANCE, 2));
                    var tank = port(h, portPos).controller().simulation().fuelTank();
                    near(h, tank.blutoniumShare(), 1, "blutonium ingots");
                    insert(h, portPos, new ItemStack(UraniumIngot.INSTANCE, 2));
                    near(h, tank.blutoniumShare(), 0.5, "half blutonium");
                    fuel[0] = tank.fuel();
                    var saved = port(h, portPos).controller().simulation().save();
                    port(h, portPos).controller().simulation().load(saved);
                    near(h, port(h, portPos).controller().simulation().fuelTank().blutoniumShare(), 0.5, "after save and load");
                })
                .thenWaitUntil(() -> h.assertTrue(((ReactorFuelRodTile) tile(h, rodPos)).blutoniumStep == 2, "rod is not drawn half blue"))
                .thenExecute(() -> h.setBlock(casing, Blocks.AIR))
                .thenWaitUntil(() -> {
                    ReactorFuelRodTile rod = tile(h, rodPos);
                    h.assertTrue(rod.fuel == fuel[0], "rod holds " + rod.fuel + " of " + fuel[0]);
                    near(h, rod.blutoniumShare, 0.5, "rod share while disassembled");
                    reload(h, rod);
                    near(h, ((ReactorFuelRodTile) tile(h, rodPos)).blutoniumShare, 0.5, "rod share after reload");
                })
                .thenExecute(() -> h.setBlock(casing, ReactorCasing.INSTANCE))
                .thenWaitUntil(() -> {
                    var tank = port(h, portPos).controller().simulation().fuelTank();
                    h.assertTrue(tank.fuel() == fuel[0], "reassembled reactor holds " + tank.fuel());
                    near(h, tank.blutoniumShare(), 0.5, "share after reassembly");
                }).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 400)
    public static void blutoniumBurnsExactlyLikeUranium(GameTestHelper h) {
        var blue = reactor(h, 0);
        var yellow = reactor(h, 4);
        int[] ticks = new int[1];
        h.startSequence().thenWaitUntil(() -> { port(h, blue); port(h, yellow); })
                .thenExecute(() -> {
                    insert(h, blue, new ItemStack(BlutoniumIngot.INSTANCE, 4));
                    insert(h, yellow, new ItemStack(UraniumIngot.INSTANCE, 4));
                    port(h, blue).controller().setActive(ReactorActivity.ACTIVE);
                    port(h, yellow).controller().setActive(ReactorActivity.ACTIVE);
                })
                .thenWaitUntil(() -> h.assertTrue(++ticks[0] >= 100, "running"))
                .thenExecute(() -> {
                    var a = port(h, blue).controller().simulation();
                    var b = port(h, yellow).controller().simulation();
                    near(h, a.fuelTank().blutoniumShare(), 1, "blue reactor share");
                    near(h, b.fuelTank().blutoniumShare(), 0, "yellow reactor share");
                    h.assertTrue(a.fuelTank().fuel() == b.fuelTank().fuel() && a.fuelTank().waste() == b.fuelTank().waste(),
                            "stock differs: " + a.fuelTank().fuel() + "/" + a.fuelTank().waste() + " and " + b.fuelTank().fuel() + "/" + b.fuelTank().waste());
                    near(h, a.fuelTank().burnedLastTick(), b.fuelTank().burnedLastTick(), "burn rate");
                    near(h, a.fuelHeat(), b.fuelHeat(), "fuel heat");
                    h.assertTrue(a.fuelTank().burnedLastTick() > 0, "the reactors did not burn");
                }).thenSucceed();
    }

    // Added 2026-12-25: stored fuel leaves as uranium or blutonium ingots in the proportion of the mix, the last scraps as cyanite.
    private static net.minecraft.world.Container chest(GameTestHelper h, BlockPos pos) {
        return (net.minecraft.world.Container) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    private static int count(net.minecraft.world.Container chest, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(item)) n += chest.getItem(i).getCount();
        return n;
    }

    private static biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank tank(GameTestHelper h, BlockPos portPos) {
        return (biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank) port(h, portPos).controller().simulation().fuelTank();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void recoveredFuelFollowsTheMix(GameTestHelper h) {
        var portPos = reactor(h, 1);
        var chestPos = portPos.east();
        h.startSequence().thenWaitUntil(() -> port(h, portPos))
                .thenExecute(() -> {
                    insert(h, portPos, new ItemStack(BlutoniumIngot.INSTANCE, 3));
                    insert(h, portPos, new ItemStack(UraniumIngot.INSTANCE, 1));
                    port(h, portPos).runRequest("recoverFuel", true);
                    var looked = port(h, portPos).extractItem(ReactorAccessPortTile.FUEL_SLOT, 64, true);
                    var taken = port(h, portPos).extractItem(ReactorAccessPortTile.FUEL_SLOT, 64, false);
                    h.assertTrue(ItemStack.matches(looked, taken), "simulated " + looked + " but took " + taken);
                    h.assertTrue(taken.is(UraniumIngot.INSTANCE) && taken.getCount() == 1, "three quarters blutonium starts with one uranium: " + taken);
                    h.assertTrue(tank(h, portPos).blutonium() == 3000 && tank(h, portPos).fuel() == 3000, "the uranium came out of the uranium");
                    h.setBlock(chestPos, Blocks.CHEST);
                })
                .thenWaitUntil(() -> h.assertTrue(count(chest(h, chestPos), BlutoniumIngot.INSTANCE) == 3, "blutonium not recovered"))
                .thenExecute(() -> {
                    h.assertTrue(count(chest(h, chestPos), UraniumIngot.INSTANCE) == 0, "uranium appeared from blutonium");
                    h.assertTrue(tank(h, portPos).fuel() == 0, "fuel left behind");
                }).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void aFullSlotOfOneKindDoesNotStopTheOther(GameTestHelper h) {
        var portPos = reactor(h, 1);
        var chestPos = portPos.east();
        h.startSequence().thenWaitUntil(() -> port(h, portPos))
                .thenExecute(() -> {
                    h.setBlock(chestPos, Blocks.CHEST);
                    var chest = chest(h, chestPos);
                    for (int i = 0; i < chest.getContainerSize() - 1; i++) chest.setItem(i, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
                    chest.setItem(chest.getContainerSize() - 1, new ItemStack(UraniumIngot.INSTANCE, 63));
                    insert(h, portPos, new ItemStack(UraniumIngot.INSTANCE, 2));
                    insert(h, portPos, new ItemStack(BlutoniumIngot.INSTANCE, 2));
                    port(h, portPos).runRequest("recoverFuel", true);
                })
                .thenWaitUntil(() -> h.assertTrue(count(chest(h, chestPos), UraniumIngot.INSTANCE) == 64, "the first uranium did not go"))
                .thenIdle(20)
                .thenExecute(() -> {
                    h.assertTrue(tank(h, portPos).fuel() == 3000 && tank(h, portPos).blutonium() == 2000, "fuel was lost or changed kind: " + tank(h, portPos).fuel() + "/" + tank(h, portPos).blutonium());
                    chest(h, chestPos).setItem(0, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> h.assertTrue(count(chest(h, chestPos), BlutoniumIngot.INSTANCE) == 2, "the blutonium did not take the free slot"))
                .thenExecute(() -> h.assertTrue(tank(h, portPos).fuel() == 1000 && tank(h, portPos).blutonium() == 0, "the uranium waits for room: " + tank(h, portPos).fuel()))
                .thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 300)
    public static void scrapsOfFuelAndWasteLeaveAsCyanite(GameTestHelper h) {
        var portPos = reactor(h, 1);
        var chestPos = portPos.east();
        h.startSequence().thenWaitUntil(() -> port(h, portPos))
                .thenExecute(() -> {
                    var tank = tank(h, portPos);
                    tank.insertFuel(300, 0, false);
                    tank.insertFuel(300, 1, false);
                    tank.insertWaste(400, false);
                    port(h, portPos).runRequest("recoverFuel", true);
                    h.setBlock(chestPos, Blocks.CHEST);
                })
                .thenWaitUntil(() -> h.assertTrue(count(chest(h, chestPos), biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE) == 1, "no cyanite"))
                .thenExecute(() -> {
                    h.assertTrue(tank(h, portPos).totalStored() == 0, "material left: " + tank(h, portPos).totalStored());
                    h.assertTrue(count(chest(h, chestPos), UraniumIngot.INSTANCE) + count(chest(h, chestPos), BlutoniumIngot.INSTANCE) == 0, "scraps became fuel");
                }).thenSucceed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 400)
    public static void runningReactorEjectsOnlyWholeWaste(GameTestHelper h) {
        var inlet = reactor(h, 1);
        var outlet = new BlockPos(2, 2, 1);
        var chestPos = outlet.north();
        int[] ticks = new int[1];
        h.setBlock(outlet, ReactorAccessPort.INSTANCE);
        h.startSequence().thenWaitUntil(() -> { port(h, inlet); port(h, outlet); })
                .thenExecute(() -> {
                    insert(h, inlet, new ItemStack(UraniumIngot.INSTANCE, 2));
                    insert(h, inlet, new ItemStack(BlutoniumIngot.INSTANCE, 2));
                    port(h, outlet).runRequest("setDirection", 1);
                    port(h, outlet).runRequest("autoExtract", true);
                    h.setBlock(chestPos, Blocks.CHEST);
                    port(h, inlet).controller().setActive(ReactorActivity.ACTIVE);
                })
                .thenWaitUntil(() -> h.assertTrue(++ticks[0] >= 200, "running"))
                .thenExecute(() -> {
                    var tank = tank(h, inlet);
                    long out = count(chest(h, chestPos), biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE) * 1000L;
                    h.assertTrue(tank.fuel() + tank.waste() + out == 4000, "material lost: fuel " + tank.fuel() + " waste " + tank.waste() + " out " + out);
                    h.assertTrue(tank.fuel() > 0, "fuel was taken out");
                    near(h, tank.blutoniumShare(), 0.5, "burning keeps the share");
                }).thenSucceed();
    }

    private ReactorBlutoniumGameTests() {
    }
}
