package biggerreactorsrework.client.guide;

import biggerreactorsrework.machine.blocks.IndustrialProcessor;
import biggerreactorsrework.machine.recipe.ReprocessingRecipe;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideContext;
import steelframe.api.guide.GuideElement;
import steelframe.api.paint.Canvas;

/** An Industrial Processor recipe: what goes in, what comes out and what it takes. */
record ReprocessingCard(ReprocessingRecipe recipe) implements GuideElement {
    @Override
    public int height(GuideContext guide, int width) {
        return 100;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("guide.biggerreactorsrework.process." + key, args);
    }

    @Override
    public void render(GuideContext guide, Canvas canvas, int x, int y, int width, int mx, int my) {
        //? if >=26.1 {
        var options = biggerreactorsrework.machine.recipe.RecipeAccess.stacks(recipe.ingredient());
        //?} else {
        /*var options = recipe.ingredient().getItems();
        *///?}
        var input = options.length == 0 ? ItemStack.EMPTY
                : options[(int) (Util.getMillis() / 1000 % options.length)].copyWithCount(recipe.count());
        boolean usesFluid = recipe.totalFluid() > 0;
        guide.fittedText(canvas, recipe.producesFluid() ? recipe.fluidResult().getHoverName() : recipe.result().getHoverName(),
                x, y, width, GuideArt.HEADING, false);
        guide.fittedText(canvas, t("machine"), x, y + 12, width, GuideArt.MUTED, false);

        int row = y + 26, slot = x + Math.max(0, (width - (usesFluid ? 134 : 114)) / 2);
        guide.itemSlot(canvas, input, slot, row, mx, my);
        if (usesFluid) {
            slot += 20;
            GuideArt.fluidSlot(guide, canvas, new FluidStack(recipe.fluid(), 1000), slot, row, mx, my);
        }
        GuideArt.arrow(canvas, slot + 25, row + 5);
        guide.itemSlot(canvas, new ItemStack(IndustrialProcessor.INSTANCE), slot + 48, row, mx, my);
        GuideArt.arrow(canvas, slot + 73, row + 5);
        if (recipe.producesFluid()) GuideArt.fluidSlot(guide, canvas, recipe.fluidResult(), slot + 96, row, mx, my);
        else guide.itemSlot(canvas, recipe.result(), slot + 96, row, mx, my);

        int line = y + 49;
        if (usesFluid) {
            line = line(guide, canvas, t("fluid", recipe.fluid().getFluidType().getDescription(), recipe.totalFluid()), x, line, width);
        }
        line = line(guide, canvas, t("energy", (long) recipe.energy() * recipe.duration(), recipe.energy()), x, line, width);
        int ticks = recipe.duration();
        line = line(guide, canvas, t("time", ticks % 20 == 0 ? Integer.toString(ticks / 20) : Double.toString(ticks / 20d)), x, line, width);
        if (recipe.producesFluid()) line(guide, canvas, t("produces", recipe.fluidResult().getAmount()), x, line, width);
    }

    private static int line(GuideContext guide, Canvas canvas, Component text, int x, int y, int width) {
        guide.fittedText(canvas, text, x, y, width, GuideArt.BODY, false);
        return y + 11;
    }
}
