package biggerreactorsrework.machine.client;

import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.client.deps.RecipeViewers;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.fluids.LiquidObsidian;
import biggerreactorsrework.machine.containers.IndustrialProcessorContainer;
import biggerreactorsrework.machine.side.SideRoute;
import biggerreactorsrework.machine.state.IndustrialProcessorState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.icon.Icons;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.screen.Tab;
import steelframe.api.screen.Window;
import steelframe.api.style.TabSize;
import steelframe.api.widget.ProgressArrow;

/** Energy and input fluid on the left, one recipe at a time in the middle, and the fluid product on the right. */
public final class IndustrialProcessorScreen extends MachineScreen<IndustrialProcessorContainer> {
    private static final int GAUGE_Y = 36, SYMBOL_Y = 17, INPUT_SLOT_X = 56, OUTPUT_SLOT_X = 116, SLOT_Y = 52;

    // Outer size of a window around its content: the frame on each side and the top bar.
    private static final int WINDOW_FRAME = 8, WINDOW_BAR = 26, GAP = 2;

    private SideWindow sides;
    private Window sidesWindow;

    public IndustrialProcessorScreen(IndustrialProcessorContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 186);
    }

    @Override
    protected void init() {
        placeSidesWindow();
        super.init();
    }

    /**
     * The side window first opens left of the screen and its tabs, so the slots and tanks it colors stay in sight, and
     * centered over the panel when there is no room. The right side needs more room than the left, because the window's
     * own tabs stick out on its left, so it is never the better choice. A window the player dragged keeps its offset.
     */
    private void placeSidesWindow() {
        if (sidesWindow == null) return;
        int panelX = (width - imageWidth) / 2, windowWidth = sidesWindow.width() + WINDOW_FRAME;
        int left = -TabSize.STANDARD.ear() - GAP - windowWidth;
        if (panelX + left >= sidesWindow.tabSize().ear()) sidesWindow.opensAt(left, 0);
        else sidesWindow.opensAt((imageWidth - windowWidth) / 2, (imageHeight - sidesWindow.height() - WINDOW_BAR) / 2);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.INDUSTRIAL_PROCESSOR;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        sides = new SideWindow(menu, this::state);
        sidesWindow = sides.window();
        screen.home(this::home).tab(settingsTab())
                .tab(Tab.right(Icons.SIDE_CONFIG_COMPACT, Component.translatable("screen.biggerreactorsrework.side_config"))
                        .opens(sidesWindow));
    }

    /** The color of a route while the side window shows its material, so each slot and tank matches its faces; 0 otherwise. */
    private int routeColor(SideRoute route) {
        return sides != null && isWindowOpen(SIDES_WINDOW) && sides.shown() == route.transmission() ? route.color() : 0;
    }

    @Override
    protected void paintUnderSlots(Canvas c) {
        slotColor(c, INPUT_SLOT_X, routeColor(SideRoute.ITEM_INPUT));
        slotColor(c, OUTPUT_SLOT_X, routeColor(SideRoute.ITEM_OUTPUT));
    }

    private void slotColor(Canvas c, int x, int color) {
        if (color != 0) c.fill(leftPos + x, topPos + SLOT_Y, leftPos + x + 16, topPos + SLOT_Y + 16, color);
    }

    private IndustrialProcessorState state() {
        return (IndustrialProcessorState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.industrial_processor." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        FluidStack water = new FluidStack(Fluids.WATER, 1), obsidian = new FluidStack(LiquidObsidian.INSTANCE, 1);
        symbol(panel, 8, SYMBOL_Y, MachineIcons.BATTERY, 3, 0, key("internal_battery.tooltip"));
        drop(panel, 29, SYMBOL_Y, () -> water, MachineIcons.WATER_DROP_MASK, MachineIcons.WATER_DROP, key("water_tank.tooltip"));
        drop(panel, 152, SYMBOL_Y, () -> state().outputStored > 0 ? output() : obsidian,
                MachineIcons.WATER_DROP_MASK, MachineIcons.WATER_DROP, key("output"));
        energy(panel, 7, GAUGE_Y, () -> state().energyStored, () -> state().energyCapacity);
        tank(panel, 28, GAUGE_Y, () -> state().waterStored, () -> state().waterCapacity,
                () -> CoolantVisuals.stack(state().inputFluid, ""), () -> routeColor(SideRoute.FLUID_INPUT));
        tank(panel, 151, GAUGE_Y, () -> state().outputStored, () -> state().outputCapacity, this::output,
                () -> routeColor(SideRoute.FLUID_OUTPUT));
        text(panel, 54, 80, 90, () -> translate(key(state().condition)));

        ProgressArrow arrow = ProgressArrow.of(() -> state().workTimeTotal > 0 ? state().workTime / (double) state().workTimeTotal : 0);
        if (RecipeViewers.available()) {
            arrow.onClick(() -> RecipeViewers.show(RecipeViewers.INDUSTRIAL_PROCESSING))
                    .tooltip(Component.translatable("screen.biggerreactorsrework.show_recipes"));
        }
        panel.add(arrow, 83, 51);
    }

    /** Holding Shift clears the routes of every material. */
    static boolean clearsAll() {
        return shiftDown();
    }

    private FluidStack output() {
        return CoolantVisuals.stack(state().outputFluid, "");
    }
}
