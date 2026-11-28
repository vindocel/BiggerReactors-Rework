package biggerreactorsrework.gametest;

// Modified 2026-10-30: validate command boundaries, persisted state and invalidated neighbor capabilities.

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.Config;
import biggerreactorsrework.core.capability.NeighborCapability;
import biggerreactorsrework.core.client.gui.GuiSync;
import biggerreactorsrework.core.config.ConfigManager;
import biggerreactorsrework.core.serialization.DataCompound;
import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.tiles.IndustrialProcessorTile;
import biggerreactorsrework.machine.side.*;
import biggerreactorsrework.multiblocks.reactor.blocks.*;
import biggerreactorsrework.multiblocks.reactor.tiles.*;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorAccessPortContainer;
import biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank;
import biggerreactorsrework.multiblocks.turbine.simulation.modern.ModernTurbineSimulation;
import biggerreactorsrework.util.FluidTransitionTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
//? if =26.1.2 || =26.3 {
import java.util.List;

public final class StabilizationGameTests {
//?} else if =1.21.1 {
/*import java.util.List;

@GameTestHolder(BiggerReactors.modid)
@PrefixGameTestTemplate(false)
public final class StabilizationGameTests {
*/
//?}
    @GameTest(template = "empty_7x7x7")
    public static void markingMachineDataDirtyDoesNotLoadRemoteChunks(GameTestHelper h) {
        var pos=h.absolutePos(BlockPos.ZERO).offset(32768,0,32768);
        var chunks=h.getLevel().getChunkSource();
        h.assertTrue(chunks.getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null,"chosen remote chunk is already loaded");
        var bounds=new org.joml.Vector3i(pos.getX(),pos.getY(),pos.getZ());
        biggerreactorsrework.core.util.Util.markRangeDirty(h.getLevel(),bounds,bounds);
        h.assertTrue(chunks.getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null,"dirty marking loaded an unrelated chunk");
        h.succeed();
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 140)
    public static void reactorAccessPortPushesOnlyItsSelectedOutput(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++) {
            if (x == 1 || x == 3 || y == 1 || y == 3 || z == 1 || z == 3) h.setBlock(x, y, z, ReactorCasing.INSTANCE);
        }
        h.setBlock(2, 2, 2, ReactorFuelRod.INSTANCE);
        h.setBlock(2, 3, 2, ReactorControlRod.INSTANCE);
        h.setBlock(1, 2, 2, ReactorTerminal.INSTANCE);
        var portPos = new BlockPos(3, 2, 2);
        h.setBlock(portPos, ReactorAccessPort.INSTANCE);
        h.setBlock(portPos.east(), Blocks.CHEST);
//? if =26.1.2 || =26.3 {
        h.startSequence().thenWaitUntil(() -> {
            var port = (ReactorAccessPortTile) GameTestSupport.be(h, portPos);
            h.assertTrue(port.nullableController() != null && port.controller().simulation() != null, "reactor not assembled");
        }).thenExecute(() -> {
            var port = (ReactorAccessPortTile) GameTestSupport.be(h, portPos);
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) GameTestSupport.be(h, portPos.east());
            var tank = port.controller().simulation().fuelTank();
            long ingot = biggerreactorsrework.Config.CONFIG.Reactor.FuelMBPerIngot;
            tank.restoreStored(2 * ingot, 2 * ingot);
            port.controller().tick();
//?} else if =1.21.1 {
/*        h.startSequence().thenWaitUntil(() -> {
            var port = (ReactorAccessPortTile) h.getBlockEntity(portPos);
            h.assertTrue(port.nullableController() != null && port.controller().simulation() != null, "reactor not assembled");
        }).thenExecute(() -> {
            var port = (ReactorAccessPortTile) h.getBlockEntity(portPos);
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) h.getBlockEntity(portPos.east());
            var tank = port.controller().simulation().fuelTank();
            long ingot = biggerreactorsrework.Config.CONFIG.Reactor.FuelMBPerIngot;
            tank.insertFuel(2 * ingot, false);
            tank.insertWaste(2 * ingot, false);
            port.controller().tick();
*/
//?}
            h.assertTrue(chest.isEmpty(), "inlet ejected stock");
//? if =26.1.2 || =26.3 {
            var saved = port.saveWithFullMetadata(h.getLevel().registryAccess());
            var legacy = saved.getCompoundOrEmpty("local");
            legacy.putString("direction", "OUTLET");
            legacy.putBoolean("fuelMode", true);
            GameTestSupport.load(port, saved, h);
            h.assertTrue(port.isInlet() && port.getState().recoverFuel, "legacy fuel outlet did not migrate to a recovering inlet");
//?} else if =1.21.1 {
/*            var saved = port.saveWithFullMetadata(h.getLevel().registryAccess());
            var legacy = saved.getCompound("local");
            legacy.putString("direction", "OUTLET");
            legacy.putBoolean("fuelMode", true);
            port.loadWithComponents(saved, h.getLevel().registryAccess());
            h.assertTrue(port.isInlet() && port.getState().recoverFuel, "legacy fuel outlet did not migrate to a recovering inlet");
*/
//?}
            h.assertTrue(port.insertItem(ReactorAccessPortTile.FUEL_INSERT_SLOT, new net.minecraft.world.item.ItemStack(biggerreactorsrework.items.ingots.UraniumIngot.INSTANCE), false).getCount() == 1,
                    "recovering inlet accepted fuel");
            port.controller().ejectWaste();
            h.assertTrue(chest.isEmpty(), "waste command used the fuel outlet");
            port.controller().tick();
            h.assertTrue(chest.getItem(0).is(biggerreactorsrework.items.ingots.UraniumIngot.INSTANCE)
                    && chest.getItem(0).getCount() == 2 && tank.fuel() == 0 && tank.waste() == 2 * ingot, "fuel outlet sent the wrong stock");
            port.runRequest("setDirection", 1);
            port.runRequest("recoverFuel", true);
            h.assertFalse(port.getState().recoverFuel, "cyanite outlet accepted fuel recovery");
            port.controller().tick();
            h.assertTrue(tank.waste() == 2 * ingot && chest.getItem(1).isEmpty(), "outlet pushed with auto extract off");
            port.runRequest("autoExtract", true);
            var cyanite = biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE;
            chest.setItem(1, new net.minecraft.world.item.ItemStack(cyanite, 63));
            for (int slot = 2; slot < chest.getContainerSize(); slot++) {
                chest.setItem(slot, new net.minecraft.world.item.ItemStack(Blocks.COBBLESTONE, 64));
            }
            port.controller().tick();
            h.assertTrue(chest.getItem(1).getCount() == 64 && tank.waste() == ingot, "outlet lost waste when the chest filled");
            chest.setItem(1, net.minecraft.world.item.ItemStack.EMPTY);
            port.controller().tick();
            h.assertTrue(chest.getItem(1).is(biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE)
                    && chest.getItem(1).getCount() == 1 && tank.waste() == 0, "cyanite outlet did not send waste");

            port.runRequest("setDirection", 0);
            port.controller().tick();
            h.assertTrue(tank.fuel() == 0 && chest.getItem(0).getCount() == 2, "inlet pulled with auto input off");
            tank.insertFuel(tank.capacity() - ingot, false);
            port.runRequest("autoInput", true);
            port.controller().tick();
            h.assertTrue(tank.fuel() == tank.capacity() && chest.getItem(0).getCount() == 1, "inlet pulled more fuel than fits");
            tank.extractFuel(ingot, false);
            port.controller().tick();
            h.assertTrue(tank.fuel() == tank.capacity() && chest.getItem(0).isEmpty(), "inlet did not pull valid fuel");
            tank.extractFuel(ingot, false);
            port.controller().tick();
            h.assertTrue(tank.fuel() == tank.capacity() - ingot && chest.getItem(1).is(cyanite)
                    && chest.getItem(2).getCount() == 64, "inlet removed non-fuel items");

            verifyCyaniteRecycling(h, portPos.east(), port, ingot);
        }).thenSucceed();
    }

    // Added 2026-11-28: check the sided reactor-to-processor handoff, blocked output and exact recipe throughput.
    private static void verifyCyaniteRecycling(GameTestHelper h, BlockPos processorPos,
                                               ReactorAccessPortTile port, long ingot) {
        h.setBlock(processorPos, IndustrialProcessor.INSTANCE);
        var processor = (IndustrialProcessorTile) h.getLevel().getBlockEntity(h.absolutePos(processorPos));
        processor.tick();
        processor.runRequest("sideClearAll", null);
        var tank = port.controller().simulation().fuelTank();
        tank.extractFuel(Long.MAX_VALUE, false);
        long fractionalIngot = ingot / 2;
        tank.insertWaste(2 * ingot + fractionalIngot, false);
        port.runRequest("setDirection", 1);
        h.assertTrue(port.getState().autoExtract, "reselecting the outlet lost its automation setting");

        port.pushAutomaticOutput();
        h.assertTrue(tank.waste() == 2 * ingot + fractionalIngot && processor.getItemHandler().getStackInSlot(0).isEmpty(),
                "a closed input consumed cyanite");
        processor.runRequest("sideBatch", Transmission.ITEM.ordinal() * 2);
        port.pushAutomaticOutput();
        ItemStack delivered = processor.getItemHandler().getStackInSlot(0);
        h.assertTrue(delivered.is(biggerreactorsrework.items.ingots.CyaniteIngot.INSTANCE)
                && delivered.getCount() == 2 && tank.waste() == fractionalIngot,
                "one port cycle must send two whole ingots directly and retain the fraction");

        processor.energyFor(null).receiveEnergy(400, false);
        var water = new FluidStack(Fluids.WATER, 400);
//? if =26.1.2 || =26.3 {
        processor.fluidFor(null).fill(water, biggerreactorsrework.core.transfer.FluidTanks.FluidAction.EXECUTE);
//?} else if =1.21.1 {
/*        processor.fluidFor(null).fill(water, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
*/
//?}
        for (int tick = 0; tick < 199; tick++) processor.tick();
        h.assertTrue(processor.getItemHandler().getStackInSlot(1).isEmpty(), "recycling finished before 200 ticks");
        processor.tick();
        ItemStack product = processor.getItemHandler().getStackInSlot(1);
        h.assertTrue(processor.getItemHandler().getStackInSlot(0).isEmpty()
                && product.is(biggerreactorsrework.items.ingots.BlutoniumIngot.INSTANCE) && product.getCount() == 1,
                "the transferred cyanite did not recycle into one blutonium ingot in 200 ticks");
        h.assertTrue(processor.fluidFor(null).getFluidInTank(0).getAmount() == 200
                && processor.energyFor(null).getEnergyStored() == 200, "recycling did not consume 200 mB and 200 FE");
    }

    @GameTest(template = "empty_7x7x7", timeoutTicks = 140)
    public static void menuDispatchRejectsMalformedPortCommandsAndStaleOrigins(GameTestHelper h) {
        for (int x=1;x<=3;x++) for (int y=1;y<=3;y++) for (int z=1;z<=3;z++)
            if (x==1 || x==3 || y==1 || y==3 || z==1 || z==3) h.setBlock(x,y,z,ReactorCasing.INSTANCE);
        h.setBlock(2,2,2,ReactorFuelRod.INSTANCE);
        h.setBlock(2,3,2,ReactorControlRod.INSTANCE);
        h.setBlock(1,2,2,ReactorTerminal.INSTANCE);
        h.setBlock(3,2,2,ReactorAccessPort.INSTANCE);
//? if =26.1.2 || =26.3 {
        h.startSequence().thenWaitUntil(() -> {
            var tile=(ReactorAccessPortTile)GameTestSupport.be(h,new BlockPos(3,2,2));
            h.assertTrue(tile.nullableController()!=null && tile.controller().simulation()!=null,"reactor not assembled");
//?} else if =1.21.1 {
/*        h.startSequence().thenWaitUntil(() -> {
            var tile=(ReactorAccessPortTile)h.getBlockEntity(new BlockPos(3,2,2));
            h.assertTrue(tile.nullableController()!=null && tile.controller().simulation()!=null,"reactor not assembled");
*/
//?}
        }).thenExecute(() -> {
            var pos=h.absolutePos(new BlockPos(3,2,2));
            var tile=(ReactorAccessPortTile)h.getLevel().getBlockEntity(pos);
            var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"port_audit"));
            player.setPos(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5);
            var previous=player.containerMenu;
            try {
                player.containerMenu=new ReactorAccessPortContainer(73,pos,player);
                for (Object invalid : new Object[]{"bad",1L,List.of(1),-1,2}) {
                    request(player,tile,"setDirection",invalid,73,pos);
                    request(player,tile,"recoverFuel",invalid,73,pos);
                }
                request(player,tile,"setDirection",null,73,pos);
                h.assertTrue(tile.isInlet(),"malformed command changed port direction");
                request(player,tile,"setDirection",1,74,pos);
                request(player,tile,"setDirection",1,73,pos.above());
                h.assertTrue(tile.isInlet(),"stale menu or position reached the tile");
                request(player,tile,"setDirection",1,73,pos);
                h.assertFalse(tile.isInlet(),"valid command did not reach the tile");
                player.setPos(pos.getX()+100,pos.getY(),pos.getZ());
                request(player,tile,"setDirection",0,73,pos);
                h.assertFalse(tile.isInlet(),"out-of-range command reached the tile");
            } finally { player.containerMenu=previous; }
        }).thenSucceed();
    }

    private static void request(net.minecraft.server.level.ServerPlayer player, ReactorAccessPortTile tile,
                                String name,Object value,int menu,BlockPos pos) {
        var packet=new DataCompound();packet.put("request",name);packet.put("data",value);
        packet.put("menu",menu);packet.put("position",pos.asLong());
        GuiSync.handleServerRequest(new DataCompound(packet.toROBN()),player);
    }

    @GameTest(template = "empty_7x7x7")
    public static void idleProcessorChargingMarksChunkAndRoundTripsCurrentState(GameTestHelper h) {
//? if =26.1.2 || =26.3 {
        var pos=new BlockPos(2,2,2);h.setBlock(pos,IndustrialProcessor.INSTANCE);
        var tile=(IndustrialProcessorTile)GameTestSupport.be(h,pos);tile.tick();
        var chunk=h.getLevel().getChunkAt(h.absolutePos(pos));
        chunk.tryMarkSaved();
        var energy=tile.energyFor(null);
//?} else if =1.21.1 {
/*        var pos=new BlockPos(2,2,2);h.setBlock(pos,IndustrialProcessor.INSTANCE);
        var tile=(IndustrialProcessorTile)h.getBlockEntity(pos);tile.tick();
        var chunk=h.getLevel().getChunkAt(h.absolutePos(pos));
        chunk.setUnsaved(false);
        var energy=tile.energyFor(null);
*/
//?}
        int offered=Math.min(500,energy.getMaxEnergyStored());
        int accepted=energy.receiveEnergy(offered,true);
        h.assertTrue(accepted>0 && !chunk.isUnsaved(),"simulated charge dirtied the chunk");
        h.assertTrue(energy.getEnergyStored()==0,"simulated charge changed energy");
        energy.receiveEnergy(offered,false);tile.tick();
        h.assertTrue(chunk.isUnsaved(),"idle processor charge was not marked for disk saving");
        var saved=tile.saveWithFullMetadata(h.getLevel().registryAccess());
//? if =26.1.2 || =26.3 {
        var restored=IndustrialProcessorTile.SUPPLIER.create(tile.getBlockPos(),tile.getBlockState());
        restored.setLevel(h.getLevel());GameTestSupport.load(restored,saved,h);
        h.assertTrue(restored.energyFor(null).getEnergyStored()==accepted,"current processor charge was lost");
//?} else if =1.21.1 {
/*        var restored=IndustrialProcessorTile.SUPPLIER.create(tile.getBlockPos(),tile.getBlockState());
        restored.setLevel(h.getLevel());restored.loadWithComponents(saved,h.getLevel().registryAccess());
        h.assertTrue(restored.energyFor(null).getEnergyStored()==accepted,"current processor charge was lost");
*/
//?}
        h.succeed();
    }

    @GameTest(template = "empty_7x7x7")
    public static void cachedNeighborTracksSideChangesWithoutBlockReplacement(GameTestHelper h) {
        var ownerPos=new BlockPos(2,2,2);var neighborPos=ownerPos.east();
//? if =26.1.2 || =26.3 {
        h.setBlock(ownerPos,IndustrialProcessor.INSTANCE);h.setBlock(neighborPos,IndustrialProcessor.INSTANCE);
        var owner=(IndustrialProcessorTile)GameTestSupport.be(h,ownerPos);
        var neighbor=(IndustrialProcessorTile)GameTestSupport.be(h,neighborPos);
        var cache=NeighborCapability.fluids(owner);
        neighbor.runRequest("sideClearAll",null);
//?} else if =1.21.1 {
/*        h.setBlock(ownerPos,IndustrialProcessor.INSTANCE);h.setBlock(neighborPos,IndustrialProcessor.INSTANCE);
        var owner=(IndustrialProcessorTile)h.getBlockEntity(ownerPos);
        var neighbor=(IndustrialProcessorTile)h.getBlockEntity(neighborPos);
        var cache=new NeighborCapability<>(owner,Capabilities.FluidHandler.BLOCK);
        neighbor.runRequest("sideClearAll",null);
*/
//?}
        h.assertTrue(cache.get(Direction.EAST)==null,"disabled neighbor exposed fluid capability");
        neighbor.runRequest("sideBatch",Transmission.FLUID.ordinal()*2);
        h.assertTrue(cache.get(Direction.EAST)!=null,"absent capability remained cached after enabling input");
        neighbor.runRequest("sideClearAll",null);
        h.assertTrue(cache.get(Direction.EAST)==null,"stale capability survived a side change");
        h.succeed();
    }

    @GameTest(template = "empty_7x7x7", batch = "server_configuration")
    public static void realServerSnapshotUsesStableIdsAndRestoresLocalRules(GameTestHelper h) {
        var snapshot=ConfigManager.synchronizedSnapshot(true);
        var values=snapshot.getMap("configs");
        h.assertTrue(values.keySet().stream().anyMatch(id->id.toString().contains(":server:")),"SERVER rules missing from snapshot");
        var registration=ConfigManager.getAllConfigsForMod(BiggerReactors.modid).stream()
                .filter(c->c.configType==biggerreactorsrework.core.config.ConfigType.SERVER).findFirst().orElseThrow();
        var node=(biggerreactorsrework.core.config.spec.SpecObjectNode)registration.rootConfigSpecNode.subNodes.get("Battery");
        var capacity=node.subNodes.get("CellCapacity");
        var original=capacity.generateSyncElement();long expected=Config.CONFIG.Battery.CellCapacity;
        var reactor=(biggerreactorsrework.core.config.spec.SpecObjectNode)registration.rootConfigSpecNode.subNodes.get("Reactor");
        var temperature=reactor.subNodes.get("MaxFuelTemperature");var originalTemperature=temperature.generateSyncElement();
        try {
            temperature.writeElement(new biggerreactorsrework.core.parsers.Element(biggerreactorsrework.core.parsers.Element.Type.Number,null,"MaxFuelTemperature",4000d));
            h.assertTrue(Config.CONFIG.Reactor.MaxFuelTemperature==4000,"temperature config was compiled as a constant");
            capacity.writeElement(new biggerreactorsrework.core.parsers.Element(biggerreactorsrework.core.parsers.Element.Type.Number,null,"CellCapacity",1L));
            ConfigManager.applyRemoteSnapshot(new DataCompound(snapshot.toROBN()));
            h.assertTrue(Config.CONFIG.Battery.CellCapacity==expected,"server values were not applied by stable id");
            ConfigManager.restoreLocalConfigs();
            h.assertTrue(Config.CONFIG.Battery.CellCapacity==1,"disconnect did not restore local rules");
        } finally { ConfigManager.restoreLocalConfigs();capacity.writeElement(original);temperature.writeElement(originalTemperature); }
        h.succeed();
    }

    @GameTest(template = "empty_7x7x7")
    public static void malformedSavedStateDoesNotLoseRecoverableFluidOrPoisonNumbers(GameTestHelper h) {
        var fuel=new FuelTank(1000);var tag=new DataCompound();
        tag.put("fuel",-10L);tag.put("waste",25L);tag.put("partialUsed",Double.NaN);fuel.load(tag);
        h.assertTrue(fuel.fuel()==0 && fuel.waste()==25,"invalid fuel state was not isolated");
        var bad=new CompoundTag();bad.putLong("inAmount",125);bad.putString("inFluid","INVALID FLUID!");
//? if =26.1.2 || =26.3 {
        var tank=new FluidTransitionTank(false);tank.deserializeNBT(bad);
        h.assertTrue(tank.hasUnresolvedProfile() && tank.serializeNBT().getLongOr("inAmount", 0L)==125,"malformed fluid identifier lost stored stock");
        var turbine=new ModernTurbineSimulation();bad=new CompoundTag();bad.putInt("ventState",999);bad.putDouble("rotorEnergy",Double.NaN);
        turbine.deserializeNBT(bad);
        h.assertTrue(turbine.serializeNBT().getDoubleOr("rotorEnergy", 0D)==0,"nonfinite rotor state was retained");
        h.setBlock(1,1,1,ReactorCoolantPort.INSTANCE);
//?} else if =1.21.1 {
/*        var tank=new FluidTransitionTank(false);tank.deserializeNBT(bad);
        h.assertTrue(tank.hasUnresolvedProfile() && tank.serializeNBT().getLong("inAmount")==125,"malformed fluid identifier lost stored stock");
        var turbine=new ModernTurbineSimulation();bad=new CompoundTag();bad.putInt("ventState",999);bad.putDouble("rpm",Double.NaN);
        turbine.deserializeNBT(bad);
        h.assertTrue(turbine.serializeNBT().getDouble("rpm")==0,"nonfinite rotor state was retained");
        h.setBlock(1,1,1,ReactorCoolantPort.INSTANCE);
*/
//?}
        h.setBlock(2,1,1,biggerreactorsrework.multiblocks.turbine.blocks.TurbineFluidPort.INSTANCE);
        h.setBlock(3,1,1,biggerreactorsrework.multiblocks.heatexchanger.blocks.HeatExchangerFluidPortBlock.INSTANCE);
//? if =26.1.2 || =26.3 {
        h.setBlock(4,1,1,biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.INSTANCE);
        var coolant=(ReactorCoolantPortTile)GameTestSupport.be(h,new BlockPos(1,1,1));
        var turbinePort=(biggerreactorsrework.multiblocks.turbine.tiles.TurbineFluidPortTile)GameTestSupport.be(h,new BlockPos(2,1,1));
        var exchangerPort=(biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile)GameTestSupport.be(h,new BlockPos(3,1,1));
        var batteryPort=(biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile)GameTestSupport.be(h,new BlockPos(4,1,1));
        for(Object invalid:new Object[]{"wrong type",1L,-1,2}) {
//?} else if =1.21.1 {
/*        h.setBlock(4,1,1,biggerreactorsrework.multiblocks.battery.blocks.BatteryEnergyPort.INSTANCE);
        var coolant=(ReactorCoolantPortTile)h.getBlockEntity(new BlockPos(1,1,1));
        var turbinePort=(biggerreactorsrework.multiblocks.turbine.tiles.TurbineFluidPortTile)h.getBlockEntity(new BlockPos(2,1,1));
        var exchangerPort=(biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile)h.getBlockEntity(new BlockPos(3,1,1));
        var batteryPort=(biggerreactorsrework.multiblocks.battery.tiles.BatteryEnergyPortTile)h.getBlockEntity(new BlockPos(4,1,1));
        for(Object invalid:new Object[]{"wrong type",1L,-1,2}) {
*/
//?}
            coolant.runRequest("setDirection",invalid);turbinePort.runRequest("setDirection",invalid);
            exchangerPort.runRequest("setDirection",invalid);batteryPort.runRequest("setDirection",invalid);
        }
        coolant.runRequest("setDirection",null);turbinePort.runRequest("setDirection",null);
        exchangerPort.runRequest("setDirection",null);batteryPort.runRequest("setDirection",null);
        h.assertTrue(exchangerPort.isInlet(),"invalid command changed exchanger direction");
        h.succeed();
    }
}
