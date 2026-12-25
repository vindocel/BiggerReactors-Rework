package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.client.screen.StatisticsWindow;
import biggerreactorsrework.core.client.gui.GuiSync;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorTerminalContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorActivity;
import biggerreactorsrework.multiblocks.reactor.state.ReactorState;
import biggerreactorsrework.multiblocks.reactor.state.ReactorType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Label;

/** What the terminals of both reactor types share: readouts on the left, fuel and heat bars, and the two switches. */
public abstract class ReactorTerminalScreen extends MachineScreen<ReactorTerminalContainer> {
    static final int GAUGE_Y = 25, SYMBOL_Y = 6, OUTPUT_Y = 38;
    private static final int HEIGHT = 136, TITLE_WIDTH = 98, READOUT_X = 27, READOUT_WIDTH = 78;
    private static final Set<String> BURN_ROWS = Set.of("burn_potential", "manual_limit", "burn_current", "status");

    private final Inventory inventory;

    protected ReactorTerminalScreen(ReactorTerminalContainer menu, Inventory inventory, Component title, int width) {
        super(menu, inventory, title, width, HEIGHT);
        this.inventory = inventory;
    }

    /** The terminal for the reactor's current type; the screen changes by itself when the type does. */
    public static ReactorTerminalScreen create(ReactorTerminalContainer menu, Inventory inventory, Component unused) {
        Component title = Component.translatable("screen.biggerreactorsrework.reactor_terminal");
        return ((ReactorState) menu.getGuiPacket()).reactorType == ReactorType.ACTIVE
                ? new ActiveReactorTerminalScreen(menu, inventory, title)
                : new PassiveReactorTerminalScreen(menu, inventory, title);
    }

    protected abstract ReactorType type();

    /** Where the labels beside the switches end. */
    protected abstract int statusRight();

    protected abstract void output(Panel panel);

    @Override
    protected final MachineLook look() {
        return MachineLook.REACTOR;
    }

    @Override
    protected final void buildMachine(ScreenBuilder screen) {
        screen.home(this::home).tab(settingsTab()).tab(statisticsTab());
    }

    protected final ReactorState state() {
        return (ReactorState) guiState();
    }

    static String key(String name) {
        return "screen.biggerreactorsrework.reactor_terminal." + name;
    }

    private void home(Panel panel) {
        panel.add(Label.of(title).width(TITLE_WIDTH), 8, 6);
        panel.paint(ReactorTerminalScreen::background);

        readout(panel, 19, () -> RenderHelper.formatValue(state().heatGenerated, 1, "kJ/t", true));
        panel.add(ArtWidget.area(16, 16).tip(key("temperature.tooltip")), 8, 19);
        panel.add(ArtWidget.area(77, 16).tip(() -> String.format("%.3f kJ/t", state().heatGenerated)), 26, 19);

        readout(panel, 57, () -> String.format(Locale.ROOT, "%.4f mB/t", state().fuelUsageRate));
        panel.add(ArtWidget.area(16, 16).tooltip(this::burn), 8, 57);
        panel.add(ArtWidget.area(77, 16).tooltip(this::burn), 26, 57);

        Supplier<String> efficiency = () -> String.format("%.1f%%", state().structuralEfficiency * 100);
        readout(panel, 76, efficiency);
        panel.add(ArtWidget.area(16, 16).tip(key("reactivity_rate.tooltip")), 8, 76);
        panel.add(ArtWidget.area(77, 16).tip(efficiency), 26, 76);

        symbol(panel, 110, SYMBOL_Y, MachineIcons.FUEL_MIX, 0, 0, key("fuel_mix.tooltip"));
        symbol(panel, 132, SYMBOL_Y, MachineIcons.CASE_HEAT, 0, 0, key("case_heat.tooltip"));
        symbol(panel, 154, SYMBOL_Y, MachineIcons.FUEL_HEAT, 0, 0, key("fuel_heat.tooltip"));
        gauge(panel, 109, GAUGE_Y, (c, x, y) ->
                MachineArt.fuel(c, x, y, state().wasteStored, state().blutoniumStored, state().fuelStored, state().fuelCapacity)).tip(this::fuelMix);
        gauge(panel, 131, GAUGE_Y, (c, x, y) -> MachineArt.heat(c, x, y, state().heatCapturable, state().heatScale))
                .tip(() -> heat(state().heatCapturable));
        gauge(panel, 153, GAUGE_Y, (c, x, y) -> MachineArt.heat(c, x, y, state().heatGenerated, state().heatScale))
                .tip(() -> heat(state().heatGenerated));

        toggleRow(panel, 98, StatusColor.GREEN, this::active, on -> menu.executeRequest("setActive", on ? 1 : 0),
                () -> translate(key("activity_toggle.tooltip")),
                () -> translate(key(active() ? "activity_toggle.online" : "activity_toggle.offline")),
                statusRight() - SWITCH_LABEL_X, () -> true);
        Supplier<String> balanced = () -> translate("thermal.biggerreactorsrework.balanced_outputs");
        toggleRow(panel, 114, StatusColor.CYAN, () -> state().balancedOutputs, on -> menu.executeRequest("balancedOutputs", on),
                balanced, balanced, statusRight() - SWITCH_LABEL_X, () -> true);
        output(panel);
    }

    private boolean active() {
        return state().reactorActivity == ReactorActivity.ACTIVE;
    }

    private static void background(Canvas c) {
        for (int y : new int[]{36, 55, 74, 93}) MachineArt.separator(c, 6, 105, y);
        c.icon(MachineIcons.TEMPERATURE, 12, 19, -1);
        c.icon(MachineIcons.FUEL_USAGE_RATE, 8, 59, -1);
        c.icon(MachineIcons.REACTIVITY, 8, 76, -1);
    }

    /** A figure of the left column beside the icon at {@code y}. */
    static void readout(Panel panel, int y, Supplier<String> value) {
        text(panel, READOUT_X, y + 4, READOUT_WIDTH, value);
    }

    private String heat(double stored) {
        return String.format("%.1f/%.1f kJ/t", stored, state().heatScale);
    }

    private String fuelMix() {
        ReactorState state = state();
        var blutonium = Math.min(state.blutoniumStored, state.fuelStored);
        if (blutonium > 0)
            return String.format(translate(key("fuel_mix_gauge_blutonium.tooltip")),
                    RenderHelper.formatValue((state.fuelStored + state.wasteStored) / 1000.0, "B", true),
                    RenderHelper.formatValue(state.fuelCapacity / 1000.0, "B", true),
                    RenderHelper.formatValue((state.fuelStored - blutonium) / 1000.0, "B", true),
                    RenderHelper.formatValue(blutonium / 1000.0, "B", true),
                    RenderHelper.formatValue(state.wasteStored / 1000.0, "B", true));
        return String.format(translate(key("fuel_mix_gauge.tooltip")),
                RenderHelper.formatValue((state.fuelStored + state.wasteStored) / 1000.0, "B", true),
                RenderHelper.formatValue(state.fuelCapacity / 1000.0, "B", true),
                RenderHelper.formatValue(state.fuelStored / 1000.0, "B", true),
                RenderHelper.formatValue(state.wasteStored / 1000.0, "B", true));
    }

    /** Burn rate, its limits and what holds it back, from the server's statistics. */
    private List<Component> burn() {
        List<Component> lines = new ArrayList<>();
        for (var row : GuiSync.statistics(menu)) {
            String name = String.valueOf(row.get("key"));
            if (!BURN_ROWS.contains(name)) continue;
            lines.add(Component.translatable("screen.biggerreactorsrework.statistics." + name).append(": ")
                    .append(StatisticsWindow.value(String.valueOf(row.get("value")))));
        }
        return lines.isEmpty()
                ? List.of(Component.translatable("screen.biggerreactorsrework.statistics.status.calculating")) : lines;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (state().reactorType == type()) return;
        var other = create(menu, inventory, title);
        //? if >=26.3 {
        /*minecraft.gui.setScreen(other);
        *///?} else {
        minecraft.setScreen(other);
        //?}
    }
}
