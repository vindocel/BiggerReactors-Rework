package biggerreactorsrework.client.screen;

import biggerreactorsrework.core.client.gui.GuiSync;
import biggerreactorsrework.core.client.gui.RenderHelper;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.screen.SteelframeContainerScreen;
import steelframe.api.screen.Tab;
import steelframe.api.theme.StatusColor;
import steelframe.api.theme.Theme;
import steelframe.api.widget.EnergyGauge;
import steelframe.api.widget.Label;
import steelframe.api.widget.Toggle;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
*///?}

/** Base of the machine screens: the look of the machine, its terminal tabs and the parts the screens share. */
public abstract class MachineScreen<M extends AbstractContainerMenu & GuiSync.IGUIPacketProvider>
        extends SteelframeContainerScreen<M> {
    public static final String SIDES_WINDOW = "sides";
    /** Labels beside a switch start here; the switches sit 8 pixels from the edge. */
    protected static final int SWITCH_X = 8, SWITCH_LABEL_X = 42;

    /** Left without an initializer: it may be filled while the superclass constructor runs. */
    private GuiSync.IGUIPacket guiState;
    private boolean escapePressed;

    protected MachineScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** The machine family; read while the screen is being constructed. */
    protected abstract MachineLook look();

    public final BlockPos machinePos() {
        return menu.machinePos();
    }

    /**
     * The state that the server keeps up to date. It is asked for only once, because some menus refill the same object
     * from the client's block entity, which would undo what the server sent.
     */
    protected final GuiSync.IGUIPacket guiState() {
        if (guiState == null) guiState = menu.getGuiPacket();
        return guiState;
    }

    protected final Theme theme() {
        return look().theme(machinePos());
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs inside the superclass constructor: fields declared by subclasses are not initialized yet. The home content
     * is laid out later, when they are.
     */
    @Override
    protected void build(ScreenBuilder screen) {
        screen.theme(this::theme).style(look().style()).noTitle();
        buildMachine(screen);
    }

    protected abstract void buildMachine(ScreenBuilder screen);

    // ---- terminal tabs ---------------------------------------------------------------------------------------------

    protected final Tab settingsTab() {
        return Tab.left(Icons.SETTINGS_COMPACT, Component.translatable("screen.biggerreactorsrework.settings.title"))
                .opens(SettingsWindow.create(look(), machinePos()));
    }

    protected final Tab statisticsTab() {
        return statisticsTab(StatisticsWindow.HEIGHT);
    }

    protected final Tab statisticsTab(int height) {
        return Tab.left(Icons.STATISTICS_COMPACT, Component.translatable("screen.biggerreactorsrework.statistics.title"))
                .opens(StatisticsWindow.create(menu, height));
    }

    // ---- shared content --------------------------------------------------------------------------------------------

    protected final void centeredTitle(Panel panel) {
        panel.add(Label.of(title).centered().width(panel.width() - 16), 8, 6);
    }

    /** Panel text that keeps its formatting codes and slides inside {@code width} when it is wider. */
    protected static void text(Panel panel, int x, int y, int width, Supplier<String> value) {
        panel.paint(c -> c.scrollingText(value.get(), x, y, width, c.theme().text()));
    }

    protected static String translate(String key) {
        return Component.translatable(key).getString();
    }

    /** A switch with its label, both hidden while {@code shown} does not hold. */
    protected static void toggleRow(Panel panel, int y, StatusColor color, BooleanSupplier value, Consumer<Boolean> change,
                                    Supplier<String> tooltip, Supplier<String> label, int labelWidth, BooleanSupplier shown) {
        panel.add(Toggle.of(Bind.of(value::getAsBoolean, change)).status(color)
                .tooltip(() -> ArtWidget.lines(tooltip.get())).visibleWhen(shown), SWITCH_X, y);
        panel.paint(c -> {
            if (shown.getAsBoolean()) c.scrollingText(label.get(), SWITCH_LABEL_X, y + 4, labelWidth, c.theme().text());
        });
    }

    protected static ArtWidget gauge(Panel panel, int x, int y, ArtWidget.Painter painter) {
        return panel.add(new ArtWidget(MachineArt.GAUGE_WIDTH, MachineArt.GAUGE_HEIGHT, painter), x, y);
    }

    protected static void tank(Panel panel, int x, int y, LongSupplier stored, LongSupplier capacity, Supplier<FluidStack> fluid) {
        tank(panel, x, y, stored, capacity, fluid, () -> 0);
    }

    /** A tank whose inner border takes the color given by {@code border}; 0 keeps the normal border. */
    protected static void tank(Panel panel, int x, int y, LongSupplier stored, LongSupplier capacity, Supplier<FluidStack> fluid,
                               IntSupplier border) {
        gauge(panel, x, y, (c, left, top) -> {
            MachineArt.fluid(c, left, top, stored.getAsLong(), capacity.getAsLong(), fluid.get());
            int color = border.getAsInt();
            if (color != 0) c.frame(left + 1, top + 1, MachineArt.GAUGE_WIDTH - 2, MachineArt.GAUGE_HEIGHT - 2, color);
        }).tip(() -> contents(stored.getAsLong(), capacity.getAsLong(), fluid.get()));
    }

    private static String contents(long stored, long capacity, FluidStack stack) {
        Component name = !stack.isEmpty() ? stack.getHoverName()
                : Component.translatable("fluid.biggerreactorsrework." + (stored > 0 ? "unidentified" : "empty"));
        return String.format("%s/%s of %s", RenderHelper.formatValue(stored / 1000.0, "B", true),
                RenderHelper.formatValue(capacity / 1000.0, "B", true), name.getString());
    }

    protected static void energy(Panel panel, int x, int y, LongSupplier stored, LongSupplier capacity) {
        panel.add(EnergyGauge.of(() -> EnergyGauge.fraction(stored.getAsLong(), capacity.getAsLong()))
                .size(MachineArt.GAUGE_WIDTH, MachineArt.GAUGE_HEIGHT)
                .tooltip(() -> List.of(Component.literal(RenderHelper.formatValue(Math.max(0, stored.getAsLong()), "FE") + "/"
                        + RenderHelper.formatValue(Math.max(0, capacity.getAsLong()), "FE")))), x, y);
    }

    /** An illustrated icon in its 16×16 area, with its tooltip. */
    protected static void symbol(Panel panel, int x, int y, Icon icon, int offsetX, int offsetY, String tooltip) {
        panel.add(new ArtWidget(16, 16, (c, left, top) -> c.icon(icon, left + offsetX, top + offsetY, -1)).tip(tooltip), x, y);
    }

    protected static void drop(Panel panel, int x, int y, Supplier<FluidStack> fluid, Icon mask, Icon outline, String tooltip) {
        panel.add(new ArtWidget(16, 16, (c, left, top) -> MachineArt.fluidSymbol(c, left, top, fluid.get(), mask, outline))
                .tip(tooltip), x, y);
    }

    // ---- input helpers ---------------------------------------------------------------------------------------------

    public static void clickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    protected static boolean shiftDown() {
        //? if >=26.1 {
        return Minecraft.getInstance().hasShiftDown();
        //?} else {
        /*return Screen.hasShiftDown();
        *///?}
    }

    protected static boolean controlDown() {
        //? if >=26.1 {
        return Minecraft.getInstance().hasControlDown();
        //?} else {
        /*return Screen.hasControlDown();
        *///?}
    }

    protected static boolean altDown() {
        //? if >=26.1 {
        return Minecraft.getInstance().hasAltDown();
        //?} else {
        /*return Screen.hasAltDown();
        *///?}
    }

    // ---- keyboard --------------------------------------------------------------------------------------------------

    //? if >=26.1 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        escapePressed = event.key() == InputConstants.KEY_ESCAPE;
        try {
            return super.keyPressed(event);
        } finally {
            escapePressed = false;
        }
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        escapePressed = keyCode == InputConstants.KEY_ESCAPE;
        try {
            return super.keyPressed(keyCode, scanCode, modifiers);
        } finally {
            escapePressed = false;
        }
    }
    *///?}

    /** Escape closes an open window before the screen. */
    @Override
    public void onClose() {
        if (escapePressed) {
            for (String window : List.of(SettingsWindow.KEY, StatisticsWindow.KEY, SIDES_WINDOW)) {
                if (isWindowOpen(window)) {
                    closeWindow(window);
                    return;
                }
            }
        }
        super.onClose();
    }

    // ---- slots -----------------------------------------------------------------------------------------------------

    /** Drawn over the slot wells and under the items, in screen coordinates. */
    protected void paintUnderSlots(Canvas canvas) {}

    /** Tooltip of an empty slot under an empty cursor. */
    protected List<Component> emptySlotTooltip(Slot slot) {
        return List.of();
    }

    private List<Component> hoveredSlotTooltip() {
        return hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
                ? emptySlotTooltip(hoveredSlot) : List.of();
    }

    //? if >=26.1 {
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        paintUnderSlots(Canvas.of(graphics, font, theme()).withStyle(look().style()));
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        var lines = hoveredSlotTooltip();
        if (!lines.isEmpty()) graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }
    //?} else {
    /*@Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        paintUnderSlots(Canvas.of(graphics, font, theme()).withStyle(look().style()));
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        var lines = hoveredSlotTooltip();
        if (!lines.isEmpty()) graphics.renderComponentTooltip(font, lines, x, y);
    }
    *///?}
}
