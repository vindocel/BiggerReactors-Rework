package biggerreactorsrework.machine.client;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.client.FluidBoxRenderer;
import biggerreactorsrework.client.SpriteQuad;
import biggerreactorsrework.core.util.FluidSurfaceMesh;
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.state.ProcessorDisplay;
import biggerreactorsrework.machine.state.ProcessorDisplay.Status;
import biggerreactorsrework.machine.tiles.IndustrialProcessorTile;
import biggerreactorsrework.multiblocks.MachineLighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
//? if =26.1.2 || =26.3 {
import biggerreactorsrework.client.FluidSprites;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Added 2026-12-23: fluids behind the tank glass and the terminal screen, gauges and LED, from the synchronized amounts. */
public final class IndustrialProcessorRenderer implements BlockEntityRenderer<IndustrialProcessorTile, IndustrialProcessorRenderer.State> {
//?} else if =1.21.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/^* Added 2026-12-23: fluids behind the tank glass and the terminal screen, gauges and LED, from the synchronized amounts. ^/
public final class IndustrialProcessorRenderer implements BlockEntityRenderer<IndustrialProcessorTile> {
*/
//?}
    private static final String LIQUID_OBSIDIAN = "biggerreactorsrework:liquid_obsidian", FROZEN_OBSIDIAN = "biggerreactorsrework:frozen_obsidian";
    /** Columns of gauges.png, two pixels wide each. */
    private static final Map<String, Integer> COLUMNS = Map.of(
            "minecraft:water", 0, LIQUID_OBSIDIAN, 1, FROZEN_OBSIDIAN, 2, "minecraft:obsidian", 3, "minecraft:blue_ice", 4,
            "biggerreactorsrework:cyanite_ingot", 5, "biggerreactorsrework:blutonium_ingot", 6);
    private static final int EMPTY = 7, MISSING_WATER = 8, MISSING_OBSIDIAN = 9, OTHER = 10;
    private static final int GAUGE_PIXELS = 10;
    private static final float TANK_BOTTOM = 3, TANK_HEIGHT = 10;
    private static final float SCREEN_Z = 1.5f, GAUGE_Z = 1.47f, GAUGE_TOP = 11;
    private static final float FLUID_GAUGE = 10.5f, ITEM_GAUGE = 9, PRODUCT_GAUGE = 4.5f;

    public IndustrialProcessorRenderer(BlockEntityRendererProvider.Context context) {
    }

//? if =26.1.2 || =26.3 {
    public static final class State extends BlockEntityRenderState {
        private final List<FluidBoxRenderer.Volume> fluids = new ArrayList<>();
        private final List<SpriteQuad> terminal = new ArrayList<>();
        private Direction facing = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(IndustrialProcessorTile tile, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, camera, breaking);
        state.facing = tile.getBlockState().getValue(IndustrialProcessor.FACING);
        state.fluids.clear();
        state.terminal.clear();
        collectFluids(tile, state.fluids);
        collectTerminal(tile, partialTick, state.terminal);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        orient(pose, state.facing);
        FluidBoxRenderer.draw(pose, collector, state.fluids, state.lightCoords, OverlayTexture.NO_OVERLAY);
        if (!state.terminal.isEmpty()) {
            int light = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(state.lightCoords), MachineLighting.TERMINAL), LightCoordsUtil.sky(state.lightCoords));
            var quads = List.copyOf(state.terminal);
            collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), (last, vertices) -> {
                for (var quad : quads) quad.draw(last, vertices, light, OverlayTexture.NO_OVERLAY);
            });
        }
        pose.popPose();
    }

    private static TextureAtlasSprite sprite(String name) {
        return FluidSprites.blockSprite(Identifier.fromNamespaceAndPath(BiggerReactors.modid, "block/industrial_processor/terminal/" + name));
    }
//?} else if =1.21.1 {
/*    @Override
    public void render(IndustrialProcessorTile tile, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var fluids = new ArrayList<FluidBoxRenderer.Volume>();
        var terminal = new ArrayList<SpriteQuad>();
        collectFluids(tile, fluids);
        collectTerminal(tile, partialTick, terminal);
        pose.pushPose();
        orient(pose, tile.getBlockState().getValue(IndustrialProcessor.FACING));
        FluidBoxRenderer.draw(pose, buffers, fluids, light, overlay);
        if (!terminal.isEmpty()) {
            int screenLight = LightTexture.pack(Math.max(LightTexture.block(light), MachineLighting.TERMINAL), LightTexture.sky(light));
            var vertices = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
            for (var quad : terminal) quad.draw(pose.last(), vertices, screenLight, overlay);
        }
        pose.popPose();
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath(BiggerReactors.modid, "block/industrial_processor/terminal/" + name));
    }
*/
//?}

    /** The model faces north, like the blockstate without rotation. */
    private static void orient(PoseStack pose, Direction facing) {
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(180 - facing.toYRot())));
        pose.translate(-0.5f, 0, -0.5f);
    }

    private static void collectFluids(IndustrialProcessorTile tile, List<FluidBoxRenderer.Volume> out) {
        var display = tile.display();
        long now = System.nanoTime();
        tank(out, display.input(), tile.shownInput.update(display.input(), display.inputLevel(), now), 13, 15.2f, Direction.WEST);
        tank(out, display.output(), tile.shownOutput.update(display.output(), display.outputLevel(), now), 0.8f, 3, Direction.EAST);
    }

    private static void tank(List<FluidBoxRenderer.Volume> out, String fluid, float level, float x0, float x1, Direction wall) {
        if (fluid.isEmpty() || level <= 0) return;
        float fill = Math.min(1, level / ProcessorDisplay.FULL);
        int hidden = FluidBoxRenderer.mask(Direction.DOWN) | FluidBoxRenderer.mask(Direction.NORTH)
                | FluidBoxRenderer.mask(Direction.SOUTH) | FluidBoxRenderer.mask(wall);
        if (fill > 0.999f) hidden |= FluidBoxRenderer.mask(Direction.UP);
        out.add(new FluidBoxRenderer.Volume(CoolantVisuals.stack(fluid, ""), new FluidSurfaceMesh.Box(x0 / 16, TANK_BOTTOM / 16, 4 / 16f,
                x1 / 16, (TANK_BOTTOM + TANK_HEIGHT * fill) / 16, 12 / 16f), hidden));
    }

    private static void collectTerminal(IndustrialProcessorTile tile, float partialTick, List<SpriteQuad> out) {
        var display = tile.display();
        var status = display.status();
        if (status == Status.OFF) return;
        var screen = sprite(switch (status) {
            case NO_FLUID -> "alert_no_fluid";
            case OUTPUT_FULL -> "alert_output_full";
            case WORKING -> working(display.product());
            default -> "idle";
        });
        out.add(new SpriteQuad(screen, Direction.NORTH, 3.5f, 5, SCREEN_Z, 12.5f, 12.5f, SCREEN_Z, 0, 0, 18 / 32f, 15 / 32f));
        if (status == Status.WORKING) {
            if (tile.getLevel() != null) arrow(out, screen, display.product(), display.progress(tile.getLevel().getGameTime(), partialTick));
            led(out, sprite("led_active"), 0, 0, 1 / 16f, 1 / 16f);
            return;
        }
        led(out, screen, 0, 16 / 32f, 1 / 32f, 17 / 32f);
        var gauges = sprite("gauges");
        if (status == Status.NO_FLUID) {
            int column = LIQUID_OBSIDIAN.equals(display.missing()) ? MISSING_OBSIDIAN : MISSING_WATER;
            gauge(out, gauges, FLUID_GAUGE, column, 0, GAUGE_PIXELS);
        } else {
            gauge(out, gauges, FLUID_GAUGE, display.input(), display.inputLevel());
        }
        gauge(out, gauges, ITEM_GAUGE, display.item(), display.itemLevel());
        gauge(out, gauges, PRODUCT_GAUGE, display.product(), display.productLevel());
    }

    private static String working(String product) {
        if (product.equals("biggerreactorsrework:blutonium_ingot")) return "active_blutonium";
        return product.equals(FROZEN_OBSIDIAN) ? "active_frozen_obsidian" : "active_liquid_obsidian";
    }

    /** The lit arrow is stored below the screen in every frame; it covers the dark one as the current process advances. */
    private static void arrow(List<SpriteQuad> out, TextureAtlasSprite screen, String product, float progress) {
        if (progress <= 0) return;
        float from = product.equals("biggerreactorsrework:blutonium_ingot") ? 9 : 5, to = from + (13 - from) * progress;
        out.add(new SpriteQuad(screen, Direction.NORTH, 12.5f - to / 2, 9.5f, GAUGE_Z, 12.5f - from / 2, 12, GAUGE_Z,
                from / 32, 16 / 32f, to / 32, 21 / 32f));
    }

    private static void led(List<SpriteQuad> out, TextureAtlasSprite sprite, float u0, float v0, float u1, float v1) {
        for (var face : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN})
            out.add(new SpriteQuad(sprite, face, 4, 3.5f, 0.5f, 5, 4.5f, 1, u0, v0, u1, v1));
    }

    private static void gauge(List<SpriteQuad> out, TextureAtlasSprite gauges, float x, String content, int level) {
        int filled = content.isEmpty() ? 0 : ProcessorDisplay.pixels(level, GAUGE_PIXELS), empty = GAUGE_PIXELS - filled;
        if (empty > 0) gauge(out, gauges, x, EMPTY, 0, empty);
        if (filled > 0) gauge(out, gauges, x, COLUMNS.getOrDefault(content, OTHER), empty, GAUGE_PIXELS);
    }

    /** Pixel rows {@code from} to {@code to} of a gauge column, counted from the top; two pixels make one model unit. */
    private static void gauge(List<SpriteQuad> out, TextureAtlasSprite gauges, float x, int column, int from, int to) {
        out.add(new SpriteQuad(gauges, Direction.NORTH, x, GAUGE_TOP - to / 2f, GAUGE_Z, x + 1, GAUGE_TOP - from / 2f, GAUGE_Z,
                column / 16f, from / 32f, (column + 1) / 16f, to / 32f));
    }
}
