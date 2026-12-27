package biggerreactorsrework.multiblocks.turbine.client;

import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.turbine.containers.TurbineRedstonePortContainer;
import java.util.List;
import java.util.Map;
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

/** One tab per command (left) or sensor (right), edited as a draft until it is applied. */
public final class TurbineRedstonePortScreen extends MachineScreen<TurbineRedstonePortContainer> {
    private static final int WIDTH = 206, X = 10, LINE = WIDTH - 2 * X, FIRST_SENSOR = 4, FLOW = 3;
    private static final int WITHIN = 4;
    private static final List<Icon> ICONS = List.of(Icons.REDSTONE_DISABLED, MachineIcons.REACTOR_ACTIVITY,
            MachineIcons.ROTOR_EFFICIENCY, MachineIcons.FLOW_RATE, MachineIcons.TACHOMETER, MachineIcons.BATTERY,
            MachineIcons.DROP_INPUT, MachineIcons.WATER_DROP);

    private int mode, behavior;
    private boolean loaded;
    private String low, high;

    public TurbineRedstonePortScreen(TurbineRedstonePortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 214);
        load();
        loaded = menu.tile.settingsReady;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!loaded && menu.tile.settingsReady) load();
    }

    @Override
    protected MachineLook look() {
        return MachineLook.TURBINE;
    }

    private static Component text(String key) {
        return Component.translatable("screen.biggerreactorsrework.turbine_redstone." + key);
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        for (int i = 0; i < ICONS.size(); i++) {
            int index = i;
            boolean command = i < FIRST_SENSOR;
            Icon icon = ICONS.get(i);
            Component tooltip = Component.empty().append(text(command ? "input" : "output")).append(": ").append(text("mode." + i));
            Tab tab = (command ? Tab.left(icon, tooltip) : Tab.right(icon, tooltip))
                    .selectedWhen(() -> mode == index)
                    .onClick(() -> {
                        mode = index;
                        behavior = sensor() ? 2 : 0;
                    });
            screen.tab(icon.library() ? tab : tab.paintContent(MachineArt.tabIcon(icon)));
        }
        screen.home(this::home);
    }

    private void load() {
        mode = menu.tile.mode;
        behavior = menu.tile.behavior;
        low = Double.toString(menu.tile.low);
        high = Double.toString(menu.tile.high);
        loaded = true;
    }

    private boolean sensor() {
        return mode >= FIRST_SENSOR;
    }

    private boolean usesLow() {
        return mode == FLOW || sensor();
    }

    private boolean usesHigh() {
        return mode == FLOW && behavior == 0 || sensor() && behavior == WITHIN;
    }

    private String unit() {
        return mode == 4 ? "RPM" : mode >= 6 ? "mB" : "%";
    }

    /** The typed number, or NaN when it is not a finite, positive one. */
    private static double number(String text) {
        try {
            double number = Double.parseDouble(text);
            return Double.isFinite(number) && number >= 0 ? number : Double.NaN;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private boolean valid() {
        double l = usesLow() ? number(low) : 0, h = usesHigh() ? number(high) : 0;
        if (Double.isNaN(l) || Double.isNaN(h)) return false;
        return !(mode == FLOW && (l > 100 || h > 100)) && !(sensor() && behavior == WITHIN && h < l);
    }

    private void apply() {
        if (!valid()) return;
        menu.runRequest("configure", Map.of("mode", mode, "behavior", behavior,
                "low", usesLow() ? number(low) : 0.0, "high", usesHigh() ? number(high) : 0.0));
    }

    private void home(Panel panel) {
        text(panel, X, 8, LINE, title::getString);
        panel.paint(c -> {
            c.icon(ICONS.get(mode), X, 28, -1);
            int y = 49;
            var help = text("help." + mode + (mode > 0 && !sensor() ? "." + behavior : ""));
            for (var line : c.font().split(help, LINE)) {
                c.text(line, X, y, c.theme().text());
                y += c.font().lineHeight;
            }
            if (!valid()) c.text(text("invalid"), X, 177, c.theme().errorColor());
        });
        text(panel, X + 21, 32, WIDTH - 42, () -> text("mode." + mode).getString());

        Supplier<List<Component>> behaviorTip = () -> List.of(text("behavior.help." + behavior));
        panel.add(Toggle.of(Bind.of(() -> behavior == 1, on -> behavior = on ? 1 : 0)).status(StatusColor.RED)
                .tooltip(behaviorTip).visibleWhen(() -> mode != 0 && !sensor()), X, 80);
        Selector selector = Selector.of(Bind.of(() -> behavior - 2, cell -> behavior = cell + 2), 3)
                .cellStatus(0, StatusColor.RED).cellStatus(1, StatusColor.CYAN).cellStatus(2, StatusColor.YELLOW)
                .tooltip(behaviorTip).visibleWhen(this::sensor);
        panel.add(selector, X, 80);
        int labelX = X + selector.width() + 5;
        text(panel, labelX, 83, WIDTH - X - labelX, () -> mode == 0 ? "" : text("behavior." + behavior).getString());

        field(panel, 119, () -> low, value -> low = value, this::usesLow,
                () -> mode == FLOW ? behavior == 0 ? "while_on" : "set_flow" : "threshold");
        field(panel, 154, () -> high, value -> high = value, this::usesHigh, () -> mode == FLOW ? "while_off" : "maximum");

        panel.add(Button.icon(Icons.REVERT, this::load).size(15, 15).tooltip(text("revert")), WIDTH - 44, 194);
        panel.add(Button.icon(Icons.CONFIRM, this::apply).size(15, 15).tooltip(text("apply"))
                .disabledWhen(() -> !valid(), Component.empty()), WIDTH - 26, 194);
    }

    private void field(Panel panel, int y, Supplier<String> value, Consumer<String> edit, BooleanSupplier shown, Supplier<String> name) {
        Supplier<String> label = () -> text(name.get()).getString() + " (" + unit() + ")";
        text(panel, X, y - 12, LINE, () -> shown.getAsBoolean() ? label.get() : "");
        panel.add(Field.text(Bind.of(value, edit)).maxLength(32).size(160, 16)
                .tooltip(() -> List.of(Component.literal(label.get()))).visibleWhen(shown), X, y);
        panel.add(Button.icon(Icons.ENTER, this::apply).size(15, 15).tooltip(text("apply"))
                .disabledWhen(() -> !valid(), Component.empty()).visibleWhen(shown), 178, y);
    }
}
