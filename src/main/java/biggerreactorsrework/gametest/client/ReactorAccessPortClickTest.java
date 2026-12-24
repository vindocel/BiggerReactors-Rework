package biggerreactorsrework.gametest.client;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorCasing;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorControlRod;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorTerminal;
import biggerreactorsrework.multiblocks.reactor.client.ReactorAccessPortScreen;
import biggerreactorsrework.multiblocks.reactor.state.ReactorAccessPortState;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorAccessPortTile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
//? if =26.1.2 || =26.3 {
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?} else if =1.21.1 {
/*import net.minecraft.world.level.GameRules;
*/
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.concurrent.CompletableFuture;

/** Added 2026-11-28: checks real access port mouse events and server synchronization in a development client. */
@EventBusSubscriber(modid = BiggerReactors.modid, value = Dist.CLIENT)
public final class ReactorAccessPortClickTest {
    private static final int DIRECTION_ROW = 24;
    private static final int RECOVERY_OR_EXTRACT_ROW = 40;
    private static final int AUTO_INPUT_ROW = 56;
    private static boolean started;
    private static BlockPos portPos;
    private static int stage;
    private static int ticksInStage;

    private ReactorAccessPortClickTest() { }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("rework.testReactorPortClicks")) return;
        var client = Minecraft.getInstance();
//? if =26.1.2 || =1.21.1 {
        var currentScreen = client.screen;
//?} else if =26.3 {
/*        var currentScreen = client.gui.screen();
*/
//?}
        if (!started && currentScreen instanceof TitleScreen) {
            started = true;
            var name = "ReactorAccessPortClickTest" + System.currentTimeMillis();
//? if =26.1.2 || =26.3 {
            var settings = new LevelSettings(name, GameType.CREATIVE,
                    new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
//?} else if =1.21.1 {
/*            var settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
*/
//?}
            client.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0, false, false),
                    registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)
                            .value().createWorldDimensions(), currentScreen);
            return;
        }
        if (!started || client.player == null || client.getSingleplayerServer() == null || stage == 9) return;
        if (++ticksInStage > 200) throw new IllegalStateException("Reactor port click test timed out at stage " + stage);
        if (ticksInStage < 10) return;

        if (stage == 0) {
            placeReactor(client);
            advance();
            return;
        }
        if (stage == 1) {
            if (openPort(client)) advance();
            return;
        }
        if (!(currentScreen instanceof ReactorAccessPortScreen screen)) return;
        var state = (ReactorAccessPortState) screen.getMenu().getGuiPacket();
        switch (stage) {
            case 2 -> {
                if (state.direction) click(screen, AUTO_INPUT_ROW);
            }
            case 3 -> {
                if (state.autoInput) click(screen, RECOVERY_OR_EXTRACT_ROW);
            }
            case 4 -> {
                if (state.recoverFuel) click(screen, DIRECTION_ROW);
            }
            case 5 -> {
                if (!state.direction && !state.recoverFuel) click(screen, RECOVERY_OR_EXTRACT_ROW);
            }
            case 6 -> {
                if (state.autoExtract) click(screen, RECOVERY_OR_EXTRACT_ROW);
            }
            case 7 -> {
                if (!state.autoExtract) click(screen, DIRECTION_ROW);
            }
            case 8 -> {
                if (state.direction && state.autoInput) {
                    advance();
                    BiggerReactors.LOGGER.info("REACTOR_PORT_CLICK_PASS: direction, recovery, auto input and auto extract synchronized");
                    client.stop();
                }
            }
            default -> throw new IllegalStateException("Unexpected port click test stage " + stage);
        }
    }

    private static void placeReactor(Minecraft client) {
        var origin = client.player.blockPosition().east(3);
        portPos = origin.offset(0, 1, 1);
        var server = client.getSingleplayerServer();
        CompletableFuture.runAsync(() -> {
            var level = server.overworld();
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    for (int z = 0; z < 3; z++) {
                        if (x == 1 && y == 1 && z == 1) continue;
                        level.setBlockAndUpdate(origin.offset(x, y, z), ReactorCasing.INSTANCE.defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(origin.offset(1, 1, 1), ReactorFuelRod.INSTANCE.defaultBlockState());
            level.setBlockAndUpdate(origin.offset(1, 2, 1), ReactorControlRod.INSTANCE.defaultBlockState());
            level.setBlockAndUpdate(origin.offset(2, 1, 1), ReactorTerminal.INSTANCE.defaultBlockState());
            level.setBlockAndUpdate(portPos, ReactorAccessPort.INSTANCE.defaultBlockState());
        }, server).join();
    }

    private static boolean openPort(Minecraft client) {
        var server = client.getSingleplayerServer();
        return CompletableFuture.supplyAsync(() -> {
            if (!(server.overworld().getBlockEntity(portPos) instanceof ReactorAccessPortTile port)
                    || port.nullableController() == null || port.controller().simulation() == null) return false;
            return server.getPlayerList().getPlayers().getFirst().openMenu(port, portPos).isPresent();
        }, server).join();
    }

    private static void click(ReactorAccessPortScreen screen, int y) {
//? if =26.1.2 || =26.3 {
        var click = new MouseButtonEvent(screen.getLeftPos() + 16, screen.getTopPos() + y, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0));
        screen.mouseClicked(click, false);
        screen.mouseReleased(click);
//?} else if =1.21.1 {
/*        double x = screen.getGuiLeft() + 16;
        double screenY = screen.getGuiTop() + y;
        screen.mouseClicked(x, screenY, 0);
        screen.mouseReleased(x, screenY, 0);
*/
//?}
        advance();
    }

    private static void advance() {
        stage++;
        ticksInStage = 0;
    }
}
