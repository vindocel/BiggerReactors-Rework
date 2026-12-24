package biggerreactorsrework.client.guide;

import biggerreactorsrework.Config;
import biggerreactorsrework.client.deps.RecipeViewerData;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.machine.recipe.ReprocessingRecipe;
import biggerreactorsrework.machine.recipe.ReprocessingRecipes;
import biggerreactorsrework.registries.ReactorModeratorRegistry;
import biggerreactorsrework.registries.TurbineCoilRegistry;
import biggerreactorsrework.util.GuideStructures;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.Guide;
import steelframe.api.guide.Guides;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/** The operations manual: its book, colors and chapters. */
public final class ReactorGuide {
    private static final String TEXT = "guide.biggerreactorsrework.";

    private ReactorGuide() { }

    public static void register() {
        Guides.register(Guide.builder(GuideIds.own("guide"))
                .palette(GuideArt.PALETTE)
                .icon(GuideIds.own("textures/gui/guide_icon.png"), 64)
                .book(GuideIds.own("textures/block/guide_book.png"))
                .chapter("start", icon("reactor_terminal"), ReactorGuide::start)
                .chapter("materials", icon("uranium_ingot"), ReactorGuide::materials)
                .chapter("reactor", icon("reactor_terminal"), ReactorGuide::reactor)
                .chapter("turbine", icon("turbine_terminal"), ReactorGuide::turbine)
                .chapter("battery", icon("battery_terminal"), ReactorGuide::battery)
                .chapter("exchanger", icon("heat_exchanger_terminal"), ReactorGuide::exchanger)
                .chapter("calculator", icon("reactor_computer_port"), ReactorGuide::calculator)
                .build());
        GuideEvents.register();
    }

    private static Supplier<ItemStack> icon(String item) {
        return () -> GuideIds.item(GuideIds.own(item));
    }

    private static Component t(String key, Object... args) {
        return Component.translatable(TEXT + key, args);
    }

    private static void content(Guide.Chapter chapter, String key) {
        chapter.text(TEXT + "content." + key);
    }

    private static void section(Guide.Chapter chapter, String key) {
        chapter.heading(TEXT + "chapter." + key);
    }

    private static void crafting(Guide.Chapter chapter, String folder, String... recipes) {
        for (String recipe : recipes) chapter.crafting("crafting/" + folder + recipe);
    }

    private static void start(Guide.Chapter c) {
        section(c, "start");
        content(c, "start");
        crafting(c, "", "guide_book");
        content(c, "wrench");
        crafting(c, "", "wrench");
        section(c, "troubleshooting");
        content(c, "troubleshooting");
    }

    private static void material(Guide.Chapter c, String key) {
        c.heading(TEXT + "material." + key);
    }

    private static void materials(Guide.Chapter c) {
        content(c, "materials");
        material(c, "uranium");
        c.items(() -> List.of(icon("uranium_ore").get(), icon("deepslate_uranium_ore").get(), icon("uranium_chunk").get()));
        c.text(TEXT + "material.uranium.text");
        c.cooking("smelting/uranium_chunk", "smelting/uranium_ore", "smelting/deepslate_uranium_ore");
        material(c, "graphite");
        c.text(TEXT + "material.graphite.text");
        c.cooking("smelting/graphite_ingot");
        material(c, "cyanite");
        c.text(TEXT + "material.cyanite.text");
        c.process(t("process.reactor"), icon("uranium_ingot"), icon("reactor_access_port"), icon("cyanite_ingot"));
        material(c, "blutonium");
        c.text(TEXT + "material.blutonium.text");
        crafting(c, "", "industrial_processor");
        for (var recipe : progression(ReprocessingRecipes.all(Minecraft.getInstance().level))) c.add(new ReprocessingCard(recipe.value()));
        content(c, "reprocessing");
        material(c, "ludicrite");
        c.text(TEXT + "material.ludicrite.text");
        crafting(c, "", "ludicrite_block_nether_star");
        if (hasRecipe("crafting/ludicrite_block_enderium")) crafting(c, "", "ludicrite_block_enderium");
    }

    private static void reactor(Guide.Chapter c) {
        section(c, "build_reactor");
        content(c, "build_reactor");
        var limits = Config.CONFIG.Reactor;
        c.text(t("limits.reactor", 3, 3, 3, limits.MaxLength, limits.MaxHeight, limits.MaxWidth));
        c.text(TEXT + "viewer.glass_text");
        c.spread(MachineStructures.pages(GuideStructures.reactor(3, false)));
        section(c, "reactor_parts");
        content(c, "reactor_parts");
        crafting(c, "reactor/reactor_", "casing", "glass", "terminal", "fuel_rod", "control_rod", "access_port", "power_tap",
                "coolant_port", "redstone_port");
        section(c, "reactor_panel");
        content(c, "reactor_panel");
        section(c, "active");
        content(c, "active");
        content(c, "active_output_protection");
        c.heading(TEXT + "coolants");
        table(c, coolants());
        c.spread(MachineStructures.pages(GuideStructures.reactor(5, true)));
        section(c, "moderators");
        content(c, "moderators");
        table(c, moderators());
        c.spread(MachineStructures.pages(GuideStructures.reactor(5, false)));
        section(c, "efficiency");
        content(c, "efficiency");
    }

    private static void turbine(Guide.Chapter c) {
        section(c, "turbine_parts");
        var limits = Config.CONFIG.Turbine;
        c.text(t("limits.turbine", 5, 4, 5, limits.MaxLength, limits.MaxHeight, limits.MaxWidth));
        content(c, "turbine_parts");
        crafting(c, "turbine/turbine_", "casing", "glass", "terminal", "rotor_bearing", "rotor_shaft", "rotor_blade", "fluid_port",
                "power_tap", "redstone_port");
        table(c, coils());
        section(c, "build_turbine");
        content(c, "build_turbine");
        c.text(TEXT + "viewer.glass_text");
        c.spread(MachineStructures.pages(GuideStructures.turbine()));
        section(c, "automation");
        content(c, "automation");
    }

    private static void battery(Guide.Chapter c) {
        section(c, "battery_parts");
        var limits = Config.CONFIG.Battery;
        c.text(t("limits.battery", 3, 3, 3, limits.MaxLength, limits.MaxHeight, limits.MaxWidth));
        c.text(t("content.battery_parts", RenderHelper.formatValue(limits.CellCapacity, "FE"), RenderHelper.formatValue(limits.CellTransferRate, "FE/t")));
        crafting(c, "battery/battery_", "casing", "glass", "terminal", "energy_port", "redstone_port");
        content(c, "battery_redstone");
        crafting(c, "battery/battery_", "cell");
        section(c, "build_battery");
        content(c, "build_battery");
        c.text(TEXT + "viewer.glass_text");
        c.spread(MachineStructures.pages(GuideStructures.battery()));
    }

    private static void exchanger(Guide.Chapter c) {
        var limits = Config.CONFIG.HeatExchanger;
        c.text(t("limits.exchanger", 4, 3, 3, limits.MaxLength, limits.MaxHeight, limits.MaxWidth));
        content(c, "exchanger");
        content(c, "exchanger_output_protection");
        crafting(c, "heat_exchanger/", "casing", "glass", "terminal", "condenser_channel_alt", "evaporator_channel", "fluid_port");
        c.heading(TEXT + "exchanges");
        table(c, exchanges());
        c.spread(MachineStructures.pages(GuideStructures.exchanger()));
    }

    private static void calculator(Guide.Chapter c) {
        c.text(TEXT + "calculator.help");
        c.spread(CalculatorPages::pages);
    }

    /** A recipe whose input fluid another recipe makes comes after it. */
    private static List<RecipeHolder<ReprocessingRecipe>> progression(List<RecipeHolder<ReprocessingRecipe>> recipes) {
        return recipes.stream().sorted(Comparator.comparingInt(holder -> depth(holder, recipes, recipes.size()))).toList();
    }

    private static int depth(RecipeHolder<ReprocessingRecipe> holder, List<RecipeHolder<ReprocessingRecipe>> recipes, int limit) {
        if (limit <= 0) return 0;
        for (var other : recipes)
            if (other != holder && other.value().producesFluid() && other.value().fluidResult().getFluid() == holder.value().fluid())
                return 1 + depth(other, recipes, limit - 1);
        return 0;
    }

    private static boolean hasRecipe(String path) {
        var level = Minecraft.getInstance().level;
        //? if >=26.1 {
        return level != null && biggerreactorsrework.machine.recipe.RecipeAccess.byKey(level, net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.RECIPE, net.minecraft.resources.Identifier.parse(GuideIds.own(path)))).isPresent();
        //?} else {
        /*return level != null && level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(GuideIds.own(path))).isPresent();
        *///?}
    }

    private static void table(Guide.Chapter chapter, GuideTable table) {
        if (table.fitsAnyPage()) chapter.add(table);
        else chapter.spread(table.pages());
    }

    private static GuideTable named(float[] columns, List<GuideTable.Row> rows, String... headers) {
        var titles = new ArrayList<Component>();
        var tips = new ArrayList<List<Component>>();
        for (String header : headers) {
            titles.add(t(header));
            tips.add(List.of());
        }
        return new GuideTable(titles, tips, columns, rows);
    }

    private static GuideTable coolants() {
        var rows = RecipeViewerData.coolants().stream()
                .map(c -> new GuideTable.Row(GuideTable.Cell.of(c.input()), GuideTable.Cell.of(c.output()))).toList();
        return named(new float[]{1, 1}, rows, "coolants.cold", "coolants.hot");
    }

    private static GuideTable exchanges() {
        var rows = RecipeViewerData.heatExchanges().stream().map(e -> new GuideTable.Row(GuideTable.Cell.of(e.input()), GuideTable.Cell.of(e.output()),
                GuideTable.Cell.of(t("exchanges." + (e.evaporation() ? "evaporator" : "condenser"))))).toList();
        return named(new float[]{1.2f, 1.2f, .8f}, rows, "exchanges.input", "exchanges.output", "exchanges.circuit");
    }

    private static GuideTable moderators() {
        var entries = new ArrayList<MaterialTableRows.Entry>();
        ReactorModeratorRegistry.Client.forEach((block, p) -> GuideMaterialNames.resolve(block).ifPresent(name ->
                entries.add(new MaterialTableRows.Entry(name.material(), name.label(),
                        List.of(RecipeViewerData.passiveCooling(p) * 100, RecipeViewerData.passiveFuelRF(p)), GuideIds.of(block)))));
        return properties(entries, "passive_cooling", "C", "passive_rate", "RF");
    }

    private static GuideTable coils() {
        var entries = new ArrayList<MaterialTableRows.Entry>();
        TurbineCoilRegistry.Client.getImmutableRegistry().forEach((block, p) -> GuideMaterialNames.resolve(block).ifPresent(name ->
                entries.add(new MaterialTableRows.Entry(name.material(), name.label(),
                        List.of(p.fePerMB(), (double) p.steamPerTick()), GuideIds.of(block)))));
        return properties(entries, "fe_per_mb", "FE", "steam_capacity", "mB");
    }

    private static GuideTable properties(List<MaterialTableRows.Entry> entries, String first, String firstSymbol, String second, String secondSymbol) {
        var headers = List.<Component>of(t("table.material"), Component.literal(firstSymbol), Component.literal(secondSymbol));
        var tips = List.of(List.of(t("table.material.tip")), List.of(t("table." + first + ".title"), t("table." + first + ".tip")),
                List.of(t("table." + second + ".title"), t("table." + second + ".tip")));
        var rows = MaterialTableRows.byEfficiency(entries, 0).stream().map(entry -> new GuideTable.Row(material(entry),
                GuideTable.Cell.of(number(entry.values().get(0))), GuideTable.Cell.of(number(entry.values().get(1))))).toList();
        return new GuideTable(headers, tips, new float[]{3, 1, 1}, rows);
    }

    private static GuideTable.Cell material(MaterialTableRows.Entry entry) {
        var name = Component.literal(entry.name());
        var block = GuideIds.block(entry.source());
        return GuideIds.registered(entry.source()) instanceof LiquidBlock liquid
                ? new GuideTable.Cell(name, ItemStack.EMPTY, new FluidStack(liquid.fluid, 1000)) : new GuideTable.Cell(name, block, FluidStack.EMPTY);
    }

    private static Component number(double value) {
        return Component.literal(BigDecimal.valueOf(value).stripTrailingZeros().toPlainString());
    }
}
