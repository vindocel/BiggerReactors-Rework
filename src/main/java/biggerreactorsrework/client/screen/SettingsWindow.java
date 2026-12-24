package biggerreactorsrework.client.screen;

import biggerreactorsrework.client.GuiThemes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.Window;
import steelframe.api.style.Metrics;
import steelframe.api.theme.Theme;
import steelframe.api.widget.Button;
import steelframe.api.widget.ColorButton;
import steelframe.api.widget.Label;
import steelframe.api.widget.Slider;
import steelframe.api.widget.Toggle;

/** Local appearance of the machine and, for machines with sound, its volume. */
final class SettingsWindow {
    static final String KEY = "settings";
    private static final int MIN_WIDTH = 190, MARGIN = 6, INSET = 12, GAP = 10, STEP_BUTTON = 15, STEP_GAP = 4;

    private SettingsWindow() {}

    private static Component text(String key) {
        return Component.translatable("screen.biggerreactorsrework.settings." + key);
    }

    static Window create(MachineLook look, BlockPos pos) {
        int labelWidth = Minecraft.getInstance().font.width(text("all"));
        int width = Math.max(MIN_WIDTH, MARGIN + labelWidth + 4 + Metrics.SWITCH_WIDTH + MARGIN);
        return Window.of(KEY, text("title"), width, look.hasSound() ? 136 : 90)
                .content(panel -> build(panel, look, pos));
    }

    private static void build(Panel panel, MachineLook look, BlockPos pos) {
        int width = panel.width(), choice = (width - 2 * INSET - GAP) / 2;
        panel.add(Label.of(text("background")).width(width - 2 * INSET), INSET, 12);
        panel.add(look("light", Theme.LIGHT, false, pos).size(choice, 22), INSET, 26);
        panel.add(look("dark", Theme.DARK, true, pos).size(choice, 22), width - INSET - choice, 26);

        int switchX = width - MARGIN - Metrics.SWITCH_WIDTH;
        panel.add(Label.of(text("all")).width(switchX - MARGIN - 2), MARGIN, 65);
        panel.add(Toggle.of(Bind.of(GuiThemes::applyToAll, all -> GuiThemes.setApplyToAll(pos, all)))
                .tooltip(() -> List.of(text(GuiThemes.applyToAll() ? "all.on" : "all.off"))), switchX, 62);
        if (!look.hasSound()) return;

        Bind<Integer> volume = Bind.of(() -> GuiThemes.volume(pos), value -> GuiThemes.setVolume(pos, value));
        panel.add(Label.of(() -> Component.translatable("screen.biggerreactorsrework.settings.volume",
                volume.get() == 0 ? text("volume.mute") : Component.literal(volume.get() + "%")))
                .centered().width(width - 2 * INSET), INSET, 89);
        int sliderX = INSET + STEP_BUTTON + STEP_GAP;
        panel.add(Button.icon(Icons.MINUS_8, () -> volume.set(volume.get() - 10))
                .disabledWhen(() -> volume.get() <= 0, Component.empty())
                .size(STEP_BUTTON, STEP_BUTTON).tooltip(text("volume.decrease")), INSET, 104);
        panel.add(Slider.of(volume, 0, 100).step(10).width(width - 2 * sliderX)
                .tooltip(text("volume.help")), sliderX, 105);
        panel.add(Button.icon(Icons.PLUS_8, () -> volume.set(volume.get() + 10))
                .disabledWhen(() -> volume.get() >= 100, Component.empty())
                .size(STEP_BUTTON, STEP_BUTTON).tooltip(text("volume.increase")), width - INSET - STEP_BUTTON, 104);
    }

    private static ColorButton look(String name, Theme theme, boolean dark, BlockPos pos) {
        return ColorButton.of(theme::panel, () -> GuiThemes.choose(pos, dark))
                .label(text(name))
                .selectedWhen(() -> GuiThemes.dark(pos) == dark)
                .tooltip(List::of);
    }
}
