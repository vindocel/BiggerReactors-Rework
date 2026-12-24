package biggerreactorsrework.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideContext;
import steelframe.api.paint.Canvas;
import steelframe.api.theme.Theme;

import javax.annotation.Nullable;

/** What the pages of the reactor guide need from their screen: the keyboard, the end of the visit and pictures over everything. */
final class GuideEvents {
    private record Reference(Component name, ItemStack stack, FluidStack fluid) { }

    /** The guide screen that last showed the calculator. */
    @Nullable private static Screen calculator;
    @Nullable private static Reference reference;

    private GuideEvents() { }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ScreenEvent.Render.Post event) -> {
            if (reference == null) return;
            paint(event, reference);
            reference = null;
        });
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (event.getScreen() == calculator) CalculatorPages.unfocus();
        });
        bus.addListener((ScreenEvent.Closing event) -> {
            if (event.getScreen() != calculator) return;
            calculator = null;
            CalculatorSession.closed();
        });
        //? if >=26.1 {
        bus.addListener((ScreenEvent.KeyPressed.Pre event) -> {
            if (event.getScreen() == calculator && CalculatorPages.keyPressed(event.getKeyEvent().key(), field -> field.keyPressed(event.getKeyEvent())))
                event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.CharacterTyped.Pre event) -> {
            if (event.getScreen() == calculator && CalculatorPages.typing(field -> field.charTyped(event.getCharacterEvent()))) event.setCanceled(true);
        });
        //?} else {
        /*bus.addListener((ScreenEvent.KeyPressed.Pre event) -> {
            if (event.getScreen() == calculator && CalculatorPages.keyPressed(event.getKeyCode(),
                    field -> field.keyPressed(event.getKeyCode(), event.getScanCode(), event.getModifiers()))) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.CharacterTyped.Pre event) -> {
            if (event.getScreen() == calculator && CalculatorPages.typing(field -> field.charTyped(event.getCodePoint(), event.getModifiers())))
                event.setCanceled(true);
        });
        *///?}
    }

    static boolean escape(int key) { return key == InputConstants.KEY_ESCAPE; }

    static boolean leave(int key) { return key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_TAB; }

    static boolean enter(int key) { return key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER; }

    static void calculatorShown(GuideContext guide) {
        calculator = guide.screen();
    }

    /** Shows the item, or the fluid when there is no item, large beside its name this frame. */
    static void reference(Component name, ItemStack stack, FluidStack fluid) {
        reference = new Reference(name, stack, fluid);
    }

    private static void paint(ScreenEvent.Render.Post event, Reference shown) {
        var font = Minecraft.getInstance().font;
        var screen = event.getScreen();
        var canvas = Canvas.of(event.getGuiGraphics(), font, Theme.LIGHT);
        int w = 38 + font.width(shown.name()), h = 32, x = event.getMouseX() + 12;
        if (x + w + 4 > screen.width) x = Math.max(4, event.getMouseX() - 12 - w);
        int left = x, top = Mth.clamp(event.getMouseY() - 12, 4, Math.max(4, screen.height - h - 4));
        GuideArt.above(canvas, () -> {
            //? if >=26.1 {
            net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil.extractTooltipBackground(canvas.graphics(), left, top, w, h, null);
            //?} else {
            /*net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil.renderTooltipBackground(canvas.graphics(), left, top, w, h, 0);
            *///?}
            GuideArt.scaled(canvas, left, top, 2, () -> {
                if (!shown.stack().isEmpty()) canvas.item(shown.stack(), 0, 0);
                else biggerreactorsrework.client.screen.MachineArt.fluidIcon(canvas, 0, 0, shown.fluid());
            });
            canvas.text(shown.name(), left + 38, top + 12, 0xFFFFFFFF);
        });
    }
}
