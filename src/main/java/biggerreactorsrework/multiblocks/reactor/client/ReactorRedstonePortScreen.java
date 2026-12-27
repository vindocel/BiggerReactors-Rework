package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorRedstonePortContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorRedstonePortSelection;
import biggerreactorsrework.multiblocks.reactor.state.ReactorRedstonePortState;
import biggerreactorsrework.multiblocks.reactor.state.ReactorRedstonePortTriggers;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.screen.Tab;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Button;
import steelframe.api.widget.Field;
import steelframe.api.widget.Selector;
import steelframe.api.widget.Toggle;

/** One tab per command (left) or sensor (right); the controls follow the chosen one. */
public final class ReactorRedstonePortScreen extends MachineScreen<ReactorRedstonePortContainer> {
    private static final int WIDTH = 158;
    /** Tabs in the order of {@link ReactorRedstonePortSelection}; the first three are commands. */
    private static final List<Choice> CHOICES = List.of(
            new Choice("input_reactor_activity", MachineIcons.REACTOR_ACTIVITY),
            new Choice("input_control_rod_insertion", MachineIcons.CONTROL_ROD_INSERTION),
            new Choice("input_eject_waste", MachineIcons.EJECT_WASTE),
            new Choice("output_fuel_temp", MachineIcons.FUEL_HEAT),
            new Choice("output_casing_temp", MachineIcons.CASE_HEAT),
            new Choice("output_fuel_enrichment", MachineIcons.FUEL_ENRICHMENT),
            new Choice("output_fuel_amount", MachineIcons.FUEL_AMOUNT),
            new Choice("output_waste_amount", MachineIcons.WASTE_AMOUNT),
            new Choice("output_output_stored", MachineIcons.BATTERY));
    private static final int COMMANDS = 3;

    private record Choice(String key, Icon icon) {}

    /** The values being typed; null until the player edits them, so the saved ones show as soon as they arrive. */
    private String first, second;

    public ReactorRedstonePortScreen(ReactorRedstonePortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 178);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.REACTOR;
    }

    private ReactorRedstonePortState state() {
        return (ReactorRedstonePortState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.reactor_redstone_port." + name;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        for (int i = 0; i < CHOICES.size(); i++) {
            int index = i;
            Choice choice = CHOICES.get(i);
            Component tooltip = Component.translatable(key(choice.key() + ".tooltip"));
            Tab tab = i < COMMANDS ? Tab.left(choice.icon(), tooltip) : Tab.right(choice.icon(), tooltip);
            screen.tab(tab.paintContent(MachineArt.tabIcon(choice.icon()))
                    .tooltipWhen(() -> ArtWidget.lines(tooltip.getString()))
                    .selectedWhen(() -> state().selectedTab.toInt() == index)
                    .onClick(() -> {
                        menu.executeRequest("setSelectedTab", index);
                        state().selectedTab = ReactorRedstonePortSelection.fromInt(index);
                    }));
        }
        screen.home(this::home);
    }

    private boolean rods() {
        return state().selectedTab == ReactorRedstonePortSelection.INPUT_CONTROL_ROD_INSERTION;
    }

    private boolean pulse() {
        return state().triggerPS == ReactorRedstonePortTriggers.PULSE_OR_ABOVE;
    }

    private boolean usesFirst() {
        return rods() || !state().isInput();
    }

    private boolean usesSecond() {
        return rods() && !pulse();
    }

    private boolean triggerSwitched() {
        return state().triggerPS.toBool() || state().triggerAB.toBool();
    }

    private void setTrigger(boolean on) {
        menu.executeRequest(state().isInput() ? "setTriggerPS" : "setTriggerAB", on);
    }

    private String first() {
        return first == null ? state().textBufferA : first;
    }

    private String second() {
        return second == null ? state().textBufferB : second;
    }

    private static String number(String text) {
        return text.replaceAll("[^\\d.]", "");
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!usesFirst()) first = null;
        if (!usesSecond()) second = null;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.add(new ArtWidget(16, 16, (c, x, y) -> c.icon(CHOICES.get(state().selectedTab.toInt()).icon(), x, y, -1))
                .tip(() -> translate(key(CHOICES.get(state().selectedTab.toInt()).key()))), 71, 20);

        panel.add(Toggle.of(Bind.of(this::triggerSwitched, this::setTrigger)).status(StatusColor.RED)
                .tooltip(() -> ArtWidget.lines(translate(key("trigger_type_toggle." + (state().isInput() ? "ps" : "ab") + ".tooltip")))), 8, 42);
        text(panel, 42, 45, WIDTH - 48, () -> translate(key("trigger_type_toggle." + (state().isInput()
                ? "ps." + (pulse() ? "on_pulse" : "on_signal")
                : "ab." + (state().triggerAB == ReactorRedstonePortTriggers.PULSE_OR_ABOVE ? "while_above" : "while_below")))));

        panel.add(Selector.of(Bind.of(() -> state().triggerMode, mode -> {
                    menu.executeRequest("setTriggerMode", mode);
                    state().triggerMode = mode;
                }), 3)
                .cellStatus(0, StatusColor.GREEN).cellStatus(1, StatusColor.RED).cellStatus(2, StatusColor.YELLOW)
                .tooltip(() -> ArtWidget.lines(translate(key("trigger_mode_toggle.tooltip"))))
                .disabledWhen(() -> !rods() || !pulse(), Component.empty()), 8, 58);
        text(panel, 59, 62, WIDTH - 65, () -> rods() && pulse() ? translate(key("trigger_mode_toggle.mode_" + mode())) : "");

        field(panel, 91, this::first, value -> first = value, this::usesFirst, "setTextBufferA");
        text(panel, 8, 82, WIDTH - 14, this::firstLabel);
        text(panel, 134, 96, WIDTH - 138, this::unit);
        field(panel, 122, this::second, value -> second = value, this::usesSecond, "setTextBufferB");
        text(panel, 8, 113, WIDTH - 14, () -> usesSecond() ? translate(key("input_control_rod_insertion.while_off")) : "");

        panel.add(Button.icon(Icons.REVERT, () -> {
            menu.executeRequest("revertChanges", 0);
            first = second = null;
        }).size(15, 15).tooltip(() -> ArtWidget.lines(translate(key("revert_changes.tooltip")))), 117, 156);
        panel.add(Button.icon(Icons.CONFIRM, this::apply).size(15, 15)
                .tooltip(() -> ArtWidget.lines(translate(key("apply_changes.tooltip")))), 135, 156);
    }

    private char mode() {
        return (char) ('a' + Math.clamp(state().triggerMode, 0, 2));
    }

    private String firstLabel() {
        if (!usesFirst()) return "";
        return translate(key(!rods() ? "text_buffer_a.trigger_at"
                : pulse() ? "text_buffer_a.mode_" + mode() : "input_control_rod_insertion.while_on"));
    }

    private String unit() {
        return switch (state().selectedTab) {
            case OUTPUT_FUEL_TEMP, OUTPUT_CASING_TEMP -> "\u00B0C";
            case OUTPUT_FUEL_ENRICHMENT, OUTPUT_ENERGY_AMOUNT -> "%";
            case OUTPUT_FUEL_AMOUNT, OUTPUT_WASTE_AMOUNT -> "mB";
            default -> "";
        };
    }

    private void field(Panel panel, int y, Supplier<String> value, Consumer<String> edit, BooleanSupplier used, String request) {
        panel.add(Field.text(Bind.of(value, edit)).maxLength(16).size(105, 16)
                .disabledWhen(() -> !used.getAsBoolean(), Component.empty()), 6, y);
        panel.add(Button.icon(Icons.ENTER, () -> menu.executeRequest(request, number(value.get()))).size(17, 14)
                .tooltip(() -> ArtWidget.lines(translate(key("apply.tooltip"))))
                .disabledWhen(() -> !used.getAsBoolean(), Component.empty()), 114, y + 1);
    }

    /** Typed values that were not entered yet are applied too. */
    private void apply() {
        setTrigger(triggerSwitched());
        menu.executeRequest("setTriggerMode", state().triggerMode);
        menu.executeRequest("setTextBufferA", number(first()));
        menu.executeRequest("setTextBufferB", number(second()));
        menu.executeRequest("applyChanges", 0);
    }
}
