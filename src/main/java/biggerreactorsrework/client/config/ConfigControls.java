package biggerreactorsrework.client.config;

import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import steelframe.api.icon.Icon;
import steelframe.api.paint.Canvas;
import steelframe.api.theme.Theme;

/** Flat buttons and the switch of the configuration screens. */
final class ConfigControls {
    static final int ACCENT = 0xFF6FD9E8, TEXT = 0xFFE0E0E0, MUTED = 0xFF9A9A9A, ERROR = 0xFFFF7777, ROW = 24, RESET = 20;

    private ConfigControls() { }

    //? if >=26.1 {
    static Canvas canvas(GuiGraphicsExtractor g) {
    //?} else {
    /*static Canvas canvas(GuiGraphics g) {
    *///?}
        return Canvas.of(g, Minecraft.getInstance().font, Theme.DARK);
    }

    static Button button(Component label, int x, int y, int width, int height, Button.OnPress action) {
        return button(label, x, y, width, height, action, () -> false);
    }

    static Button button(Component label, int x, int y, int width, int height, Button.OnPress action, BooleanSupplier selected) {
        return new Flat(Button.builder(label, action).bounds(x, y, width, height), selected, null);
    }

    static Button icon(Icon icon, Component label, int x, int y, int size, Button.OnPress action) {
        return new Flat(Button.builder(label, action).bounds(x, y, size, size), () -> false, icon);
    }

    private static final class Flat extends Button {
        private final BooleanSupplier selected;
        @Nullable private final Icon icon;

        Flat(Builder builder, BooleanSupplier selected, @Nullable Icon icon) {
            super(builder);
            this.selected = selected;
            this.icon = icon;
        }

        @Override
        //? if >=26.1 {
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        //?} else {
        /*protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        *///?}
            Canvas c = canvas(g);
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean lit = selected.getAsBoolean();
            c.fill(x, y, x + w, y + h, 0xFF000000);
            c.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0x88303030 : lit ? 0xE02A2A32 : isHoveredOrFocused() ? 0xD038383E : 0xB0202026);
            if (lit) c.fill(x + 1, y + h - 1, x + w - 1, y + h, ACCENT);
            if (icon != null) {
                c.buttonIcon(icon, x, y, w, h, active ? 0xFFFFFFFF : MUTED);
                return;
            }
            int textWidth = Math.min(c.font().width(getMessage()), w - 8);
            c.scrollingText(getMessage().getString(), x + (w - textWidth) / 2, y + (h - 8) / 2, textWidth, active ? TEXT : MUTED);
        }
    }

    static final class Toggle extends Button {
        private final BooleanSupplier value;
        private boolean last;
        private float from;
        private long changed;

        Toggle(int x, int y, Component label, BooleanSupplier value, Runnable toggle) {
            super(Button.builder(label, button -> toggle.run()).bounds(x, y, 28, 14));
            this.value = value;
            last = value.getAsBoolean();
            from = last ? 1 : 0;
        }

        @Override
        //? if >=26.1 {
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        //?} else {
        /*protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        *///?}
            boolean current = value.getAsBoolean();
            long now = System.nanoTime() / 1_000_000;
            float progress = Math.min(1, (now - changed) / 140f);
            float position = from + ((last ? 1 : 0) - from) * progress;
            if (current != last) {
                from = position;
                last = current;
                changed = now;
            }
            Canvas c = canvas(g);
            int x = getX(), y = getY(), knob = x + 1 + Math.round(16 * position);
            c.fill(x, y, x + 28, y + 14, 0xFF000000);
            c.fill(x + 1, y + 1, x + 27, y + 13, !active ? 0xFF3A3A3A : current ? 0xFF3FA34D : 0xFF5A5A5A);
            c.fill(knob, y + 2, knob + 10, y + 12, !active ? 0xFF8A8A8A : isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFE6E6E6);
        }

        @Override
        public Component getMessage() {
            return Component.empty().append(super.getMessage()).append(": ")
                    .append(Component.translatable(value != null && value.getAsBoolean() ? "options.on" : "options.off"));
        }
    }
}
