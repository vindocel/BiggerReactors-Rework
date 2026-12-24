package biggerreactorsrework.multiblocks.terminal.client;

import biggerreactorsrework.client.SpriteQuad;
import biggerreactorsrework.multiblocks.terminal.TerminalRotor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/** Added 2026-12-23: collects the faces of one terminal screen, addressed in screen pixels from its top left corner. */
public final class TerminalScreen {
    /** An area of the screen and where its lit and unlit contents start in gauges.png. */
    public record Gauge(int x, int y, int width, int height, boolean horizontal, int litU, int litV, int emptyU, int emptyV) {
    }

    private static final int WIDTH = 20, HEIGHT = 14;
    private static final float LEFT = 13, TOP = 13, SCREEN_Z = 0.78f, GAUGE_Z = 0.72f, LAYER = 0.06f;

    private final Function<String, TextureAtlasSprite> sprites;
    private final List<SpriteQuad> quads = new ArrayList<>();
    private final TerminalRotor rotor;
    private final double time;

    TerminalScreen(Function<String, TextureAtlasSprite> sprites, TerminalRotor rotor, double time) {
        this.sprites = sprites;
        this.rotor = rotor;
        this.time = time;
    }

    /** Picture of the turbine rotor for this moment, at the given speed step. */
    int rotorFrame(int step) {
        return rotor.frame(time, step);
    }

    List<SpriteQuad> quads() {
        return quads;
    }

    void background(String name) {
        var sprite = sprites.apply(name);
        area(sprite, 0, 0, WIDTH, HEIGHT, 0, 0, SCREEN_Z);
        for (var face : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN})
            quads.add(new SpriteQuad(sprite, face, 3.5f, 3.25f, 0, 4.5f, 4.25f, 0.25f,
                    0, 16 / 32f, 2 / 32f, 18 / 32f));
    }

    void gauge(Gauge gauge, int lit) {
        var sprite = sprites.apply("gauges");
        int length = gauge.horizontal ? gauge.width : gauge.height, filled = Math.clamp(lit, 0, length), empty = length - filled;
        if (gauge.horizontal) {
            if (filled > 0) area(sprite, gauge.x, gauge.y, filled, gauge.height, gauge.litU, gauge.litV, GAUGE_Z);
            if (empty > 0) area(sprite, gauge.x + filled, gauge.y, empty, gauge.height, gauge.emptyU + filled, gauge.emptyV, GAUGE_Z);
        } else {
            if (empty > 0) area(sprite, gauge.x, gauge.y, gauge.width, empty, gauge.emptyU, gauge.emptyV, GAUGE_Z);
            if (filled > 0) area(sprite, gauge.x, gauge.y + empty, gauge.width, filled, gauge.litU, gauge.litV + empty, GAUGE_Z);
        }
    }

    /** Fills the whole gauge with another picture of the same size. */
    void replace(Gauge gauge, int u, int v) {
        area(sprites.apply("gauges"), gauge.x, gauge.y, gauge.width, gauge.height, u, v, GAUGE_Z);
    }

    /** Covers the lowest rows of a vertical gauge with another picture of the same size. */
    void bottom(Gauge gauge, int rows, int u, int v) {
        bottom(gauge, rows, u, v, 1);
    }

    /** Same, on its own layer in front of the gauge: layer 1 is the front one, smaller values sit between it and the gauge. */
    void bottom(Gauge gauge, int rows, int u, int v, float layer) {
        int top = gauge.height - Math.clamp(rows, 0, gauge.height);
        if (top < gauge.height)
            area(sprites.apply("gauges"), gauge.x, gauge.y + top, gauge.width, gauge.height - top, u, v + top, GAUGE_Z - LAYER * layer);
    }

    /** A picture over the whole screen, just in front of the background (transparent where it does not draw). */
    void overlay(String name) {
        area(sprites.apply(name), 0, 0, WIDTH, HEIGHT, 0, 0, SCREEN_Z - LAYER / 2);
    }

    void picture(String name, int x, int y, int width, int height, int u, int v) {
        area(sprites.apply(name), x, y, width, height, u, v, GAUGE_Z);
    }

    private void area(TextureAtlasSprite sprite, int x, int y, int width, int height, int u, int v, float z) {
        quads.add(new SpriteQuad(sprite, Direction.NORTH, LEFT - (x + width) / 2f, TOP - (y + height) / 2f, z, LEFT - x / 2f, TOP - y / 2f, z,
                u / 32f, v / 32f, (u + width) / 32f, (v + height) / 32f));
    }
}
