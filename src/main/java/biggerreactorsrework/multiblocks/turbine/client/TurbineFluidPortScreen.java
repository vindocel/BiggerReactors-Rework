package biggerreactorsrework.multiblocks.turbine.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.DirectionToggle;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.turbine.containers.TurbineFluidPortContainer;
import biggerreactorsrework.multiblocks.turbine.state.TurbineFluidPortState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;

public final class TurbineFluidPortScreen extends MachineScreen<TurbineFluidPortContainer> {
    private static final int WIDTH = 142;

    public TurbineFluidPortScreen(TurbineFluidPortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 40);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.TURBINE;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private TurbineFluidPortState state() {
        return (TurbineFluidPortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.turbine_fluid_port.direction_toggle." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.add(new DirectionToggle(() -> !state().direction, () -> StatusColor.CYAN, () -> StatusColor.RED,
                () -> menu.executeRequest("setDirection", state().direction ? 1 : 0))
                .tooltip(() -> ArtWidget.lines(translate(state().automaticDirection
                        ? "screen.biggerreactorsrework.port.direction_automatic" : key("tooltip"))))
                .disabledWhen(() -> state().automaticDirection, Component.empty()), SWITCH_X, 18);
        text(panel, SWITCH_LABEL_X, 22, WIDTH - 50, () -> translate(key(state().direction ? "input" : "output")));
    }
}
