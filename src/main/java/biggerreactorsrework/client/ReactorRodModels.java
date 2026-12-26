package biggerreactorsrework.client;

// Added 2026-10-28: suppress internal end plates and full-column fluid caps.
// Added 2026-12-24: fuel takes a bluer texture as the blutonium share grows (step stored on the rod tile).
// Modified 2026-12-26: ignore non-fuel-rod states (such as air during block-breaking overlay rendering).
//? if =26.1.2 || =26.3 {
import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorFuelRodTile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
//?} else if =1.21.1 {
/*import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorFuelRodTile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
*/
//?}
import net.minecraft.core.Direction;
//? if =26.1.2 || =26.3 {
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
//?} else if =1.21.1 {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
*/
//?}
import net.neoforged.bus.api.IEventBus;
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.jspecify.annotations.Nullable;
import java.util.List;
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;
import java.util.List;
*/
//?}
import static biggerreactorsrework.multiblocks.reactor.blocks.ReactorFuelRod.*;

//? if =26.1.2 || =26.3 {
public final class ReactorRodModels {
    private ReactorRodModels() {}
//?} else if =1.21.1 {
/*public final class ReactorRodModels {
    private static final ModelProperty<Integer> CAPS = new ModelProperty<>();
    private static final ModelProperty<Integer> BLUTONIUM = new ModelProperty<>();
    private ReactorRodModels() {}
*/
//?}
    public static void init(IEventBus bus) { bus.addListener(ReactorRodModels::bake); }
//? if =26.1.2 || =26.3 {
    private static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult().blockStateModels();
        for (var state : ReactorFuelRod.INSTANCE.getStateDefinition().getPossibleStates()) {
            var original = models.get(state);
            if (original != null) models.put(state, new RodModel(original));
        }
    }
    public static final class RodModel extends DelegateBlockStateModel {
        public RodModel(BlockStateModel original) { super(original); }
        @Override public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            int start = parts.size();
            super.collectParts(level, pos, state, random, parts);
            if (state == null || !state.hasProperty(FUEL_HEIGHT_PROPERTY) || !state.hasProperty(WASTE_HEIGHT_PROPERTY)) return;
            var above = level.getBlockState(pos.above());
//?} else if =1.21.1 {
/*    private static void bake(ModelEvent.ModifyBakingResult event) {
        for (var state : ReactorFuelRod.INSTANCE.getStateDefinition().getPossibleStates()) {
            var location = BlockModelShaper.stateToModelLocation(state);
            var original = event.getModels().get(location);
            if (original != null) event.getModels().put(location, new RodModel(original));
        }
    }
    private static final class RodModel extends BakedModelWrapper<BakedModel> {
        RodModel(BakedModel original) { super(original); }
        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            if (state == null || !state.hasProperty(FUEL_HEIGHT_PROPERTY) || !state.hasProperty(WASTE_HEIGHT_PROPERTY)) return super.getModelData(level, pos, state, data);
            var above = level.getBlockState(pos.above());
*/
//?}
            var below = level.getBlockState(pos.below());
            boolean a = above.is(ReactorFuelRod.INSTANCE), b = below.is(ReactorFuelRod.INSTANCE);
            int mask = ReactorRodCaps.mask(state.getValue(FUEL_HEIGHT_PROPERTY), state.getValue(WASTE_HEIGHT_PROPERTY),
                    a, a ? above.getValue(FUEL_HEIGHT_PROPERTY) : 0, a ? above.getValue(WASTE_HEIGHT_PROPERTY) : 0,
//? if =26.1.2 || =26.3 {
                    b, b ? below.getValue(FUEL_HEIGHT_PROPERTY) : 0, b ? below.getValue(WASTE_HEIGHT_PROPERTY) : 0);
            int step = state.getValue(FUEL_HEIGHT_PROPERTY) > 0 && level.getBlockEntity(pos) instanceof ReactorFuelRodTile rod ? rod.blutoniumStep : 0;
            if (mask == 0 && step == 0) return;
            for (int i = start; i < parts.size(); i++) parts.set(i, new Filtered(parts.get(i), mask, step));
        }
    }
    private record Filtered(BlockStateModelPart original, int mask, int step) implements BlockStateModelPart {
        @Override public List<BakedQuad> getQuads(@Nullable Direction side) {
            return original.getQuads(side).stream().filter(quad -> !hidden(quad, mask)).map(quad -> blutonium(quad, step)).toList();
        }
        @Override public boolean useAmbientOcclusion() { return original.useAmbientOcclusion(); }
        @Override public Material.Baked particleMaterial() { return original.particleMaterial(); }
        @Override public int materialFlags() { return original.materialFlags(); }
    }
    private static boolean hidden(BakedQuad quad, int mask) {
        var direction = quad.direction();
        if (direction != Direction.UP && direction != Direction.DOWN) return false;
        boolean up = direction == Direction.UP;
        String sprite = quad.materialInfo().sprite().contents().name().getPath();
        int flag = switch (sprite) {
            case "block/reactor/fuel_rod/end" -> up ? ReactorRodCaps.FRAME_UP : ReactorRodCaps.FRAME_DOWN;
            case "block/fluid/liquid_uranium_still" -> up ? ReactorRodCaps.FUEL_UP : ReactorRodCaps.FUEL_DOWN;
            case "block/fluid/fluid_cyanite_still" -> up ? ReactorRodCaps.WASTE_UP : ReactorRodCaps.WASTE_DOWN;
            default -> 0;
        };
        return (mask & flag) != 0;
    }
    private static BakedQuad blutonium(BakedQuad quad, int step) {
        if (step == 0) return quad;
        var old = quad.materialInfo().sprite();
        var sprite = fuelSprite(old.contents().name().getPath(), step);
        if (sprite == null) return quad;
        var info = quad.materialInfo();
//? if =26.1.2 {
        var material = new BakedQuad.MaterialInfo(sprite, info.layer(), info.itemRenderType(), info.tintIndex(), info.shade(), info.lightEmission(), info.ambientOcclusion());
//?} else if =26.3 {
/*        var material = new BakedQuad.MaterialInfo(sprite, info.layer(), info.itemRenderType(), info.itemGlintRenderType(), info.itemGlintSpecialRenderType(),
                info.tintIndex(), info.shadeDirectionOverride(), info.lightEmission(), info.ambientOcclusion());
*/
//?}
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                remap(quad.packedUV0(), old, sprite), remap(quad.packedUV1(), old, sprite), remap(quad.packedUV2(), old, sprite), remap(quad.packedUV3(), old, sprite),
                quad.direction(), material, quad.bakedNormals(), quad.bakedColors());
    }
    private static long remap(long uv, TextureAtlasSprite from, TextureAtlasSprite to) {
        float u = (UVPair.unpackU(uv) - from.getU0()) / (from.getU1() - from.getU0());
        float v = (UVPair.unpackV(uv) - from.getV0()) / (from.getV1() - from.getV0());
        return UVPair.pack(to.getU0() + u * (to.getU1() - to.getU0()), to.getV0() + v * (to.getV1() - to.getV0()));
    }
    @Nullable private static TextureAtlasSprite fuelSprite(String path, int step) {
        String kind = switch (path) {
            case "block/fluid/liquid_uranium_still" -> "still";
            case "block/fluid/liquid_uranium_flowing" -> "flowing";
            default -> null;
        };
        if (kind == null) return null;
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
                .getSprite(Identifier.fromNamespaceAndPath(BiggerReactors.modid, "block/fluid/liquid_fuel_blutonium_" + step + "_" + kind));
    }
}
//?} else if =1.21.1 {
/*                    b, b ? below.getValue(FUEL_HEIGHT_PROPERTY) : 0, b ? below.getValue(WASTE_HEIGHT_PROPERTY) : 0);
            int step = state.getValue(FUEL_HEIGHT_PROPERTY) > 0 && level.getBlockEntity(pos) instanceof ReactorFuelRodTile rod ? rod.blutoniumStep : 0;
            return super.getModelData(level, pos, state, data).derive().with(CAPS, mask).with(BLUTONIUM, step).build();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                                 ModelData data, @Nullable RenderType type) {
            var quads = super.getQuads(state, side, random, data, type);
            Integer mask = data.get(CAPS), step = data.get(BLUTONIUM);
            int m = mask == null ? 0 : mask, s = step == null ? 0 : step;
            if (m == 0 && s == 0) return quads;
            return quads.stream().filter(quad -> !hidden(quad, m)).map(quad -> blutonium(quad, s)).toList();
        }
        private static BakedQuad blutonium(BakedQuad quad, int step) {
            if (step == 0) return quad;
            var old = quad.getSprite();
            String path = old.contents().name().getPath();
            String kind = path.equals("block/fluid/liquid_uranium_still") ? "still" : path.equals("block/fluid/liquid_uranium_flowing") ? "flowing" : null;
            if (kind == null) return quad;
            var sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(ResourceLocation.fromNamespaceAndPath(BiggerReactors.modid, "block/fluid/liquid_fuel_blutonium_" + step + "_" + kind));
            int[] vertices = quad.getVertices().clone();
            int stride = vertices.length / 4;
            for (int i = 0; i < 4; i++) {
                int at = i * stride + 4;
                float u = (Float.intBitsToFloat(vertices[at]) - old.getU0()) / (old.getU1() - old.getU0());
                float v = (Float.intBitsToFloat(vertices[at + 1]) - old.getV0()) / (old.getV1() - old.getV0());
                vertices[at] = Float.floatToRawIntBits(sprite.getU0() + u * (sprite.getU1() - sprite.getU0()));
                vertices[at + 1] = Float.floatToRawIntBits(sprite.getV0() + v * (sprite.getV1() - sprite.getV0()));
            }
            return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), sprite, quad.isShade(), quad.hasAmbientOcclusion());
        }
        private static boolean hidden(BakedQuad quad, int mask) {
            var direction = quad.getDirection();
            if (direction != Direction.UP && direction != Direction.DOWN) return false;
            boolean up = direction == Direction.UP;
            String sprite = quad.getSprite().contents().name().getPath();
            int flag = switch (sprite) {
                case "block/reactor/fuel_rod/end" -> up ? ReactorRodCaps.FRAME_UP : ReactorRodCaps.FRAME_DOWN;
                case "block/fluid/liquid_uranium_still" -> up ? ReactorRodCaps.FUEL_UP : ReactorRodCaps.FUEL_DOWN;
                case "block/fluid/fluid_cyanite_still" -> up ? ReactorRodCaps.WASTE_UP : ReactorRodCaps.WASTE_DOWN;
                default -> 0;
            };
            return (mask & flag) != 0;
        }
    }
}
*/
//?}
