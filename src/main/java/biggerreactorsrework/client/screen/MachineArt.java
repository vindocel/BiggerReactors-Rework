package biggerreactorsrework.client.screen;

import biggerreactorsrework.BiggerReactors;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.Steelframe;
import steelframe.api.icon.Icon;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Tab;
import steelframe.api.widget.FluidGauge;
import steelframe.api.widget.LevelGauge;
import steelframe.api.widget.WidgetState;
//? if >=26.1 {
import biggerreactorsrework.client.FluidSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
*///?}

/** Gauges and symbols that belong to the machines: 18×64 bars, the coolant flow and the fluid-filled drops. */
public final class MachineArt {
    public static final int GAUGE_WIDTH = 18, GAUGE_HEIGHT = 64;
    public static final int FLOW_HEIGHT = 26;
    /** Illustrated icons inside a tab button take three quarters of their size, which leaves room around them. */
    private static final float TAB_ICON_SCALE = 0.75F;
    static final int WHITE = 0xFFFFFFFF, SEPARATOR = 0xFF555555, SLOT_FILL = 0xFF8B8B8B, SLOT_SHADOW = 0xFF373737;
    private static final int FRAME = 3, INTERIOR = GAUGE_HEIGHT - 2 * FRAME;
    /** Amounts are drawn as shares of this, so tanks beyond an int fit in a fluid stack. */
    private static final int FULL_TANK = 1_000_000;
    private static final int FRAMES = 42, FRAME_MS = 100, TANK = 16;
    private static final float FLUID_OPACITY = 0.8F;
    /** Flat colors of the bars in the classic look. */
    private static final int FUEL_LEVEL = 0xFF7CBD3E, BLUTONIUM_LEVEL = 0xFF116DFF, WASTE_LEVEL = 0xFF2F9BC2, ROD_LEVEL = 0xFFA4B6BD, ROD_TIP = 0xFF243239;
    private static final int SPEED_LEVEL = 0xFF2C7CAF, SPEED_BEST = 0xFF70B947, SPEED_LIMIT = 0xFFBE524B;
    /** From cold to hot, at even distances. */
    private static final int[] HEAT_LEVELS = {0xFF2B8EB9, 0xFF4BAEB0, 0xFFE0BB4E, 0xFFDB8335, 0xFFD0503B};

    private static final String FUEL_SHIMMER = texture("fuel/fuel_shimmer_sheet");
    private static final String WASTE_SHIMMER = texture("fuel/waste_shimmer_sheet");
    private static final String BLUTONIUM_SHIMMER = texture("fuel/blutonium_shimmer_sheet");
    private static final String HEAT_SHIMMER = texture("heat/heat_shimmer_sheet");
    private static final String SPEED_SHIMMER = texture("speed/speed_shimmer_sheet");
    private static final String ROD_FILL = texture("control_rod/control_rod_fill");
    private static final String FLOW_EMPTY = texture("coolant_flow/coolant_flow_empty");
    private static final String FLOW_FILL = texture("coolant_flow/coolant_flow_fill");

    private MachineArt() {}

    private static String texture(String name) {
        return BiggerReactors.modid + ":textures/gui/" + name + ".png";
    }

    /** Keeps the screens and their art out of reach of recoloring mods; called while the mod is constructed. */
    public static void protect() {
        Steelframe.protectScreens(BiggerReactors.modid + ".");
        MachineIcons.load();
        Steelframe.protectTextures(FUEL_SHIMMER, BLUTONIUM_SHIMMER, WASTE_SHIMMER, HEAT_SHIMMER, SPEED_SHIMMER, ROD_FILL, FLOW_EMPTY, FLOW_FILL);
    }

    static int filledPixels(int size, double value, double capacity) {
        return value > 0 && capacity > 0 ? (int) Math.min(size, size * value / capacity) : 0;
    }

    private static double fraction(double value, double capacity) {
        return value > 0 && capacity > 0 ? Math.min(1, value / capacity) : 0;
    }

    private static void heatLevels(Canvas c, int x, int y, int width, int height) {
        for (int row = 0; row < height; row++) {
            float at = (HEAT_LEVELS.length - 1) * (height - 1 - row) / (float) (height - 1);
            int step = Math.min((int) at, HEAT_LEVELS.length - 2);
            c.fill(x, y + row, x + width, y + row + 1, mix(HEAT_LEVELS[step], HEAT_LEVELS[step + 1], at - step));
        }
    }

    private static int mix(int from, int to, float amount) {
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color |= Math.round(a + (b - a) * amount) << shift;
        }
        return color;
    }

    /** The two ranges of efficient speed in green and the limit in red, where the machine's own art has them. */
    private static void speedLevels(Canvas c, int x, int y, int width, int height) {
        c.fill(x, y, x + width, y + height, SPEED_LEVEL);
        band(c, x, y, width, height, 9, 15, SPEED_BEST);
        band(c, x, y, width, height, 35, 41, SPEED_BEST);
        band(c, x, y, width, height, 3, 6, SPEED_LIMIT);
    }

    /** Rows {@code top} to {@code bottom} of the art, at the same speeds in an interior of another height. */
    private static void band(Canvas c, int x, int y, int width, int height, int top, int bottom, int argb) {
        c.fill(x, y + Math.round((top - FRAME) * height / (float) INTERIOR), x + width,
                y + Math.round((bottom - FRAME) * height / (float) INTERIOR), argb);
    }

    /** The whole rectangle filled with the fluid, its tiles counted from the bottom. */
    private static void liquid(Canvas c, int x, int y, int width, int height, FluidStack stack) {
        c.clip(x, y, width, height, () -> {
            for (int row = y + height - TANK; row > y - TANK; row -= TANK) fluidTile(c, x, row, stack, 1);
        });
    }

    public static void separator(Canvas c, int x0, int x1, int y) {
        c.fillChrome(x0, y, x1, y + 1, SEPARATOR);
    }

    public static void heat(Canvas c, int x, int y, double heat, double capacity) {
        LevelGauge.draw(c, x, y, GAUGE_WIDTH, fraction(heat, capacity), false, true,
                (canvas, left, top, width, height) -> shimmer(canvas, HEAT_SHIMMER, left, top, width, 0, height), MachineArt::heatLevels);
    }

    public static void speed(Canvas c, int x, int y, double rpm, double maxRpm) {
        LevelGauge.draw(c, x, y, GAUGE_WIDTH, fraction(rpm, maxRpm), false, true,
                (canvas, left, top, width, height) -> shimmer(canvas, SPEED_SHIMMER, left, top, width, 0, height), MachineArt::speedLevels);
    }

    /** The fuel behind, with the rod coming down from the top as it is inserted (0 to 100). */
    public static void controlRod(Canvas c, int x, int y, double insertion, FluidStack fuel) {
        LevelGauge.draw(c, x, y, GAUGE_WIDTH, 1, true, false, (canvas, left, top, width, height) -> {
            for (int row = 0; row < height; row += TANK) fluidTile(canvas, left, top + row, fuel, FLUID_OPACITY);
            int rows = filledPixels(height, insertion, 100);
            if (rows > 0) {
                canvas.texture(ROD_FILL, left, top, width, rows, FRAME, FRAME, width, rows, GAUGE_WIDTH, GAUGE_HEIGHT,
                        canvas.theme().chrome(WHITE));
            }
        }, (canvas, left, top, width, height) -> {
            liquid(canvas, left, top, width, height, fuel);
            int tip = top + filledPixels(height, insertion, 100);
            canvas.fill(left, top, left + width, tip, ROD_LEVEL);
            if (tip > top) canvas.fill(left, tip - 1, left + width, tip, ROD_TIP);
        });
    }

    /** Waste at the bottom with the fuel stacked on it. */
    public static void fuel(Canvas c, int x, int y, double waste, double fuel, double capacity) {
        fuel(c, x, y, waste, 0, fuel, capacity);
    }

    /** Modified 2026-12-24: from the bottom, waste, blutonium and the rest of the fuel; blutonium is part of fuel. */
    public static void fuel(Canvas c, int x, int y, double waste, double blutonium, double fuel, double capacity) {
        LevelGauge.draw(c, x, y, GAUGE_WIDTH, fraction(waste + fuel, capacity), false, true, (canvas, left, top, width, height) -> {
            int wasteSplit = height - filledPixels(height, waste, capacity), blutoniumSplit = blutoniumSplit(height, waste, blutonium, fuel, capacity);
            shimmer(canvas, FUEL_SHIMMER, left, top, width, 0, blutoniumSplit);
            shimmer(canvas, BLUTONIUM_SHIMMER, left, top, width, blutoniumSplit, wasteSplit);
            shimmer(canvas, WASTE_SHIMMER, left, top, width, wasteSplit, height);
        }, (canvas, left, top, width, height) -> {
            int wasteSplit = top + height - filledPixels(height, waste, capacity), blutoniumSplit = top + blutoniumSplit(height, waste, blutonium, fuel, capacity);
            canvas.fill(left, top, left + width, blutoniumSplit, FUEL_LEVEL);
            canvas.fill(left, blutoniumSplit, left + width, wasteSplit, BLUTONIUM_LEVEL);
            canvas.fill(left, wasteSplit, left + width, top + height, WASTE_LEVEL);
        });
    }

    /** Top row of the blutonium part, counted from the top of the gauge; a little blutonium always shows one row. */
    static int blutoniumSplit(int height, double waste, double blutonium, double fuel, double capacity) {
        int wasteRows = filledPixels(height, waste, capacity), totalRows = filledPixels(height, waste + fuel, capacity);
        int rows = Math.clamp(filledPixels(height, waste + blutonium, capacity), wasteRows, Math.max(wasteRows, totalRows));
        if (blutonium > 0 && rows == wasteRows && rows < totalRows) rows++;
        return height - (blutonium > 0 ? rows : wasteRows);
    }

    public static void fluid(Canvas c, int x, int y, double stored, double capacity, FluidStack stack) {
        int amount = (int) Math.ceil(FULL_TANK * fraction(stored, capacity));
        FluidGauge.draw(c, x, y, GAUGE_WIDTH, stack.isEmpty() ? FluidStack.EMPTY : stack.copyWithAmount(amount), FULL_TANK);
    }

    /** Upward flow over a small window onto the coolant; an empty stack leaves the window empty. */
    public static void coolantFlow(Canvas c, int x, int y, double progress, FluidStack coolant) {
        int chrome = c.theme().chrome(WHITE);
        c.texture(FLOW_EMPTY, x, y, GAUGE_WIDTH, FLOW_HEIGHT, GAUGE_WIDTH, FLOW_HEIGHT, chrome);
        int rows = filledPixels(FLOW_HEIGHT, progress, 1), top = FLOW_HEIGHT - rows;
        if (rows > 0) {
            c.texture(FLOW_FILL, x, y + top, GAUGE_WIDTH, rows, 0, top, GAUGE_WIDTH, rows, GAUGE_WIDTH, FLOW_HEIGHT, chrome);
        }
        int tx = x + 1, ty = y + FLOW_HEIGHT, right = tx + TANK, panel = c.theme().panel();
        if (!coolant.isEmpty()) fluidTile(c, tx, ty, coolant, 1);
        c.fill(tx, ty, tx + 1, ty + 1, panel);
        c.fillChrome(tx + 1, ty, right - 1, ty + 1, SLOT_SHADOW);
        c.fill(right - 1, ty, right, ty + 1, panel);
        c.fillChrome(tx, ty + 1, tx + 1, ty + 2, SLOT_SHADOW);
        c.fillChrome(right - 1, ty + 1, right, ty + 2, SLOT_SHADOW);
        c.fillChrome(tx, ty + 4, tx + 1, ty + 5, WHITE);
        c.fillChrome(right - 1, ty + 4, right, ty + 5, WHITE);
        c.fill(tx, ty + 5, tx + 1, ty + 6, panel);
        c.fillChrome(tx + 1, ty + 5, right - 1, ty + 6, WHITE);
        c.fill(right - 1, ty + 5, right, ty + 6, panel);
        c.fill(tx, ty + 6, right, ty + TANK, panel);
    }

    /** A 16×16 symbol showing the fluid itself inside its outline; the mask covers the rest in the panel color. */
    public static void fluidSymbol(Canvas c, int x, int y, FluidStack stack, Icon mask, Icon outline) {
        c.fillChrome(x, y, x + 16, y + 16, SLOT_FILL);
        if (!stack.isEmpty()) fluidTile(c, x, y, stack, 1);
        c.icon(mask, x, y, c.theme().panel());
        c.icon(outline, x + 3, y, WHITE);
    }

    /** Content of a side tab: an illustrated icon centered in the button at its usual scale. */
    public static Tab.ContentPainter tabIcon(Icon icon) {
        return tabContent(icon.width(), icon.height(), (c, state) -> c.icon(icon, 0, 0, WHITE));
    }

    /** Content of a side tab drawn at the origin in {@code width}×{@code height}, then centered and scaled. */
    public static Tab.ContentPainter tabContent(int width, int height, BiConsumer<Canvas, WidgetState> drawing) {
        return (c, x, y, areaWidth, areaHeight, state) -> {
            float left = x + (areaWidth - width * TAB_ICON_SCALE) / 2, top = y + (areaHeight - height * TAB_ICON_SCALE) / 2;
            var pose = c.graphics().pose();
            //? if >=26.1 {
            pose.pushMatrix();
            pose.translate(left, top);
            pose.scale(TAB_ICON_SCALE, TAB_ICON_SCALE);
            drawing.accept(c, state);
            pose.popMatrix();
            //?} else {
            /*pose.pushPose();
            pose.translate(left, top, 0);
            pose.scale(TAB_ICON_SCALE, TAB_ICON_SCALE, 1);
            drawing.accept(c, state);
            pose.popPose();
            *///?}
        };
    }

    /** Component text kept inside {@code width}, sliding when it is wider; keeps the colors of its parts. */
    public static void scrollingText(Canvas c, Component text, int x, int y, int width, int argb) {
        if (width <= 0) return;
        int textWidth = c.font().width(text);
        if (textWidth <= width) {
            c.text(text, x, y, argb);
        } else {
            c.clip(x, y - 1, width, c.font().lineHeight + 2,
                    () -> c.text(text, x - Canvas.scrollOffset(textWidth, width), y, argb));
        }
    }

    /** Rows {@code from} to {@code to} of the current frame of a sheet, counted from the top of the interior. */
    private static void shimmer(Canvas c, String sheet, int left, int top, int width, int from, int to) {
        if (to <= from) return;
        int frame = (int) (Util.getMillis() / FRAME_MS % FRAMES) * GAUGE_HEIGHT;
        c.texture(sheet, left, top + from, width, to - from, FRAME, frame + FRAME + from, width, to - from,
                GAUGE_WIDTH, GAUGE_HEIGHT * FRAMES, WHITE);
    }

    /** The still texture of a fluid, 16×16. */
    public static void fluidIcon(Canvas c, int x, int y, FluidStack stack) {
        fluidTile(c, x, y, stack, 1);
    }

    private static void fluidTile(Canvas c, int x, int y, FluidStack stack, float opacity) {
        if (stack.getFluid() == Fluids.EMPTY) return;
        //? if >=26.1 {
        TextureAtlasSprite sprite = FluidSprites.still(stack);
        int tint = FluidSprites.tint(stack);
        int color = Math.round((tint >>> 24) * opacity) << 24 | tint & 0xFFFFFF;
        c.graphics().blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16, color);
        //?} else {
        /*IClientFluidTypeExtensions extension = IClientFluidTypeExtensions.of(stack.getFluid());
        var still = extension.getStillTexture(stack);
        if (still == null) return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
        int tint = extension.getTintColor(stack);
        if (opacity == 1) {
            // Symbols show the fluid opaque, so its color does not mix with the well under it.
            RenderSystem.disableBlend();
            c.graphics().setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
            c.graphics().blit(x, y, 0, 16, 16, sprite);
            c.graphics().setColor(1, 1, 1, 1);
            return;
        }
        c.graphics().blit(x, y, 0, 16, 16, sprite, (tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F,
                (tint & 255) / 255F, (tint >>> 24) / 255F * opacity);
        *///?}
    }
}
