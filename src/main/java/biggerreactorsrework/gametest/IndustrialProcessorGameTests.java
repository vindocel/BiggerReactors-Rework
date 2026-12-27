package biggerreactorsrework.gametest;

import biggerreactorsrework.BiggerReactors;
//? if =26.1.2 || =26.3 {
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.side.Transmission;
import biggerreactorsrework.machine.state.ProcessorDisplay;
import biggerreactorsrework.machine.state.ProcessorDisplay.Status;
import biggerreactorsrework.machine.tiles.IndustrialProcessorTile;
//?} else if =1.21.1 {
/*import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.state.ProcessorDisplay;
import biggerreactorsrework.machine.state.ProcessorDisplay.Status;
import biggerreactorsrework.machine.tiles.IndustrialProcessorTile;
*/
//?}
import biggerreactorsrework.items.ingots.*;
import biggerreactorsrework.fluids.*;
import biggerreactorsrework.registries.*;
import biggerreactorsrework.util.FluidTransitionTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
//? if =26.1.2 || =26.3 {
import net.neoforged.neoforge.fluids.*;
import biggerreactorsrework.core.transfer.FluidTanks.FluidAction;
import net.neoforged.neoforge.gametest.*;

/** Modified 2026-10-27: real Industrial Processor, exact input accounting and legacy coolant rejection. */
public final class IndustrialProcessorGameTests {
    private static IndustrialProcessorTile machine(GameTestHelper h) {
        return machine(h, new FluidStack(Fluids.WATER, 1000));
    }
    private static IndustrialProcessorTile machine(GameTestHelper h, FluidStack input) {
        h.setBlock(2,2,2,IndustrialProcessor.INSTANCE);
        var t=(IndustrialProcessorTile)GameTestSupport.be(h,new BlockPos(2,2,2));t.tick();
        for(int i=0;i<10;i++)t.energyFor(null).receiveEnergy(500,false);
        h.assertTrue(t.fluidFor(null).fill(input, FluidAction.EXECUTE) == input.getAmount(), "processor refused input fluid");
        return t;
    }
    @GameTest(template="empty_7x7x7")
    public static void obsidianUsesExactlyOneBlockOneHundredWaterAndTwoHundredFE(GameTestHelper h) {
        var t=machine(h);t.getItemHandler().setStackInSlot(1,new ItemStack(BlutoniumIngot.INSTANCE,64));
        t.itemHandlerFor(null).insertItem(0,new ItemStack(Items.OBSIDIAN),false);
        for(int i=0;i<200;i++)t.tick();
        h.assertTrue(t.fluidFor(null).getFluidInTank(0).getAmount()==900,"obsidian water cost not 100 mB");
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).getAmount()==100,"fluid output blocked by unrelated full item slot");
        h.assertTrue(t.energyFor(null).getEnergyStored()==4800,"energy cost not 200 FE");
        h.assertTrue(t.itemHandlerFor(null).getStackInSlot(0).isEmpty(),"obsidian item not consumed");
        h.assertTrue(t.fluidFor(null).fill(new FluidStack(LiquidObsidian.INSTANCE,100),FluidAction.EXECUTE)==0,"product can be injected from outside");
        var preview=t.fluidFor(null).drain(100,FluidAction.SIMULATE);
        h.assertTrue(preview.getAmount()==100 && t.fluidFor(null).getFluidInTank(1).getAmount()==100,"drain simulation mutated output");
        h.succeed();
    }
//?} else if =1.21.1 {
/*import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

/^* Modified 2026-10-27: real Industrial Processor, exact input accounting and legacy coolant rejection. ^/
@GameTestHolder(BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class IndustrialProcessorGameTests {
    private static IndustrialProcessorTile machine(GameTestHelper h) {
        h.setBlock(2,2,2,IndustrialProcessor.INSTANCE);
        var t=(IndustrialProcessorTile)h.getBlockEntity(new BlockPos(2,2,2));t.tick();
        for(int i=0;i<10;i++)t.energyFor(null).receiveEnergy(500,false);
        t.fluidFor(null).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);return t;
    }
*/
//?}
    @GameTest(template="empty_7x7x7")
    public static void automaticInputSkipsAnIncompatibleStack(GameTestHelper h) {
        var processor = machine(h);
        var chestPos = new BlockPos(2, 3, 2);
        h.setBlock(chestPos, Blocks.CHEST);
        var chest = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(chestPos));
        chest.setItem(0, new ItemStack(Items.OBSIDIAN));
        chest.setItem(1, new ItemStack(CyaniteIngot.INSTANCE));
        processor.getItemHandler().setStackInSlot(0, new ItemStack(CyaniteIngot.INSTANCE));
        processor.runRequest("sideBatch", 0);
        processor.runRequest("autoInput", null);

        for (int i = 0; i < 200; i++) processor.tick();

        h.assertTrue(processor.getItemHandler().getStackInSlot(1).is(BlutoniumIngot.INSTANCE),
                "the first chest slot blocked delivery of the second cyanite ingot");
        h.assertTrue(chest.getItem(0).is(Items.OBSIDIAN), "an incompatible stack moved");
        h.assertTrue(chest.getItem(1).isEmpty(), "the matching stack was not pulled");
        h.succeed();
    }

    @GameTest(template="empty_7x7x7")
    public static void perOperationCostOverridesPerTickCost(GameTestHelper h) {
        String recipeJson = """
                {"ingredient":%s,"result":{"id":"minecraft:stone","count":1},
                "fluid":"minecraft:water","ticks":2,"fluid_per_tick":%d,"fluid_per_operation":%d}
                """;
        var lava = new FluidStack(Fluids.LAVA, 100);
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,
                h.getLevel().registryAccess());
        var codec = biggerreactorsrework.machine.recipe.ReprocessingRecipe.CODEC.codec();
//? if =26.1.2 || =26.3 {
        String ingredient = "\"minecraft:obsidian\"";
//?} else if =1.21.1 {
/*        String ingredient = "{\"item\":\"minecraft:obsidian\"}";
*/
//?}
        var free = codec.parse(ops, com.google.gson.JsonParser.parseString(recipeJson.formatted(ingredient, 1, 0))).getOrThrow();
        var paid = codec.parse(ops, com.google.gson.JsonParser.parseString(recipeJson.formatted(ingredient, 0, 2))).getOrThrow();
        h.assertTrue(free.acceptsStoredFluid(lava) && free.fluidCostAt(0) == 0,
                "a zero-cost operation should accept an unrelated fluid already stored");
        h.assertTrue(!paid.acceptsStoredFluid(lava) && paid.fluidCostAt(0) == 1,
                "a paid operation should reject the wrong stored fluid");
        h.assertTrue(paid.acceptsStoredFluid(new FluidStack(Fluids.WATER, 100)), "matching fluid was rejected");
        h.succeed();
    }

    @GameTest(template="empty_7x7x7")
    public static void configuredFluidOutputPushesToAdjacentInput(GameTestHelper h) {
        var source = machine(h);
        var destinationPos = new BlockPos(3, 2, 2);
//? if =26.1.2 || =26.3 {
        h.setBlock(destinationPos, IndustrialProcessor.INSTANCE);
        var destination = (IndustrialProcessorTile) GameTestSupport.be(h, destinationPos);
        int fluidBatch = Transmission.FLUID.ordinal() * 2;
        source.runRequest("sideClearAll", null);
//?} else if =1.21.1 {
/*        h.setBlock(destinationPos, IndustrialProcessor.INSTANCE);
        var destination = (IndustrialProcessorTile) h.getBlockEntity(destinationPos);
        int fluidBatch = biggerreactorsrework.machine.side.Transmission.FLUID.ordinal() * 2;
        source.runRequest("sideClearAll", null);
*/
//?}
        source.runRequest("sideBatch", fluidBatch);
        source.runRequest("sideBatch", fluidBatch);
        destination.runRequest("sideClearAll", null);

        source.itemHandlerFor(null).insertItem(0, new ItemStack(Items.OBSIDIAN), false);
        for (int i = 0; i < 200; i++) source.tick();
        h.assertTrue(source.fluidFor(null).getFluidInTank(1).getAmount() == 100, "closed destination lost fluid");

        destination.runRequest("sideBatch", fluidBatch);
        for (int i = 0; i < 10; i++) source.tick();
        var received = destination.fluidFor(null).getFluidInTank(0);
        h.assertTrue(received.getFluid() == LiquidObsidian.INSTANCE && received.getAmount() == 100, "adjacent input did not receive the product automatically");
        h.assertTrue(source.fluidFor(null).getFluidInTank(1).isEmpty(), "accepted product remained in the output");
        h.succeed();
    }

//? if =26.1.2 || =26.3 {
    @GameTest(template="empty_7x7x7")
    // Added 2026-11-03: verify the full Frozen Obsidian process on the registered machine.
    public static void processorMakesFrozenObsidian(GameTestHelper h) {
        var t = machine(h, new FluidStack(LiquidObsidian.INSTANCE, 250));
        t.itemHandlerFor(null).insertItem(0, new ItemStack(Items.BLUE_ICE), false);
        for (int i = 0; i < 200; i++) t.tick();
        var product = t.fluidFor(null).getFluidInTank(1);
        h.assertTrue(product.getFluid() == FrozenObsidian.INSTANCE && product.getAmount() == 100, "wrong Frozen Obsidian output");
        h.assertTrue(t.fluidFor(null).getFluidInTank(0).getAmount() == 50, "wrong Liquid Obsidian consumption");
        h.assertTrue(t.itemHandlerFor(null).getStackInSlot(0).isEmpty(), "Blue Ice was not consumed");
        h.succeed();
//?} else if =1.21.1 {
/*    @GameTest(template="empty_7x7x7")
    public static void obsidianUsesExactlyOneBlockOneHundredWaterAndTwoHundredFE(GameTestHelper h) {
        var t=machine(h);t.getItemHandler().setStackInSlot(1,new ItemStack(BlutoniumIngot.INSTANCE,64));
        t.itemHandlerFor(null).insertItem(0,new ItemStack(Items.OBSIDIAN),false);
        for(int i=0;i<200;i++)t.tick();
        h.assertTrue(t.fluidFor(null).getFluidInTank(0).getAmount()==900,"obsidian water cost not 100 mB");
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).getAmount()==100,"fluid output blocked by unrelated full item slot");
        h.assertTrue(t.energyFor(null).getEnergyStored()==4800,"energy cost not 200 FE");
        h.assertTrue(t.itemHandlerFor(null).getStackInSlot(0).isEmpty(),"obsidian item not consumed");
        h.assertTrue(t.fluidFor(null).fill(new FluidStack(LiquidObsidian.INSTANCE,100),FluidAction.EXECUTE)==0,"product can be injected from outside");
        var preview=t.fluidFor(null).drain(100,FluidAction.SIMULATE);
        h.assertTrue(preview.getAmount()==100 && t.fluidFor(null).getFluidInTank(1).getAmount()==100,"drain simulation mutated output");
        h.succeed();
*/
//?}
    }
    @GameTest(template="empty_7x7x7")
    // Modified 2026-10-30: the consolidated recipe identity is the forward persistence contract.
    public static void currentCyaniteSavePreservesPaidProgress(GameTestHelper h) {
        var t=machine(h);t.itemHandlerFor(null).insertItem(0,new ItemStack(CyaniteIngot.INSTANCE,2),false);
        for(int i=0;i<40;i++)t.tick();
//? if =26.1.2 || =26.3 {
        var tag=t.saveWithFullMetadata(h.getLevel().registryAccess());
        GameTestSupport.load(t,tag,h);
        for(int i=0;i<160;i++)t.tick();
//?} else if =1.21.1 {
/*        var tag=t.saveWithFullMetadata(h.getLevel().registryAccess());
        t.loadWithComponents(tag,h.getLevel().registryAccess());
        for(int i=0;i<160;i++)t.tick();
*/
//?}
        h.assertTrue(t.itemHandlerFor(null).getStackInSlot(1).is(BlutoniumIngot.INSTANCE),"current cyanite progress or item output lost");
        h.assertTrue(t.fluidFor(null).getFluidInTank(0).getAmount()==800,"cyanite costs changed");
        h.assertTrue(t.energyFor(null).getEnergyStored()==4800,"legacy FE changed");
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).isEmpty(),"old save fabricated fluid output");h.succeed();
    }
    @GameTest(template="empty_7x7x7")
    public static void lavaAndLegacyProfilesCannotBecomeHeatedObsidian(GameTestHelper h) {
        var tank=new FluidTransitionTank(true);tank.perSideCapacity=1000;
        h.assertTrue(tank.fill(Fluids.LAVA,DataComponentPatch.EMPTY,1000,false)==0,"lava still accepted");
        h.assertTrue(tank.fill(HeatedCoolant.INSTANCE,DataComponentPatch.EMPTY,1000,false)==0,"unidentified hot coolant accepted");
        for(boolean cond:new boolean[]{false,true}) {
            var saved=new net.minecraft.nbt.CompoundTag();saved.putString("inFluid",cond?"minecraft:lava":"biggerreactorsrework:liquid_obsidian");
            saved.putString("outFluid",cond?"biggerreactorsrework:liquid_obsidian":"minecraft:lava");
            saved.putLong("inAmount",500);saved.putLong("outAmount",200);
            var restored=new FluidTransitionTank(cond);restored.perSideCapacity=1000;restored.deserializeNBT(saved);
//? if =26.1.2 || =26.3 {
            h.assertTrue(restored.hasUnresolvedProfile() && restored.activeTransition()==null,"legacy pair reinterpreted");
            h.assertTrue(restored.serializeNBT().getLongOr("outAmount", 0L)==200,"legacy volume discarded");
            h.assertTrue(restored.fill(Fluids.WATER,DataComponentPatch.EMPTY,1,false)==0,"quarantine bypassed");
//?} else if =1.21.1 {
/*            h.assertTrue(restored.hasUnresolvedProfile() && restored.activeTransition()==null,"legacy pair reinterpreted");
            h.assertTrue(restored.serializeNBT().getLong("outAmount")==200,"legacy volume discarded");
            h.assertTrue(restored.fill(Fluids.WATER,DataComponentPatch.EMPTY,1,false)==0,"quarantine bypassed");
*/
//?}
            restored.dumpTank(0);restored.dumpTank(1);
            h.assertTrue(!restored.hasUnresolvedProfile() && !restored.hasStoredContents(),"manual clearing kept invalid stock");
        }
        h.succeed();
    }
    @GameTest(template="empty_7x7x7")
    public static void fullFluidOutputDoesNotBlockCyaniteAndBlocksOnlyObsidian(GameTestHelper h) {
        var t=machine(h);
        try {
//? if =26.1.2 || =26.3 {
            var field=t.getClass().getDeclaredField("outputTank");field.setAccessible(true);
            var out=(biggerreactorsrework.core.transfer.SimpleTank)field.get(t);
            out.fill(new FluidStack(LiquidObsidian.INSTANCE,out.getCapacity()),FluidAction.EXECUTE);
//?} else if =1.21.1 {
/*            var field=t.getClass().getDeclaredField("outputTank");field.setAccessible(true);
            var out=(net.neoforged.neoforge.fluids.capability.templates.FluidTank)field.get(t);
            out.fill(new FluidStack(LiquidObsidian.INSTANCE,out.getCapacity()),FluidAction.EXECUTE);
*/
//?}
            t.itemHandlerFor(null).insertItem(0,new ItemStack(CyaniteIngot.INSTANCE,2),false);
            for(int i=0;i<200;i++)t.tick();
            h.assertTrue(t.getItemHandler().getStackInSlot(1).is(BlutoniumIngot.INSTANCE),"unrelated full fluid output blocked cyanite");
            t.itemHandlerFor(null).insertItem(0,new ItemStack(Items.OBSIDIAN),false);
            int energy=t.energyFor(null).getEnergyStored(),water=t.fluidFor(null).getFluidInTank(0).getAmount();
            for(int i=0;i<200;i++)t.tick();
            h.assertTrue(t.energyFor(null).getEnergyStored()==energy && t.fluidFor(null).getFluidInTank(0).getAmount()==water,"blocked obsidian consumed inputs");
            h.assertTrue(t.getItemHandler().getStackInSlot(0).getCount()==1,"blocked obsidian item lost");
        } catch(ReflectiveOperationException e){throw new AssertionError(e);}h.succeed();
    }
    @GameTest(template="empty_7x7x7")
    public static void switchingInputCannotReuseProgressOrProduceWithoutEnergy(GameTestHelper h) {
        var t=machine(h);t.itemHandlerFor(null).insertItem(0,new ItemStack(CyaniteIngot.INSTANCE,2),false);
        for(int i=0;i<199;i++)t.tick();
        t.getItemHandler().setStackInSlot(0,new ItemStack(Items.OBSIDIAN));t.tick();
//? if =26.1.2 || =26.3 {
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).isEmpty(),"cyanite progress reused for obsidian");
        var tag=t.saveWithFullMetadata(h.getLevel().registryAccess());tag.getCompoundOrEmpty("industrialProcessorState").putInt("energyStored",0);
        GameTestSupport.load(t,tag,h);for(int i=0;i<300;i++)t.tick();
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).isEmpty(),"no-energy processor produced fluid");h.succeed();
//?} else if =1.21.1 {
/*        h.assertTrue(t.fluidFor(null).getFluidInTank(1).isEmpty(),"cyanite progress reused for obsidian");
        var tag=t.saveWithFullMetadata(h.getLevel().registryAccess());tag.getCompound("industrialProcessorState").putInt("energyStored",0);
        t.loadWithComponents(tag,h.getLevel().registryAccess());for(int i=0;i<300;i++)t.tick();
        h.assertTrue(t.fluidFor(null).getFluidInTank(1).isEmpty(),"no-energy processor produced fluid");h.succeed();
*/
//?}
    }

    // Added 2026-12-23: the world display follows the real stocks and the reason of a stop.
    private static void settle(IndustrialProcessorTile tile) {
        for (int i = 0; i < 10; i++) tile.tick();
    }

    @GameTest(template="empty_7x7x7")
    public static void displayFollowsRecipeStocksAndStopReason(GameTestHelper h) {
        h.setBlock(2,2,2,IndustrialProcessor.INSTANCE);
//? if =26.1.2 || =26.3 {
        var t=(IndustrialProcessorTile)GameTestSupport.be(h,new BlockPos(2,2,2));
//?} else if =1.21.1 {
/*        var t=(IndustrialProcessorTile)h.getBlockEntity(new BlockPos(2,2,2));
*/
//?}
        settle(t);
        h.assertTrue(t.display().status()==Status.OFF,"unpowered machine has a lit screen");
        for(int i=0;i<10;i++)t.energyFor(null).receiveEnergy(500,false);
        settle(t);
        h.assertTrue(t.display().status()==Status.IDLE && !t.machineAudio().running(),"machine without items is not idle");
        t.getItemHandler().setStackInSlot(0,new ItemStack(CyaniteIngot.INSTANCE));settle(t);
        h.assertTrue(t.display().status()==Status.IDLE && t.display().item().equals("biggerreactorsrework:cyanite_ingot") && t.display().itemLevel()>0,
                "one cyanite ingot must stay idle and visible in the gauge");
        t.getItemHandler().setStackInSlot(0,new ItemStack(Items.OBSIDIAN,32));settle(t);
        h.assertTrue(t.display().status()==Status.NO_FLUID && t.display().missing().equals("minecraft:water"),"missing water not shown");
        t.fluidFor(null).fill(new FluidStack(Fluids.WATER,2500),FluidAction.EXECUTE);settle(t);
        h.assertTrue(t.display().status()==Status.WORKING && t.display().product().equals("biggerreactorsrework:liquid_obsidian"),"running process not shown");
        h.assertTrue(t.display().input().equals("minecraft:water") && t.display().inputLevel()>90 && t.display().inputLevel()<=100,"tank level is not the real amount");
        h.assertTrue(t.machineAudio().running(),"running machine is silent");
        boolean sameProgress=false;
        for(int i=0;i<5;i++){
            t.tick();
            sameProgress|=t.display().duration()==t.processorState.workTimeTotal
                    && Math.abs(t.display().progress(h.getLevel().getGameTime(),0)*t.display().duration()-t.processorState.workTime)<0.01f;
        }
        h.assertTrue(sameProgress,"screen arrow differs from the real progress");
        t.getItemHandler().setStackInSlot(0,new ItemStack(Items.BLUE_ICE));settle(t);
        h.assertTrue(t.display().status()==Status.NO_FLUID && t.display().missing().equals("biggerreactorsrework:liquid_obsidian"),"missing liquid obsidian not shown");
        t.getItemHandler().setStackInSlot(1,new ItemStack(BlutoniumIngot.INSTANCE,64));
        t.getItemHandler().setStackInSlot(0,new ItemStack(CyaniteIngot.INSTANCE,2));settle(t);
        h.assertTrue(t.display().status()==Status.OUTPUT_FULL && t.display().productLevel()==ProcessorDisplay.FULL,"full output not shown");
        var tag=t.getUpdateTag(h.getLevel().registryAccess());
//? if =26.1.2 || =26.3 {
        h.assertTrue(ProcessorDisplay.Tags.load(tag.getCompoundOrEmpty("display")).equals(t.display()),"client snapshot differs");
//?} else if =1.21.1 {
/*        h.assertTrue(ProcessorDisplay.Tags.load(tag.getCompound("display")).equals(t.display()),"client snapshot differs");
*/
//?}
        h.succeed();
    }

    // Added 2026-12-23: the item output slot only hands items out.
    private static int count(net.minecraft.world.entity.player.Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) total += inventory.getItem(i).getCount();
        }
        return total;
    }

    @GameTest(template="empty_7x7x7")
    public static void outputSlotOnlyHandsItemsOut(GameTestHelper h) {
        var t = machine(h);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(pos.getX(), pos.getY(), pos.getZ());
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
        var menu = new biggerreactorsrework.machine.containers.IndustrialProcessorContainer(42, t.getBlockPos(), player);
        int carried = -1;
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (slot.container == inventory && slot.getContainerSlot() == 0) carried = i;
        }
        h.assertTrue(carried >= 2, "player hotbar slot not found in the menu");
        var items = t.getItemHandler();
        var output = menu.slots.get(1);

        items.setStackInSlot(0, new ItemStack(Items.BLUE_ICE, 64));
        inventory.setItem(0, new ItemStack(Items.BLUE_ICE, 64));
        menu.quickMoveStack(player, carried);
        h.assertTrue(items.getStackInSlot(1).isEmpty(), "shift-click filled the output slot");
        h.assertTrue(items.getStackInSlot(0).getCount() == 64 && count(inventory, Items.BLUE_ICE) == 64, "shift-click lost or moved items");

        items.setStackInSlot(1, new ItemStack(Items.BLUE_ICE, 1));
        menu.quickMoveStack(player, carried);
        h.assertTrue(items.getStackInSlot(1).getCount() == 1 && count(inventory, Items.BLUE_ICE) == 64, "shift-click merged into the output slot");
        h.assertTrue(!output.mayPlace(new ItemStack(BlutoniumIngot.INSTANCE)) && !output.mayPlace(new ItemStack(Items.BLUE_ICE)),
                "the output slot accepts items");

        items.setStackInSlot(0, ItemStack.EMPTY);
        items.setStackInSlot(1, new ItemStack(BlutoniumIngot.INSTANCE, 3));
        inventory.setItem(0, ItemStack.EMPTY);
        menu.quickMoveStack(player, 1);
        h.assertTrue(items.getStackInSlot(1).isEmpty() && count(inventory, BlutoniumIngot.INSTANCE) == 3, "shift-click did not take the output");

        items.setStackInSlot(0, new ItemStack(CyaniteIngot.INSTANCE, 2));
        for (int i = 0; i < 200; i++) t.tick();
        h.assertTrue(items.getStackInSlot(1).is(BlutoniumIngot.INSTANCE), "the machine no longer fills its output slot");
        h.succeed();
    }
}
