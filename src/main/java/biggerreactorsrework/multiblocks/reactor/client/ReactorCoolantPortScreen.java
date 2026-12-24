package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.DirectionToggle;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorCoolantPortContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorCoolantPortState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Button;

public final class ReactorCoolantPortScreen extends MachineScreen<ReactorCoolantPortContainer> {
    private static final int WIDTH = 142;

    public ReactorCoolantPortScreen(ReactorCoolantPortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 76);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.REACTOR;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private ReactorCoolantPortState state() {
        return (ReactorCoolantPortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.reactor_coolant_port." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.add(new DirectionToggle(() -> !state().direction, () -> StatusColor.CYAN, () -> StatusColor.RED,
                () -> menu.executeRequest("setDirection", state().direction ? 1 : 0))
                .tooltip(() -> ArtWidget.lines(translate(key("direction_toggle.tooltip")))), SWITCH_X, 18);
        text(panel, SWITCH_LABEL_X, 22, WIDTH - 50,
                () -> translate(key(state().direction ? "direction_toggle.input" : "direction_toggle.output")));
        panel.add(Button.icon(Icons.EJECT, () -> menu.executeRequest("dumpTanks", true)).size(15, 15)
                .tooltip(() -> ArtWidget.lines(translate(key("manual_dump.tooltip")))), SWITCH_X, 34);
        text(panel, 26, 38, WIDTH - 34, () -> translate(key("manual_dump")));
        toggleRow(panel, 50, StatusColor.CYAN, () -> state().maintenanceCold, on -> menu.executeRequest("recoverInput", on),
                () -> translate("thermal.biggerreactorsrework.recover_cold_coolant_tooltip"),
                () -> translate("thermal.biggerreactorsrework.recover_cold_coolant"), WIDTH - 50, () -> state().direction);
    }
}
