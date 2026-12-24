package biggerreactorsrework.multiblocks.battery.client;

import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.multiblocks.battery.containers.BatteryRedstonePortContainer;
import biggerreactorsrework.multiblocks.battery.tiles.BatteryRedstonePortTile;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.screen.Tab;
import steelframe.api.widget.Button;
import steelframe.api.widget.Field;

/** One tab per charge condition, edited as a draft until it is applied. */
public final class BatteryRedstonePortScreen extends MachineScreen<BatteryRedstonePortContainer> {
    private static final int WIDTH = 220, X = 10, LINE = WIDTH - 2 * X;
    private static final List<Icon> ICONS = List.of(Icons.REDSTONE_DISABLED, Icons.REDSTONE_ABOVE, Icons.REDSTONE_BELOW,
            MachineIcons.BATTERY, MachineIcons.BATTERY);

    private int mode;
    private boolean loaded;
    private String threshold = "";

    public BatteryRedstonePortScreen(BatteryRedstonePortContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 210);
    }

    /** Centers the panel together with its column of tabs. */
    @Override
    protected int panelOffsetX() {
        return 14;
    }

    @Override
    protected MachineLook look() {
        return MachineLook.BATTERY;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.biggerreactorsrework.battery_redstone." + key, args);
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        for (int i = 0; i < ICONS.size(); i++) {
            int index = i;
            Icon icon = ICONS.get(i);
            Tab tab = Tab.left(icon, text("mode." + i)).selectedWhen(() -> mode == index).onClick(() -> mode = index)
                    .disabledWhen(() -> !loaded, Component::empty);
            screen.tab(icon.library() ? tab : tab.paintContent(MachineArt.tabIcon(icon)));
        }
        screen.home(this::home);
    }

    private void load() {
        mode = menu.tile.mode().ordinal();
        threshold = Double.toString(menu.tile.threshold());
        loaded = true;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!loaded && menu.tile.settingsReady) load();
    }

    private boolean percentage() {
        return mode == 1 || mode == 2;
    }

    private double selectedThreshold() {
        if (!percentage()) return menu.tile.threshold();
        try {
            return Double.parseDouble(threshold.replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private boolean ready() {
        return loaded && BatteryRedstonePortTile.valid(mode, selectedThreshold());
    }

    private void apply() {
        if (ready()) menu.runRequest("configure", Map.of("mode", mode, "threshold", selectedThreshold()));
    }

    private void home(Panel panel) {
        text(panel, X, 8, LINE, title::getString);
        text(panel, X, 30, LINE, () -> text("mode." + mode).getString());
        panel.paint(c -> {
            int y = 50;
            for (var line : c.font().split(text("help." + mode), LINE)) {
                c.text(line, X, y, c.theme().text());
                y += c.font().lineHeight;
            }
            if (percentage()) c.text(text("threshold"), X, 107, c.theme().text());
            if (loaded && !ready()) c.text(text("invalid"), X, 140, c.theme().errorColor());
        });
        panel.add(Field.text(Bind.of(() -> threshold, value -> threshold = value)).maxLength(16).size(170, 16)
                .disabledWhen(() -> !loaded, Component.empty()).visibleWhen(this::percentage), X, 119);
        panel.add(Button.icon(Icons.ENTER, this::apply).size(15, 15).tooltip(text("apply"))
                .disabledWhen(() -> !ready(), Component.empty()).visibleWhen(this::percentage), WIDTH - 26, 119);
        text(panel, X, 157, LINE, () -> text("charge", String.format(Locale.ROOT, "%.2f", menu.tile.charge)).getString());
        text(panel, X, 170, LINE, () -> text(!loaded ? "loading" : !menu.tile.assembled ? "unassembled"
                : menu.tile.output ? "on" : "off").getString());
        panel.add(Button.icon(Icons.REVERT, this::load).size(15, 15).tooltip(text("revert"))
                .disabledWhen(() -> !loaded, Component.empty()), WIDTH - 44, 188);
        panel.add(Button.icon(Icons.CONFIRM, this::apply).size(15, 15).tooltip(text("apply"))
                .disabledWhen(() -> !ready(), Component.empty()), WIDTH - 26, 188);
    }
}
