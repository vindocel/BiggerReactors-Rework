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

    private ReactorBlutoniumGameTests() {
    }
}
