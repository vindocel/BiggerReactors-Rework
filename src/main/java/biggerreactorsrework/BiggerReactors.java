//? if =26.1.2 || =26.3 {
package biggerreactorsrework;

import biggerreactorsrework.core.CoreEvents;
//?} else if =1.21.1 {
/*package biggerreactorsrework;

import biggerreactorsrework.compat.opencomputers.OpenComputersCompat;
import biggerreactorsrework.core.CoreEvents;
*/
//?}
import net.neoforged.fml.ModList;
import biggerreactorsrework.core.event.ReloadDataEvent;
import biggerreactorsrework.core.registry.Registry;
import biggerreactorsrework.registries.FluidTransitionRegistry;
import biggerreactorsrework.registries.ReactorModeratorRegistry;
import biggerreactorsrework.registries.TurbineCoilRegistry;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(BiggerReactors.modid)
public class BiggerReactors {

    public static final String modid = "biggerreactorsrework";

    public static final Logger LOGGER = LogManager.getLogger();
    public static final boolean LOG_DEBUG = LOGGER.isDebugEnabled();

    private static String version;
    private static String guideVersion;

    public BiggerReactors(IEventBus modBus, ModContainer container) {
        // Modified 2026-10-28: common events, with playback isolated to the client.
//? if =26.1.2 || =26.3 {
        biggerreactorsrework.registries.MachineSounds.register(modBus);
        biggerreactorsrework.registries.ModParticles.register(modBus);
//?} else if =1.21.1 {
/*        biggerreactorsrework.registries.MachineSounds.register(modBus);
        biggerreactorsrework.fluids.HeatedCoolantBucket.register(modBus);
        biggerreactorsrework.registries.ModParticles.register(modBus);
*/
//?}
        biggerreactorsrework.worldgen.UraniumGeneration.register(modBus);
        biggerreactorsrework.advancement.ReworkAdvancements.register(modBus);
//? if =26.1.2 || =26.3 {
        biggerreactorsrework.registries.CoolantComponents.register(modBus);
        biggerreactorsrework.fluids.HeatedCoolantBucket.register(modBus);
        version = container.getModInfo().getVersion().toString();
//?} else if =1.21.1 {
/*        biggerreactorsrework.registries.CoolantComponents.register(modBus);
        version = container.getModInfo().getVersion().toString();
*/
//?}
        guideVersion = String.valueOf(container.getModInfo().getModProperties().getOrDefault("guideVersion", ""));
        new Registry(modid, BiggerReactors.class.getPackageName(), modBus, new ReferenceArrayList<>(), new ReferenceArrayList<>());
        biggerreactorsrework.machine.recipe.ReprocessingRecipes.register(modBus);
//? if =26.1.2 || =26.3 {
        modBus.addListener(biggerreactorsrework.registries.MaterialDataMaps::register);
        CoreEvents.init();
//?} else if =1.21.1 {
/*        modBus.addListener(biggerreactorsrework.registries.MaterialDataMaps::register);
        // Modified 2026-11-28: the data generators are left out of the distributed jar.
        if (BiggerReactors.class.getClassLoader().getResource("biggerreactorsrework/data/ModDataGeneration.class") != null) {
            modBus.addListener(biggerreactorsrework.data.ModDataGeneration::gather);
        }
        CoreEvents.init();
*/
//?}
        biggerreactorsrework.registries.CoolantSync.init();
        modBus.addListener(biggerreactorsrework.calculator.service.CalculatorNetwork::register);
        biggerreactorsrework.calculator.service.CalculatorService.init();
        NeoForge.EVENT_BUS.addListener(this::onReloadData);
        // Modified 2026-10-29: optional pickup protection for assembled multiblocks.
        if (ModList.get().isLoaded("carryon")) {
            biggerreactorsrework.compat.carryon.CarryOnCompat.init();
//? if =26.1.2 || =26.3 {
        }
        registerGameTests(modBus);
        // Inactive parts: their classes exist only when turned on in gradle.properties.
        initIfPresent("biggerreactorsrework.data.ModDataGeneration", "register", modBus);
        if (ModList.get().isLoaded("opencomputers")) {
            initIfPresent("biggerreactorsrework.compat.opencomputers.OpenComputersCompat", "init", modBus);
        }
        if (ModList.get().isLoaded("computercraft")) {
            initIfPresent("biggerreactorsrework.compat.cctweaked.CCTweakedCompat", "init", modBus);
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> event.sendRecipes(
                biggerreactorsrework.machine.recipe.ReprocessingRecipes.TYPE.get(),
                net.minecraft.world.item.crafting.RecipeType.CRAFTING, net.minecraft.world.item.crafting.RecipeType.SMELTING));
        if (FMLEnvironment.getDist().isClient()) {
            BiggerReactorsClient.registerConfigScreen(container);
            BiggerReactorsClient.init(modBus);
//?} else if =1.21.1 {
/*        }
        // Modified 2026-10-31: both optional computer integrations use the same port blocks.
        if (ModList.get().isLoaded("opencomputers")) {
            OpenComputersCompat.init(modBus);
        }
        if (ModList.get().isLoaded("computercraft")) {
            biggerreactorsrework.compat.cctweaked.CCTweakedCompat.init(modBus);
        }
        if (FMLEnvironment.dist.isClient()) {
            BiggerReactorsClient.registerConfigScreen(container);
            BiggerReactorsClient.init(modBus);
*/
//?}
        }
    }

    public void onReloadData(final ReloadDataEvent reloadDataEvent) {
        // Calculations read these registries: stop them before the registries are rebuilt.
        biggerreactorsrework.calculator.service.CalculatorService.invalidate();
        ReactorModeratorRegistry.loadRegistry();
        TurbineCoilRegistry.loadRegistry();
        FluidTransitionRegistry.loadRegistry();
    }

    public static String guideVersion() {
        return guideVersion;
    }

    public static String modVersion() {
        return version;
//? if =26.1.2 || =26.3 {
    }

    private static void initIfPresent(String className, String method, IEventBus modBus) {
        Class<?> type;
        try {
            type = Class.forName(className);
        } catch (ClassNotFoundException absent) {
            return;
        }
        try {
            type.getMethod(method, IEventBus.class).invoke(null, modBus);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not start " + className, e);
        }
    }

    /** The test classes are not part of the distributed jar; only development runs have them. */
    private static void registerGameTests(IEventBus modBus) {
        if (!System.getProperty("neoforge.enabledGameTestNamespaces", "").contains(modid)) {
            return;
        }
        try {
            Class.forName("biggerreactorsrework.gametest.ModGameTests").getMethod("register", IEventBus.class).invoke(null, modBus);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register the GameTests", e);
        }
    }
}
//?} else if =1.21.1 {
/*    }
}
*/
//?}
