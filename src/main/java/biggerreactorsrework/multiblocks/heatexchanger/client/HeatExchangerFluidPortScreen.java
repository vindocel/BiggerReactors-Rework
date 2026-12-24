package biggerreactorsrework.multiblocks.heatexchanger.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.DirectionToggle;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.heatexchanger.containers.HeatExchangerFluidPortContainer;
import biggerreactorsrework.multiblocks.heatexchanger.state.HeatExchangerFluidPortState;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Button;

public final class HeatExchangerFluidPortScreen extends MachineScreen<HeatExchangerFluidPortContainer> {
    private static final int WIDTH = 176;

    public HeatExchangerFluidPortScreen(HeatExchangerFluidPortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 92);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.HEAT_EXCHANGER;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private HeatExchangerFluidPortState state() {
        return (HeatExchangerFluidPortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.heat_exchanger_fluid_port." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        text(panel, 8, 22, WIDTH - 16, () -> translate(key("channel_type." + (state().condenser ? "condenser" : "evaporator"))));
        // The hot side of each circuit is red: coolant arrives hot, and water leaves as steam.
        panel.add(new DirectionToggle(() -> !state().direction,
                () -> state().condenser ? StatusColor.RED : StatusColor.CYAN,
                () -> state().condenser ? StatusColor.CYAN : StatusColor.RED,
                () -> menu.executeRequest("setDirection", state().direction ? 1 : 0))
                .tooltip(() -> ArtWidget.lines(translate(state().automaticDirection
                        ? "screen.biggerreactorsrework.port.direction_automatic" : key("direction_toggle.tooltip"))))
                .disabledWhen(() -> state().automaticDirection, Component.empty()), SWITCH_X, 33);
        text(panel, SWITCH_LABEL_X, 37, WIDTH - 50, () -> translate(key("direction_toggle."
                + (state().condenser ? "coolant_" : "") + (state().direction ? "input" : "output"))));

        panel.add(Button.icon(Icons.EJECT, () -> menu.executeRequest("dumpTanks", state().condenser)).size(15, 15)
                .tooltip(() -> ArtWidget.lines(translate(key("manual_dump.tooltip")))), SWITCH_X, 49);
        text(panel, 26, 53, WIDTH - 34, () -> translate(key("manual_dump")));

        Supplier<String> recovery = () -> "thermal.biggerreactorsrework." + (state().condenser ? "recover_hot_coolant" : "recover_water");
        toggleRow(panel, 66, StatusColor.CYAN, () -> state().maintenanceCold, on -> menu.executeRequest("recoverInput", on),
                () -> translate(recovery.get() + "_tooltip"), () -> translate(recovery.get()), WIDTH - 50, () -> state().direction);
    }
}
