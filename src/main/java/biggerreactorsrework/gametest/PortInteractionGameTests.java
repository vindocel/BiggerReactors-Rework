package biggerreactorsrework.gametest;

import biggerreactorsrework.core.multiblock.IAssemblyStateBlock;
import biggerreactorsrework.fluids.LiquidObsidian;
import biggerreactorsrework.fluids.Steam;
import biggerreactorsrework.multiblocks.reactor.blocks.ReactorCoolantPort;
import biggerreactorsrework.multiblocks.reactor.tiles.ReactorCoolantPortTile;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorBearing;
import biggerreactorsrework.multiblocks.turbine.blocks.TurbineRotorShaft;
import biggerreactorsrework.multiblocks.turbine.state.TurbineShaftRotationState;
import biggerreactorsrework.util.GuideStructures;
import net.minecraft.core.BlockPos;
//? if =26.1.2 || =26.3 {
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
//?} else if =1.21.1 {
/*import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
*/
//?}
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.UUID;

/** Added 2026-11-01: native placement and whole-bucket interactions, including rejection and creative conservation. */
public final class PortInteractionGameTests {
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.UUID;

/^* Added 2026-11-01: native placement and whole-bucket interactions, including rejection and creative conservation. ^/
@GameTestHolder(biggerreactorsrework.BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class PortInteractionGameTests {
*/
//?}
    private static FakePlayer player(GameTestHelper h, boolean creative) {
        var p = new FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "port_test"));
        p.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)).add(-2, 2, -2));
        return p;
    }
    private static void place(FakePlayer p, BlockPos anchor, Direction face) {
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor), face, anchor, false)));
    }
    private static void click(GameTestHelper h, FakePlayer p, BlockPos pos, Direction face, InteractionHand hand) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getItemInHand(hand), hand, hit);
    }
    @GameTest(template="empty_7x7x7")
    public static void firstShaftOrientsImmediatelyOnEveryBearingFace(GameTestHelper h) {
        var p = player(h, false);
        var bearing = h.absolutePos(new BlockPos(3,3,3));
        for (var face : Direction.values()) {
            h.getLevel().setBlockAndUpdate(bearing, TurbineRotorBearing.INSTANCE.defaultBlockState());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TurbineRotorShaft.INSTANCE, 2));
            place(p, bearing, face);
            var first = bearing.relative(face);
            var state = h.getLevel().getBlockState(first);
            h.assertTrue(state.is(TurbineRotorShaft.INSTANCE), "shaft not placed on " + face);
            h.assertTrue(state.getValue(TurbineShaftRotationState.TURBINE_SHAFT_ROTATION_STATE_ENUM_PROPERTY).ordinal() == face.getAxis().ordinal(),
                    "first shaft has wrong axis on " + face + ": " + state);
            place(p, first, face);
            h.assertTrue(h.getLevel().getBlockState(first.relative(face)).getValue(TurbineShaftRotationState.TURBINE_SHAFT_ROTATION_STATE_ENUM_PROPERTY)
                    == state.getValue(TurbineShaftRotationState.TURBINE_SHAFT_ROTATION_STATE_ENUM_PROPERTY), "second shaft changed axis on " + face);
            h.getLevel().removeBlock(first, false); h.getLevel().removeBlock(first.relative(face), false);
        }
        h.succeed();
    }
    @GameTest(template="empty_7x7x7")
    public static void sourceAndFlowingObsidianCanBeReplacedByPlacedBlocks(GameTestHelper h) {
        var p = player(h, false); var pos = h.absolutePos(new BlockPos(3,3,3));
        for (int fluidLevel : new int[]{0, 4, 12}) {
            h.getLevel().setBlockAndUpdate(pos, LiquidObsidian.INSTANCE.defaultFluidState().createLegacyBlock().setValue(LiquidBlock.LEVEL, fluidLevel));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 2));
            place(p, pos, Direction.UP);
            h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE), "obsidian blocked replacement at fluid level " + fluidLevel);
            h.assertTrue(p.getMainHandItem().getCount() == 1, "replacement did not consume exactly one block");
            h.assertTrue(h.getLevel().getFluidState(pos).isEmpty(), "replaced fluid survived inside stone");
        }
        h.succeed();
    }
    private static void reactor(GameTestHelper h, boolean creative) {
        GuideStructures.reactor(5,true).parts().forEach(h::setBlock);
        var pos = h.absolutePos(new BlockPos(4,1,2));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(pos).getValue(IAssemblyStateBlock.ASSEMBLED), "reactor not assembled"))
                .thenExecute(() -> {
                    var tile = (ReactorCoolantPortTile)h.getLevel().getBlockEntity(pos);
                    var p = player(h,creative);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==1000,"water bucket did not fill reactor exactly once");
                    h.assertTrue(p.getMainHandItem().is(creative?Items.WATER_BUCKET:Items.BUCKET),"wrong bucket remainder");
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.LAVA_BUCKET));
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==1000 && p.getMainHandItem().is(Items.LAVA_BUCKET),"rejected bucket changed stock/item");
                    h.assertTrue(h.getLevel().getFluidState(pos.east()).isEmpty(),"rejected bucket spilled into world");
                    p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.WATER_BUCKET));
                    p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    click(h,p,pos,Direction.WEST,InteractionHand.OFF_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==2000,"offhand bucket did not use the same inlet");
                }).thenSucceed();
    }
    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void survivalBucketsFillReactorAndRejectWrongFluidsWithoutSpilling(GameTestHelper h) { reactor(h,false); }
    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void creativeBucketsFillReactorWithoutConsumingTheHeldBucket(GameTestHelper h) { reactor(h,true); }

    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void bucketRequiresWholeVolumeAndPermissionAndCannotFillAnOutlet(GameTestHelper h) {
        GuideStructures.reactor(5,true).parts().forEach(h::setBlock);
        var pos=h.absolutePos(new BlockPos(4,1,2));
        h.startSequence().thenWaitUntil(()->h.assertTrue(h.getLevel().getBlockState(pos).getValue(IAssemblyStateBlock.ASSEMBLED),"reactor not assembled"))
                .thenExecute(()->{
//? if =26.1.2 || =26.3 {
                    var tile=(ReactorCoolantPortTile)h.getLevel().getBlockEntity(pos);var p=player(h,false);
                    var empty=tile.transferSnapshot();
                    long amount=tile.tankCapacity(0)-500;
                    tile.fill(net.minecraft.world.level.material.Fluids.WATER,net.minecraft.core.component.DataComponentPatch.EMPTY,amount,false);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==amount&&p.getMainHandItem().is(Items.WATER_BUCKET),"partial bucket insertion changed stock or item");
                    tile.restoreTransferSnapshot(empty);
                    p.getAbilities().mayBuild=false;
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==0,"denied player changed stock");
                    p.getAbilities().mayBuild=true;
//?} else if =1.21.1 {
/*                    var tile=(ReactorCoolantPortTile)h.getLevel().getBlockEntity(pos);var p=player(h,false);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
                    p.getAbilities().mayBuild=false;
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==0&&p.getMainHandItem().is(Items.WATER_BUCKET),"denied player changed stock");
                    h.assertTrue(h.getLevel().getFluidState(pos.east()).isEmpty(),"denied bucket spilled into world");
                    p.getAbilities().mayBuild=true;
*/
//?}
                    tile.setDirection(biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort.PortDirection.OUTLET);
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
//? if =26.1.2 || =26.3 {
                    h.assertTrue(tile.fluidAmountInTank(0)==0&&p.getMainHandItem().is(Items.WATER_BUCKET),"outlet accepted cold input");
                }).thenSucceed();
//?} else if =1.21.1 {
/*                    h.assertTrue(tile.fluidAmountInTank(0)==0&&p.getMainHandItem().is(Items.WATER_BUCKET),"outlet accepted cold input");
                    tile.setDirection(biggerreactorsrework.multiblocks.reactor.blocks.ReactorAccessPort.PortDirection.INLET);
                    long amount=tile.tankCapacity(0)-500;
                    tile.fill(net.minecraft.world.level.material.Fluids.WATER,net.minecraft.core.component.DataComponentPatch.EMPTY,amount,false);
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==amount&&p.getMainHandItem().is(Items.WATER_BUCKET),"partial bucket insertion changed stock or item");
                }).thenSucceed();
*/
//?}
    }

    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void turbineBucketsUseSteamInputAndReturnCondensedWater(GameTestHelper h) {
        GuideStructures.turbine().parts().forEach(h::setBlock);var pos=h.absolutePos(new BlockPos(2,1,0));
        h.startSequence().thenWaitUntil(()->h.assertTrue(h.getLevel().getBlockState(pos).getValue(IAssemblyStateBlock.ASSEMBLED),"turbine not assembled"))
                .thenExecute(()->{
//? if =26.1.2 || =26.3 {
                    var tile=(biggerreactorsrework.multiblocks.turbine.tiles.TurbineFluidPortTile)h.getLevel().getBlockEntity(pos);var p=player(h,false);
                    // Modified 2026-11-03: steam enters through the fluid port, since it has no bucket.
                    h.assertTrue(tile.fill(Steam.INSTANCE,net.minecraft.core.component.DataComponentPatch.EMPTY,1000,false)==1000,"steam did not fill turbine");
                    var tank=(biggerreactorsrework.util.FluidTransitionTank)tile.controller().simulation().fluidTank();
//?} else if =1.21.1 {
/*                    var tile=(biggerreactorsrework.multiblocks.turbine.tiles.TurbineFluidPortTile)h.getLevel().getBlockEntity(pos);var p=player(h,false);
                    h.assertTrue(Steam.INSTANCE.getBucket()==Items.AIR,"steam still has a bucket");
                    tile.fill(Steam.INSTANCE,net.minecraft.core.component.DataComponentPatch.EMPTY,1000,false);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                    click(h,p,pos,Direction.NORTH,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==1000&&p.getMainHandItem().is(Items.BUCKET),"a bucket collected steam");
                    var tank=(biggerreactorsrework.util.FluidTransitionTank)tile.controller().simulation().fluidTank();
*/
//?}
                    tank.absorbRF(1e9);
                    h.assertTrue(tile.fluidAmountInTank(1)==1000,"steam was not condensed for extraction");
                    tile.setDirection(biggerreactorsrework.multiblocks.turbine.blocks.TurbineFluidPort.PortDirection.OUTLET);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET,2));
                    click(h,p,pos,Direction.NORTH,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(1)==0&&p.getMainHandItem().is(Items.BUCKET)&&p.getMainHandItem().getCount()==1,"stacked bucket extraction changed the wrong item/volume");
                    h.assertTrue(p.getInventory().contains(new ItemStack(Items.WATER_BUCKET)),"filled bucket was not returned to inventory");
                }).thenSucceed();
    }

    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void exchangerBucketsRespectBothCircuits(GameTestHelper h) {
        GuideStructures.exchanger().parts().forEach(h::setBlock);var first=h.absolutePos(new BlockPos(0,1,1));
        h.startSequence().thenWaitUntil(()->h.assertTrue(h.getLevel().getBlockState(first).getValue(IAssemblyStateBlock.ASSEMBLED),"exchanger not assembled"))
                .thenExecute(()->{
                    var p=player(h,false);
                    for(var relative:java.util.List.of(new BlockPos(0,1,1),new BlockPos(0,1,2))){
                        var pos=h.absolutePos(relative);var tile=(biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile)h.getLevel().getBlockEntity(pos);
                        tile.setInletOtherOutlet(true);
//? if =26.1.2 || =26.3 {
                        if(tile.isCondenser()){
                            h.assertTrue(tile.fill(Steam.INSTANCE,net.minecraft.core.component.DataComponentPatch.EMPTY,1000,false)==1000,"steam did not fill primary circuit");
                            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                        }else{
//?} else if =1.21.1 {
/*                        if(tile.isCondenser()){
                            tile.fill(Steam.INSTANCE,net.minecraft.core.component.DataComponentPatch.EMPTY,1000,false);
                            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                            click(h,p,pos,Direction.WEST,InteractionHand.MAIN_HAND);
                            h.assertTrue(tile.fluidAmountInTank(0)==1000&&tile.fluidTypeInTank(0)==Steam.INSTANCE,"a bucket collected primary steam");
                        }else{
*/
//?}
                            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
                            click(h,p,pos,Direction.WEST,InteractionHand.MAIN_HAND);
                            h.assertTrue(tile.fluidAmountInTank(0)==1000,"water bucket did not fill secondary circuit");
                        }
                        h.assertTrue(p.getMainHandItem().is(Items.BUCKET),"exchanger did not return empty bucket");
                    }
                }).thenSucceed();
    }

    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void liquidObsidianBucketFillsReactorWithoutPlacingWorldFluid(GameTestHelper h) {
        GuideStructures.reactor(5,true).parts().forEach(h::setBlock);var pos=h.absolutePos(new BlockPos(4,1,2));
        h.startSequence().thenWaitUntil(()->h.assertTrue(h.getLevel().getBlockState(pos).getValue(IAssemblyStateBlock.ASSEMBLED),"reactor not assembled"))
                .thenExecute(()->{
                    var tile=(ReactorCoolantPortTile)h.getLevel().getBlockEntity(pos);var p=player(h,false);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(LiquidObsidian.INSTANCE.getBucket()));
                    click(h,p,pos,Direction.EAST,InteractionHand.MAIN_HAND);
                    h.assertTrue(tile.fluidAmountInTank(0)==1000&&tile.fluidTypeInTank(0)==LiquidObsidian.INSTANCE,"obsidian bucket did not fill reactor");
                    h.assertTrue(p.getMainHandItem().is(Items.BUCKET)&&h.getLevel().getFluidState(pos.east()).isEmpty(),"obsidian bucket spilled or did not return its container");
                }).thenSucceed();
    }

    @GameTest(template="empty_7x7x7")
    public static void unassembledFluidPortsRefuseBucketsWithoutSpilling(GameTestHelper h) {
        var p=player(h,false);int x=1;
        for(var block:java.util.List.of(ReactorCoolantPort.INSTANCE,biggerreactorsrework.multiblocks.turbine.blocks.TurbineFluidPort.INSTANCE,
                biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock.INSTANCE)){
            var relative=new BlockPos(x++,2,2);h.setBlock(relative,block);var pos=h.absolutePos(relative);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
            click(h,p,pos,Direction.UP,InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().is(Items.WATER_BUCKET)&&h.getLevel().getFluidState(pos.above()).isEmpty(),"unassembled port consumed or spilled bucket");
        }
        h.succeed();
    }

    @GameTest(template="empty_7x7x7",timeoutTicks=120)
    public static void bucketsCollectHeatedCoolantWithItsIdentity(GameTestHelper h) {
        GuideStructures.exchanger().parts().forEach(h::setBlock);var first=h.absolutePos(new BlockPos(0,1,1));
        h.startSequence().thenWaitUntil(()->h.assertTrue(h.getLevel().getBlockState(first).getValue(IAssemblyStateBlock.ASSEMBLED),"exchanger not assembled"))
                .thenExecute(()->{
                    // Use the actual evaporator output: generic heated fluid needs its profile components.
                    var hot=java.util.stream.Stream.of(new BlockPos(0,1,1),new BlockPos(0,1,2))
                            .map(pos->(biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile)h.getLevel().getBlockEntity(h.absolutePos(pos)))
                            .filter(tile->!tile.isCondenser()).findFirst().orElseThrow();
                        var hotTank=hot.controller().evaporatorTank;
                        hotTank.fill(LiquidObsidian.INSTANCE,net.minecraft.core.component.DataComponentPatch.EMPTY,1000,false);
                        hotTank.absorbRF(-1e9);hot.setInletOtherOutlet(false);
                        var p=player(h,false);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                        long before=hotTank.fluidAmountInTank(1);
//? if =26.1.2 || =26.3 {
                        h.assertTrue(before==1000&&!hotTank.fluidComponentsInTank(1).isEmpty(),"test did not prepare identified generic hot output");
                        click(h,p,hot.getBlockPos(),Direction.WEST,InteractionHand.MAIN_HAND);
                        var expected=biggerreactorsrework.registries.CoolantComponents.fingerprint(
                                biggerreactorsrework.registries.FluidTransitionRegistry.liquidTransition(LiquidObsidian.INSTANCE));
                        h.assertTrue(hotTank.fluidAmountInTank(1)==0 && expected.equals(
                                biggerreactorsrework.fluids.HeatedCoolantBucket.origin(p.getMainHandItem())),"filled bucket lost heated identity");
                }).thenSucceed();
//?} else if =1.21.1 {
/*                        h.assertTrue(before==1000&&!hotTank.fluidComponentsInTank(1).isEmpty(),"test did not prepare identified generic hot output");
                        var origin=biggerreactorsrework.registries.CoolantComponents.origin(hotTank.fluidComponentsInTank(1));
                        click(h,p,hot.getBlockPos(),Direction.WEST,InteractionHand.MAIN_HAND);
                        var held=p.getMainHandItem();
                        h.assertTrue(hotTank.fluidAmountInTank(1)==0&&held.is(biggerreactorsrework.fluids.HeatedCoolant.INSTANCE.getBucket()),"bucket did not collect heated coolant");
                        h.assertTrue(origin.equals(held.get(biggerreactorsrework.registries.CoolantComponents.ORIGIN.get())),"bucket lost heated identity");
                }).thenSucceed();
*/
//?}
    }

    // Added 2026-12-23: the Industrial Processor side walls fill and empty their own tank with a container in hand.
    private static void setTank(Object tile, String field, net.neoforged.neoforge.fluids.FluidStack stack) {
        try {
            var f = biggerreactorsrework.machine.tiles.IndustrialProcessorTile.class.getDeclaredField(field);
            f.setAccessible(true);
            Object tank = f.get(tile);
            tank.getClass().getMethod("setFluid", net.neoforged.neoforge.fluids.FluidStack.class).invoke(tank, stack);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static int count(FakePlayer p, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(item)) total += p.getInventory().getItem(i).getCount();
        }
        return total;
    }

    private static void processorWalls(GameTestHelper h, boolean creative) {
        var water = Items.WATER_BUCKET;
        var liquid = LiquidObsidian.INSTANCE.getBucket();
        var frozen = biggerreactorsrework.fluids.FrozenObsidian.INSTANCE.getBucket();
        int x = 0;
        for (var facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            var relative = new BlockPos(1 + 2 * x++, 2, 3);
            h.setBlock(relative, biggerreactorsrework.machine.blocks.IndustrialProcessor.INSTANCE.defaultBlockState()
                    .setValue(biggerreactorsrework.machine.blocks.IndustrialProcessor.FACING, facing));
            var pos = h.absolutePos(relative);
            var tile = (biggerreactorsrework.machine.tiles.IndustrialProcessorTile) h.getLevel().getBlockEntity(pos);
            tile.tick();
            var tanks = tile.fluidFor(null);
            Direction left = facing.getClockWise(), right = facing.getCounterClockWise();
            var p = player(h, creative);
            String where = " facing " + facing;
            java.util.function.IntSupplier input = () -> tanks.getFluidInTank(0).getAmount(), output = () -> tanks.getFluidInTank(1).getAmount();
            Runnable dry = () -> {
                for (var side : Direction.values()) h.assertTrue(h.getLevel().getFluidState(pos.relative(side)).isEmpty(), "fluid spilled into the world" + where);
            };

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(water));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 1000 && tanks.getFluidInTank(0).getFluid() == net.minecraft.world.level.material.Fluids.WATER,
                    "water bucket did not fill the input tank" + where);
            h.assertTrue(p.getMainHandItem().is(creative ? water : Items.BUCKET), "wrong item after filling" + where);
            if (creative) { dry.run(); continue; }

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(liquid));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 1000 && p.getMainHandItem().is(liquid), "a different fluid mixed into the input tank" + where);

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 0 && p.getMainHandItem().is(water), "empty bucket did not take the input water" + where);

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(liquid));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 1000 && tanks.getFluidInTank(0).getFluid() == LiquidObsidian.INSTANCE
                    && p.getMainHandItem().is(Items.BUCKET), "liquid obsidian bucket did not fill the input tank" + where);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 0 && p.getMainHandItem().is(liquid), "empty bucket did not take the liquid obsidian" + where);

            int capacity = tanks.getTankCapacity(0);
            setTank(tile, "fluidTank", new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, capacity - 500));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(water));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == capacity - 500 && p.getMainHandItem().is(water), "a bucket went into a tank without room" + where);
            setTank(tile, "fluidTank", new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            click(h, p, pos, left, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 500 && p.getMainHandItem().is(Items.BUCKET) && p.getMainHandItem().getCount() == 1,
                    "a bucket was filled from less than 1000 mB" + where);

            setTank(tile, "outputTank", new net.neoforged.neoforge.fluids.FluidStack(biggerreactorsrework.fluids.FrozenObsidian.INSTANCE, 1500));
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 3));
            click(h, p, pos, right, InteractionHand.MAIN_HAND);
            h.assertTrue(output.getAsInt() == 500 && count(p, Items.BUCKET) == 2 && count(p, frozen) == 1,
                    "a stack of buckets did not take exactly one bucket of product" + where);
            click(h, p, pos, right, InteractionHand.MAIN_HAND);
            h.assertTrue(output.getAsInt() == 500 && count(p, Items.BUCKET) == 2 && count(p, frozen) == 1, "a bucket was filled from 500 mB of product" + where);

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(water));
            click(h, p, pos, right, InteractionHand.MAIN_HAND);
            h.assertTrue(output.getAsInt() == 500 && p.getMainHandItem().is(water), "a full bucket went into the output tank" + where);

            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            click(h, p, pos, facing, InteractionHand.MAIN_HAND);
            click(h, p, pos, Direction.UP, InteractionHand.MAIN_HAND);
            h.assertTrue(input.getAsInt() == 500 && output.getAsInt() == 500 && p.getMainHandItem().is(Items.BUCKET),
                    "an empty bucket emptied a tank through the front or top" + where);

            tile.runRequest("sideClearAll", null);
            setTank(tile, "fluidTank", net.neoforged.neoforge.fluids.FluidStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(water));
            click(h, p, pos, left, InteractionHand.OFF_HAND);
            h.assertTrue(input.getAsInt() == 1000 && p.getOffhandItem().is(Items.BUCKET), "the wall depends on the side routes or ignores the off hand" + where);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            h.assertTrue(tile.fluidFor(left) == null, "a disabled side exposes the tank to pipes" + where);
            dry.run();
        }
        h.succeed();
    }

    @GameTest(template="empty_7x7x7")
    public static void processorSideWallsFillAndEmptyTheirTanks(GameTestHelper h) { processorWalls(h, false); }

    @GameTest(template="empty_7x7x7")
    public static void processorSideWallsKeepCreativeBuckets(GameTestHelper h) { processorWalls(h, true); }

    /** Added 2026-12-24: a water bucket on the other faces is only emptied when the input tank takes all of its water. */
    @GameTest(template="empty_7x7x7")
    public static void processorFrontKeepsWaterTheTankRefuses(GameTestHelper h) {
        var relative = new BlockPos(3, 2, 3);
        h.setBlock(relative, biggerreactorsrework.machine.blocks.IndustrialProcessor.INSTANCE.defaultBlockState()
                .setValue(biggerreactorsrework.machine.blocks.IndustrialProcessor.FACING, Direction.NORTH));
        var pos = h.absolutePos(relative);
        var tile = (biggerreactorsrework.machine.tiles.IndustrialProcessorTile) h.getLevel().getBlockEntity(pos);
        tile.tick();
        var tanks = tile.fluidFor(null);
        var p = player(h, false);
        setTank(tile, "fluidTank", new net.neoforged.neoforge.fluids.FluidStack(LiquidObsidian.INSTANCE, 500));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        click(h, p, pos, Direction.NORTH, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.WATER_BUCKET), "the water bucket was emptied into a tank holding another fluid");
        h.assertTrue(tanks.getFluidInTank(0).getFluid() == LiquidObsidian.INSTANCE && tanks.getFluidInTank(0).getAmount() == 500, "the input tank changed");
        setTank(tile, "fluidTank", net.neoforged.neoforge.fluids.FluidStack.EMPTY);
        click(h, p, pos, Direction.NORTH, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.BUCKET) && tanks.getFluidInTank(0).getAmount() == 1000
                && tanks.getFluidInTank(0).getFluid() == net.minecraft.world.level.material.Fluids.WATER, "the water bucket did not fill an empty input tank");
        h.succeed();
    }
}
