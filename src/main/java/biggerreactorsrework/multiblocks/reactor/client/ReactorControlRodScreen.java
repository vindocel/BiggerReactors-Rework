package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.fluids.LiquidUranium;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorControlRodContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorControlRodState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.widget.Button;
import steelframe.api.widget.Field;
import com.mojang.datafixers.util.Pair;

public final class ReactorControlRodScreen extends MachineScreen<ReactorControlRodContainer> {
    /** The name being typed; null until the player edits it, so the saved name shows as soon as it arrives. */
    private String name;

    public ReactorControlRodScreen(ReactorControlRodContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 136, 126);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.REACTOR;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home);
    }

    private ReactorControlRodState state() {
        return (ReactorControlRodState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.reactor_control_rod." + name;
    }

    private String name() {
        return name == null ? state().name : name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        text(panel, 8, 17, 120, () -> translate(key("name")));
        panel.add(Field.text(Bind.of(this::name, value -> name = value)).maxLength(16).size(105, 16), 6, 26);
        panel.add(Button.icon(Icons.ENTER, () -> menu.executeRequest("setName", name())).size(17, 14)
                .tooltip(() -> ArtWidget.lines(translate("screen.biggerreactorsrework.reactor_redstone_port.apply.tooltip"))), 114, 27);

        gauge(panel, 36, 50, (c, x, y) -> MachineArt.controlRod(c, x, y, state().insertionLevel,
                new FluidStack(LiquidUranium.INSTANCE.getSource(), 1))).tip(this::insertion);
        text(panel, 76, 77, 52, this::insertion);
        step(panel, 64, Icons.ARROW_DOWN, 1, "insert_rod.tooltip");
        step(panel, 82, Icons.ARROW_UP, -1, "retract_rod.tooltip");
    }

    private String insertion() {
        return String.format("%.1f%%", state().insertionLevel);
    }

    private void step(Panel panel, int y, Icon icon, int direction, String tooltip) {
        panel.add(Button.icon(icon, () -> {
            double amount = shiftDown() && controlDown() ? 100 : controlDown() ? 50 : shiftDown() ? 10 : 1;
            menu.executeRequest("changeInsertionLevel", new Pair<>(direction * amount, altDown()));
        }).size(14, 15).tooltip(() -> ArtWidget.lines(translate(key(tooltip)))), 58, y);
    }
}
