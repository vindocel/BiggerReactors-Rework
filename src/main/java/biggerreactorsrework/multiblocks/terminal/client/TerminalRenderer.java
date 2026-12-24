package biggerreactorsrework.multiblocks.terminal.client;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.client.SpriteQuad;
import biggerreactorsrework.core.multiblock.IAssemblyStateBlock;
import biggerreactorsrework.core.util.BlockStates;
import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalRotor;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.terminal.TerminalTile;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import net.minecraft.world.phys.Vec3;

/** Added 2026-12-23: the live screen, gauges and LED of an assembled multiblock terminal, on any of its six faces. */
public final class TerminalRenderer<T extends BlockEntity & TerminalTile> implements BlockEntityRenderer<T, TerminalRenderer.State> {
//?} else if =1.21.1 {
/*import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/^* Added 2026-12-23: the live screen, gauges and LED of an assembled multiblock terminal, on any of its six faces. ^/
public final class TerminalRenderer<T extends BlockEntity & TerminalTile> implements BlockEntityRenderer<T> {
*/
//?}
    /** How far the redrawn recess faces sit in front of the model's own, and how far they reach past its front edge, in model pixels. */
    private static final float RECESS_OFFSET = 0.02f, RECESS_MARGIN = 0.04f;
    /** The opening inside the 2 px frame: the frame's own inner faces run the full width of the block. */
    private static final float OPENING_MIN = 2, OPENING_MAX = 14;

    private static final Map<BlockEntity, TerminalRotor> ROTORS = new WeakHashMap<>();

    private final String machine;
    private final BiConsumer<TerminalScreen, TerminalDisplay> layout;
    private List<SpriteQuad> recess;

    private TerminalRenderer(String machine, BiConsumer<TerminalScreen, TerminalDisplay> layout) {
        this.machine = machine;
        this.layout = layout;
    }

//? if =26.1.2 || =26.3 {
    public static <T extends BlockEntity & TerminalTile> BlockEntityRendererProvider<T, State> of(String machine, BiConsumer<TerminalScreen, TerminalDisplay> layout) {
        return context -> new TerminalRenderer<>(machine, layout);
    }

    public static final class State extends BlockEntityRenderState {
        private List<SpriteQuad> quads = List.of();
        private List<SpriteQuad> recess = List.of();
        private int recessLight;
        private Direction facing = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T tile, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, camera, breaking);
        state.quads = screen(tile, partialTick);
        state.recess = tile.getLevel() == null ? List.of() : recess();
        state.facing = tile.getBlockState().getValue(BlockStates.FACING);
        if (!state.recess.isEmpty()) state.recessLight = light(tile.getLevel(), tile.getBlockPos().relative(state.facing));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.quads.isEmpty() && state.recess.isEmpty()) return;
        var quads = state.quads;
        var recess = state.recess;
        int light = state.recessLight;
        pose.pushPose();
        orient(pose, state.facing);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), (last, vertices) -> {
            for (var quad : recess) quad.draw(last, vertices, light, OverlayTexture.NO_OVERLAY);
            for (var quad : quads) quad.drawLit(last, vertices, OverlayTexture.NO_OVERLAY);
        });
        pose.popPose();
    }

    private TextureAtlasSprite sprite(String name) {
        return FluidSprites.blockSprite(Identifier.fromNamespaceAndPath(BiggerReactors.modid, "block/" + machine + "/terminal/" + name));
    }

    private Identifier modelFile() {
        return Identifier.fromNamespaceAndPath(BiggerReactors.modid, "models/block/" + machine + "/terminal/off.json");
    }

    private static int light(Level level, BlockPos pos) {
//?} else if =1.21.1 {
/*    public static <T extends BlockEntity & TerminalTile> BlockEntityRendererProvider<T> of(String machine, BiConsumer<TerminalScreen, TerminalDisplay> layout) {
        return context -> new TerminalRenderer<>(machine, layout);
    }

    @Override
    public void render(T tile, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        var quads = screen(tile, partialTick);
        var recess = tile.getLevel() == null ? List.<SpriteQuad>of() : recess();
        if (quads.isEmpty() && recess.isEmpty()) return;
        var facing = tile.getBlockState().getValue(BlockStates.FACING);
        int light = light(tile.getLevel(), tile.getBlockPos().relative(facing));
        pose.pushPose();
        orient(pose, facing);
        var vertices = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
        for (var quad : recess) quad.draw(pose.last(), vertices, light, overlay);
        for (var quad : quads) quad.drawLit(pose.last(), vertices, overlay);
        pose.popPose();
    }

    private TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath(BiggerReactors.modid, "block/" + machine + "/terminal/" + name));
    }

    private ResourceLocation modelFile() {
        return ResourceLocation.fromNamespaceAndPath(BiggerReactors.modid, "models/block/" + machine + "/terminal/off.json");
    }

    private static int light(Level level, BlockPos pos) {
        return LevelRenderer.getLightColor(level, pos);
    }
*/
//?}
//? if =26.1.2 {
        return net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, pos);
    }
//?} else if =26.3 {
/*        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }
*/
//?}

    /**
     * Added 2026-12-23: the recess faces of the model (step from the frame to the panel, rebate of the screen, sides of the buttons)
     * face the neighbouring blocks of the wall, so the block renderer lights them from inside those blocks and they come out
     * almost black. They are drawn again just in front of the model's, with the light in front of the terminal.
     */
    private List<SpriteQuad> recess() {
        if (recess != null) return recess;
        var faces = new ArrayList<SpriteQuad>();
        try (var reader = Minecraft.getInstance().getResourceManager().getResource(modelFile()).orElseThrow().openAsReader()) {
            var body = sprite("terminal");
            for (var element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements")) {
                var box = element.getAsJsonObject();
                float[] from = vector(box.getAsJsonArray("from")), to = vector(box.getAsJsonArray("to"));
                for (var entry : box.getAsJsonObject("faces").entrySet()) {
                    var dir = Direction.byName(entry.getKey());
                    JsonObject face = entry.getValue().getAsJsonObject();
                    if (dir == null || dir == Direction.NORTH || face.has("cullface") || !"#body".equals(face.get("texture").getAsString())) continue;
                    float[] a = from.clone(), b = to.clone(), uv = vector(face.getAsJsonArray("uv"));
                    int axis = dir.getAxis().ordinal();
                    float plane = (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE ? to[axis] : from[axis]) + dir.getAxisDirection().getStep() * RECESS_OFFSET;
                    for (int i = 0; i < 2; i++) {
                        a[i] = Math.max(a[i], OPENING_MIN);
                        b[i] = Math.min(b[i], OPENING_MAX);
                    }
                    a[axis] = plane;
                    b[axis] = plane;
                    a[2] -= RECESS_MARGIN;
                    faces.add(new SpriteQuad(body, dir, a[0], a[1], a[2], b[0], b[1], b[2], uv[0] / 16, uv[1] / 16, uv[2] / 16, uv[3] / 16));
                }
            }
        } catch (Exception e) {
            BiggerReactors.LOGGER.warn("Could not read the {} terminal model", machine, e);
        }
        recess = List.copyOf(faces);
        return recess;
    }

    private static float[] vector(JsonArray values) {
        var out = new float[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = values.get(i).getAsFloat();
        return out;
    }

    private List<SpriteQuad> screen(T tile, float partialTick) {
        var display = tile.terminalDisplay();
        if (tile.getLevel() == null || display.status() == TerminalStatus.OFF || !tile.getBlockState().getValue(IAssemblyStateBlock.ASSEMBLED)) return List.of();
        var rotor = ROTORS.computeIfAbsent(tile, t -> new TerminalRotor());
        var screen = new TerminalScreen(this::sprite, rotor, tile.getLevel().getGameTime() + (double) partialTick);
        layout.accept(screen, display);
        return screen.quads();
    }

    /** Same rotations as the blockstate: the model faces north. */
    private static void orient(PoseStack pose, Direction facing) {
        float x = facing == Direction.UP ? 90 : facing == Direction.DOWN ? -90 : 0;
        float y = facing.getAxis() == Direction.Axis.Y ? 0 : 180 - facing.toYRot();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(new Matrix4f().rotationYXZ((float) Math.toRadians(y), (float) Math.toRadians(x), 0));
        pose.translate(-0.5f, -0.5f, -0.5f);
    }
}
