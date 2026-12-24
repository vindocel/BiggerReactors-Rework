package biggerreactorsrework.client.guide;

import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineLook;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideContext;
import steelframe.api.guide.GuidePalette;
import steelframe.api.paint.Canvas;
import steelframe.api.style.Style;
import steelframe.api.widget.WidgetState;

import java.util.List;

/** Colors of the reactor guide and the pieces its own pages are drawn with. */
final class GuideArt {
    static final int BODY = 0xFF343C30, HEADING = 0xFF3D641F, MUTED = 0xFF687357, TIP = 0xFF476F28, WARNING = 0xFFB0402A;
    static final int PAPER_LIGHT = 0xFFF1ECDC, PAPER_EDGE = 0xFFA7A192;
    static final GuidePalette PALETTE = new GuidePalette(0xFFD9D3BF, PAPER_LIGHT, PAPER_EDGE, 0xFF988568,
            0xFF36434B, 0xFF465259, 0xFF182229, 0xFF69767E, 0xFF182229, 0xFF959BAA, 0xFF78AC32, 0xFFDAF19C,
            BODY, HEADING, MUTED, TIP, WARNING, 0xFF9FC468, 0xFFDAF19C);
    static final int RULE = PALETTE.rule(), TINT = PALETTE.tint();
    static final int LINE = 10, GAP = 5;

    private GuideArt() { }

    static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static void button(GuideContext guide, Canvas canvas, int x, int y, int w, int h, Component label, int mx, int my,
                       boolean active, boolean enabled) {
        buttonFace(canvas, x, y, w, h, over(mx, my, x, y, w, h), active, enabled);
        guide.fittedText(canvas, label, x + 3, y + (h - 8) / 2, w - 6, enabled ? 0xFFFFFFFF : 0xFFA0A0A0, true);
    }

    static void buttonFace(Canvas canvas, int x, int y, int w, int h, boolean hovered, boolean active, boolean enabled) {
        Style before = canvas.style();
        canvas.withStyle(MachineLook.REACTOR.steelframeStyle());
        canvas.style().button(canvas, x, y, w, h, new WidgetState(hovered && enabled, false, active, false, !enabled));
        canvas.withStyle(before);
    }

    /** Wrapped text; returns its height. */
    static int paragraph(GuideContext guide, Canvas canvas, Component text, int x, int y, int width, int color) {
        var lines = guide.font().split(text, width);
        for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), x, y + i * LINE, color);
        return lines.size() * LINE;
    }

    static int paragraphHeight(GuideContext guide, Component text, int width) {
        return guide.font().split(text, width).size() * LINE;
    }

    static void fluidSlot(GuideContext guide, Canvas canvas, FluidStack fluid, int x, int y, int mx, int my) {
        guide.itemSlot(canvas, ItemStack.EMPTY, x, y, -1, -1);
        if (fluid.isEmpty()) return;
        MachineArt.fluidIcon(canvas, x + 1, y + 1, fluid);
        if (over(mx, my, x + 1, y + 1, 16, 16)) {
            canvas.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
            guide.hoverText(fluid.getHoverName());
        }
    }

    /** A 10×8 arrow drawn in pixels, so it does not depend on the font. */
    static void arrow(Canvas canvas, int x, int y) {
        canvas.fill(x, y + 3, x + 10, y + 5, HEADING);
        for (int step = 0; step < 4; step++) canvas.fill(x + 7 + step, y + step, x + 8 + step, y + 8 - step, HEADING);
    }

    static void tooltip(GuideContext guide, Canvas canvas, List<Component> lines, int mx, int my) {
        //? if >=26.1 {
        canvas.graphics().setComponentTooltipForNextFrame(guide.font(), lines, mx, my);
        //?} else {
        /*guide.screen().setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList());
        *///?}
    }

    /** Drawing at (x, y) in its own coordinates, {@code scale} times as large. */
    static void scaled(Canvas canvas, float x, float y, float scale, Runnable drawing) {
        var pose = canvas.graphics().pose();
        //? if >=26.1 {
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        drawing.run();
        pose.popMatrix();
        //?} else {
        /*pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        drawing.run();
        pose.popPose();
        *///?}
    }

    /** One line shrunk to fit, so its first digits never slide out of view. */
    static void wholeText(GuideContext guide, Canvas canvas, Component text, int x, int y, int maxWidth, int color) {
        int width = guide.font().width(text);
        float scale = width > maxWidth ? (float) maxWidth / width : 1;
        scaled(canvas, x, y + (1 - scale) * 4, scale, () -> canvas.text(text, 0, 0, color));
    }

    /** Draws over everything drawn so far, items included. */
    static void above(Canvas canvas, Runnable drawing) {
        //? if >=26.1 {
        canvas.graphics().nextStratum();
        drawing.run();
        //?} else {
        /*var pose = canvas.graphics().pose();
        pose.pushPose();
        pose.translate(0, 0, 400);
        drawing.run();
        pose.popPose();
        *///?}
    }
}
