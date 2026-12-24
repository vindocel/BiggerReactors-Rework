package biggerreactorsrework.client;

// Added 2026-12-24: multiblock terminals keep the smooth wall shading while they light the room.
import biggerreactorsrework.multiblocks.battery.blocks.BatteryTerminal;
import biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerTerminalBlock;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorTerminal;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineTerminal;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
//? if =26.1.2 || =26.3 {
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.jspecify.annotations.Nullable;
import java.util.List;
//?} else if =1.21.1 {
/*import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.util.TriState;
*/
//?}

/**
 * A block that emits light is normally drawn without ambient occlusion. The terminals ask for it anyway, so their faces
 * take the same smooth light and shade as the casing next to them; the live screen is drawn lit by its renderer.
 */
public final class TerminalModels {
    private TerminalModels() {}

    public static void init(IEventBus bus) { bus.addListener(TerminalModels::bake); }

    private static Block[] terminals() {
        return new Block[]{ReactorTerminal.INSTANCE, HeatExchangerTerminalBlock.INSTANCE, TurbineTerminal.INSTANCE, BatteryTerminal.INSTANCE};
    }
//? if =26.1.2 || =26.3 {

    private static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult().blockStateModels();
        for (var block : terminals())
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var original = models.get(state);
                if (original != null) models.put(state, new Shaded(original));
            }
    }

    private static final class Shaded extends DelegateBlockStateModel {
        Shaded(BlockStateModel original) { super(original); }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            int start = parts.size();
            super.collectParts(level, pos, state, random, parts);
            for (int i = start; i < parts.size(); i++) parts.set(i, new Part(parts.get(i)));
        }
    }

    private record Part(BlockStateModelPart original) implements BlockStateModelPart {
        @Override public List<BakedQuad> getQuads(@Nullable Direction side) { return original.getQuads(side); }
        @SuppressWarnings("deprecation") @Override public boolean useAmbientOcclusion() { return true; }
        @Override public TriState ambientOcclusion() { return TriState.TRUE; }
        @Override public Material.Baked particleMaterial() { return original.particleMaterial(); }
        @Override public int materialFlags() { return original.materialFlags(); }
    }
}
//?} else if =1.21.1 {
/*
    private static void bake(ModelEvent.ModifyBakingResult event) {
        for (var block : terminals())
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var location = BlockModelShaper.stateToModelLocation(state);
                var original = event.getModels().get(location);
                if (original != null) event.getModels().put(location, new Shaded(original));
            }
    }

    private static final class Shaded extends BakedModelWrapper<BakedModel> {
        Shaded(BakedModel original) { super(original); }

        @Override
        public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) { return TriState.TRUE; }
    }
}
*/
//?}
