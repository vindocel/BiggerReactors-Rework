package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.DirectionToggle;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorAccessPortContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorAccessPortState;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;

public final class ReactorAccessPortScreen extends MachineScreen<ReactorAccessPortContainer> {
    private static final int WIDTH = 184;

    public ReactorAccessPortScreen(ReactorAccessPortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 72);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.REACTOR;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private ReactorAccessPortState state() {
        return (ReactorAccessPortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.reactor_access_port." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.add(new DirectionToggle(() -> !state().direction, () -> StatusColor.GREEN, () -> StatusColor.BLUE,
                () -> menu.executeRequest("setDirection", state().direction ? 1 : 0))
                .tooltip(() -> ArtWidget.lines(translate(key("direction_toggle.tooltip")))), SWITCH_X, 18);
        text(panel, SWITCH_LABEL_X, 22, WIDTH - 50,
                () -> translate(key(state().direction ? "direction_toggle.input" : "direction_toggle.output")));
        // Recovery and extraction share a row: each belongs to one direction.
        option(panel, 34, "recover_fuel", StatusColor.GREEN, () -> state().recoverFuel,
                on -> menu.executeRequest("recoverFuel", on), () -> state().direction);
        option(panel, 34, "auto_extract", StatusColor.BLUE, () -> state().autoExtract,
                on -> menu.executeRequest("autoExtract", on), () -> !state().direction);
        option(panel, 50, "auto_input", StatusColor.GREEN, () -> state().autoInput,
                on -> menu.executeRequest("autoInput", on), () -> state().direction);
    }

    private static void option(Panel panel, int y, String name, StatusColor color, BooleanSupplier value,
                               Consumer<Boolean> change, BooleanSupplier shown) {
        toggleRow(panel, y, color, value, change, () -> translate(key(name + ".tooltip")), () -> translate(key(name)),
                WIDTH - 50, shown);
    }
}
