package biggerreactorsrework.compat.jade;

import steelframe.api.paint.Canvas;
import steelframe.api.theme.Theme;
import steelframe.api.widget.EnergyGauge;
//? if =26.1.2 || =26.3 {
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import snownee.jade.api.ui.ResizeableElement;

/**
 * A horizontal energy bar stretched over the tooltip width with its text inside: the screens' energy bar laid on its
 * side. Text longer than the bar slides from side to side.
 */
final class EnergyBarElement extends ResizeableElement {
//?} else if =1.21.1 {
/*import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import snownee.jade.api.ui.Element;

/^*
 * A horizontal energy bar stretched over the tooltip width with its text inside: the screens' energy bar laid on its
 * side. Text longer than the bar slides from side to side.
 ^/
final class EnergyBarElement extends Element {
*/
//?}
    private static final int THICKNESS = 14;
    private static final int MIN_LENGTH = 100;
    private static final int MAX_LENGTH = 140;
    private static final int TEXT_PADDING = 4;
    private static final int TEXT = 0xFFFFFFFF;

    private final double fraction;
    private final Component text;

    private EnergyBarElement(double fraction, Component text) {
        this.fraction = Mth.clamp(fraction, 0, 1);
//? if =26.1.2 || =26.3 {
        this.text = text;
        this.width = Mth.clamp(Minecraft.getInstance().font.width(text) + 2 * TEXT_PADDING, MIN_LENGTH, MAX_LENGTH);
        this.height = THICKNESS + 1;
        flexGrow(1);
    }
//?} else if =1.21.1 {
/*        this.text = text;
    }
*/
//?}

    static EnergyBarElement of(double fraction, Component text) {
        return new EnergyBarElement(fraction, text);
    }

//? if =26.1.2 || =26.3 {
    @Override
    public void setFreeSpace(int freeWidth, int freeHeight) {
        width = Math.max(width, freeWidth);
    }
//?} else if =1.21.1 {
/*    @Override
    public Vec2 getSize() {
        int width = Minecraft.getInstance().font.width(text) + 2 * TEXT_PADDING;
        return new Vec2(Mth.clamp(width, MIN_LENGTH, MAX_LENGTH), THICKNESS + 1);
    }
*/
//?}

//? if =26.1.2 || =26.3 {
    @Override
    public Component getNarration() {
        return text;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int left = getX();
        int top = getY();
        int length = Math.max(MIN_LENGTH, getWidth());
        EnergyGauge.drawHorizontal(Canvas.of(g, Minecraft.getInstance().font, Theme.LIGHT), left, top, length, fraction, false);
//?} else if =1.21.1 {
/*    @Override
    public void render(GuiGraphics g, float x, float y, float maxX, float maxY) {
        int left = (int) x;
        int top = (int) y;
        int length = Math.max((int) getSize().x, (int) maxX - left);
        EnergyGauge.drawHorizontal(Canvas.of(g, Minecraft.getInstance().font, Theme.LIGHT), left, top, length, fraction, false);
*/
//?}
        drawText(g, left + TEXT_PADDING, top + 3, left + length - TEXT_PADDING, top + THICKNESS - 2);
    }

    /** White text centered in the bar; when it does not fit it slides back and forth so all of it can be read. */
//? if =26.1.2 || =26.3 {
    private void drawText(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
//?} else if =1.21.1 {
/*    private void drawText(GuiGraphics g, int left, int top, int right, int bottom) {
*/
//?}
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        int available = right - left;
//? if =26.1.2 || =26.3 {
        if (width <= available) {
            g.text(font, text, left + (available - width) / 2, top, TEXT, true);
            return;
//?} else if =1.21.1 {
/*        if (width <= available) {
            g.drawString(font, text, left + (available - width) / 2, top, TEXT, true);
            return;
*/
//?}
        }
        int overflow = width - available;
        double seconds = Util.getMillis() / 1000.0;
        double period = Math.max(overflow * 0.5, 3.0);
        double phase = Math.sin(Math.PI / 2 * Math.cos(2 * Math.PI * seconds / period)) / 2 + 0.5;
//? if =26.1.2 || =26.3 {
        int offset = (int) Math.round(Mth.lerp(phase, 0, overflow));
        g.enableScissor(left, top - 1, right, bottom + 1);
        g.text(font, text, left - offset, top, TEXT, true);
        g.disableScissor();
    }

}
//?} else if =1.21.1 {
/*        int offset = (int) Math.round(Mth.lerp(phase, 0, overflow));
        scissor(g, left, top - 1, right, bottom + 1);
        g.drawString(font, text, left - offset, top, TEXT, true);
        g.disableScissor();
    }

    /^* The scissor works in screen pixels, so the tooltip's pose (position and scale) is applied to the area first. ^/
    private static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Matrix4f pose = g.pose().last().pose();
        Vector3f a = pose.transformPosition(x0, y0, 0, new Vector3f());
        Vector3f b = pose.transformPosition(x1, y1, 0, new Vector3f());
        g.enableScissor(Mth.floor(Math.min(a.x, b.x)), Mth.floor(Math.min(a.y, b.y)),
                Mth.ceil(Math.max(a.x, b.x)), Mth.ceil(Math.max(a.y, b.y)));
    }
}
*/
//?}
