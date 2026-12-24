package biggerreactorsrework.multiblocks.battery.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.DirectionToggle;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.battery.containers.BatteryEnergyPortContainer;
import biggerreactorsrework.multiblocks.battery.state.BatteryEnergyPortState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;

public final class BatteryEnergyPortScreen extends MachineScreen<BatteryEnergyPortContainer> {
    private static final int WIDTH = 160;

    public BatteryEnergyPortScreen(BatteryEnergyPortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 52);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.BATTERY;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private BatteryEnergyPortState state() {
        return (BatteryEnergyPortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.battery_energy_port." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.add(new DirectionToggle(() -> !state().direction, () -> StatusColor.CYAN, () -> StatusColor.RED,
                () -> menu.executeRequest("setDirection", state().direction ? 1 : 0))
                .tooltip(() -> ArtWidget.lines(translate(state().automaticDirection
                        ? "screen.biggerreactorsrework.port.direction_automatic" : key("direction_toggle.tooltip"))))
                .disabledWhen(() -> state().automaticDirection, Component.empty()), SWITCH_X, 18);
        text(panel, SWITCH_LABEL_X, 22, WIDTH - 50, () -> translate(key("direction_toggle." + (state().direction ? "input" : "output"))));
        text(panel, 8, 38, WIDTH - 16, () -> translate(key(state().connected ? "connected" : "disconnected")));
    }
}
