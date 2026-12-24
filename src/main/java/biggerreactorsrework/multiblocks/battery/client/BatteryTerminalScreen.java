package biggerreactorsrework.multiblocks.battery.client;

import static biggerreactorsrework.multiblocks.battery.containers.BatteryTerminalContainer.*;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.multiblocks.battery.containers.BatteryTerminalContainer;
import biggerreactorsrework.multiblocks.battery.state.BatteryState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import steelframe.api.icon.Icon;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;

/** Stored energy, two slots that charge or drain items, and the worn equipment on an ear of the frame. */
public final class BatteryTerminalScreen extends MachineScreen<BatteryTerminalContainer> {
    private static final int HEIGHT = INVENTORY_Y + 58 + 18 + 6;
    private static final int READOUT_X = 50, READOUT_WIDTH = DISCHARGE_X - 7 - READOUT_X;
    private static final int SLOT_MARK = 0xFF737373;
    private static final int EAR_Y = ARMOR_Y - 5, EAR_HEIGHT = OFFHAND_Y + 18 + 3 - EAR_Y;
    private static final int DISCHARGE = 0, CHARGE = 1;

    public BatteryTerminalScreen(BatteryTerminalContainer menu, Inventory inventory, Component unused) {
        super(menu, inventory, Component.translatable("screen.biggerreactorsrework.battery_terminal"), WIDTH, HEIGHT);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.BATTERY;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        // Without the shared identity of the battery, a choice would be saved for the clicked block only.
        screen.home(this::home).tab(settingsTab().visibleWhen(() -> state().appearanceReady)).tab(statisticsTab(139));
    }

    private BatteryState state() {
        return (BatteryState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.battery_terminal." + name;
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.paint(c -> MachineArt.separator(c, 8, WIDTH - 8, 88));
        energy(panel, 8, 20, () -> state().energyStored, () -> state().energyCapacity);
        readout(panel, 20, MachineIcons.BATTERY, 3, 0, "energy_stored.tooltip", () ->
                RenderHelper.formatValue(state().energyStored, "FE") + " / " + RenderHelper.formatValue(state().energyCapacity, "FE"));
        readout(panel, 42, MachineIcons.ENERGY_INPUT, 2, 1, "input_rate.tooltip", () ->
                Component.translatable(key("input_rate"), RenderHelper.formatValue(state().lastInput, "FE/t")).getString());
        readout(panel, 64, MachineIcons.ENERGY_OUTPUT, 2, 1, "output_rate.tooltip", () ->
                Component.translatable(key("output_rate"), RenderHelper.formatValue(state().lastOutput, "FE/t")).getString());
    }

    private static void readout(Panel panel, int y, Icon icon, int iconX, int iconY, String tooltip, Supplier<String> value) {
        symbol(panel, 30, y, icon, iconX, iconY, key(tooltip));
        text(panel, READOUT_X, y + 4, READOUT_WIDTH, value);
    }

    @Override
    protected void paintUnderSlots(Canvas c) {
        c.ear(leftPos + WIDTH, topPos + EAR_Y, EAR_HEIGHT, false);
        for (int i = 0; i < 4; i++) c.slot(leftPos + ARMOR_X - 1, topPos + ARMOR_Y - 1 + i * 18, 18, 18);
        c.slot(leftPos + ARMOR_X - 1, topPos + OFFHAND_Y - 1, 18, 18);
        int x = leftPos + CHARGE_X - 1, plus = topPos + CHARGE_Y - 1, minus = topPos + DISCHARGE_Y - 1;
        c.fillChrome(x + 5, minus + 8, x + 13, minus + 10, SLOT_MARK);
        c.fillChrome(x + 5, plus + 8, x + 13, plus + 10, SLOT_MARK);
        c.fillChrome(x + 8, plus + 5, x + 10, plus + 13, SLOT_MARK);
    }

    @Override
    protected List<Component> emptySlotTooltip(Slot slot) {
        return switch (slot.index) {
            case DISCHARGE -> ArtWidget.lines(translate(key("discharge_slot.tooltip")));
            case CHARGE -> ArtWidget.lines(translate(key("charge_slot.tooltip")));
            default -> List.of();
        };
    }

    private Rect2i equipmentEar() {
        return new Rect2i(leftPos + WIDTH, topPos + EAR_Y, Canvas.EAR, EAR_HEIGHT);
    }

    @Override
    public List<Rect2i> steelframeAreas() {
        var areas = new ArrayList<>(super.steelframeAreas());
        areas.add(equipmentEar());
        return areas;
    }

    //? if >=26.1 {
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return !equipmentEar().contains((int) mouseX, (int) mouseY) && super.hasClickedOutside(mouseX, mouseY, left, top);
    }
    //?} else {
    /*@Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return !equipmentEar().contains((int) mouseX, (int) mouseY) && super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }
    *///?}
}
