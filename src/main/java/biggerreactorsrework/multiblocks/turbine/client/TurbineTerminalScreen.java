package biggerreactorsrework.multiblocks.turbine.client;

import biggerreactorsrework.Config;
import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.multiblocks.turbine.containers.TurbineTerminalContainer;
import biggerreactorsrework.multiblocks.turbine.state.TurbineActivity;
import biggerreactorsrework.multiblocks.turbine.state.TurbineState;
import biggerreactorsrework.multiblocks.turbine.state.VentState;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.bind.Bind;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Button;
import steelframe.api.widget.Label;
import steelframe.api.widget.Selector;

public final class TurbineTerminalScreen extends MachineScreen<TurbineTerminalContainer> {
    private static final int WIDTH = 200, GAUGE_Y = 25, SYMBOL_Y = 6;
    /** The labels beside the switches end before the flow buttons. */
    private static final int STATUS_WIDTH = 174 - SWITCH_LABEL_X;
    /** Vent choices from left to right: nothing, only what overflows, everything. */
    private static final List<VentState> VENTS = List.of(VentState.CLOSED, VentState.OVERFLOW, VentState.ALL);

    public TurbineTerminalScreen(TurbineTerminalContainer menu, Inventory inventory, Component unused) {
        super(menu, inventory, Component.translatable("screen.biggerreactorsrework.turbine_terminal"), WIDTH, 168);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.TURBINE;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home).tab(settingsTab()).tab(statisticsTab());
    }

    private TurbineState state() {
        return (TurbineState) guiState();
    }

    /** What the vent does in that position. */
    private static Component ventTip(String state) {
        return Component.translatable(key("vent_state_toggle.tooltip." + state));
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.turbine_terminal." + name;
    }

    private void home(Panel panel) {
        panel.add(Label.of(title).width(98), 8, 6);
        panel.paint(c -> {
            for (int y : new int[]{36, 55, 74, 93}) MachineArt.separator(c, 6, 105, y);
        });
        readout(panel, 19, MachineIcons.TACHOMETER, 0, 0, "tachometer.tooltip",
                () -> RenderHelper.formatValue(state().currentRPM, 1, "RPM", false),
                () -> String.format("%.3f RPM", state().currentRPM));
        readout(panel, 38, MachineIcons.ENERGY_GENERATION_RATE, 1, 1, "energy_generation_rate.tooltip",
                () -> RenderHelper.formatValue(state().turbineOutputRate, "FE/t"),
                () -> String.format("%.3f FE/t", state().turbineOutputRate));
        readout(panel, 57, MachineIcons.FLOW_RATE, 0, 0, "flow_rate_governor.tooltip",
                () -> String.format("%,d mB/t", state().flowRate), () -> String.format("%d mB/t", state().flowRate));
        Supplier<String> efficiency = () -> String.format("%.1f%%", state().efficiencyRate * 100);
        readout(panel, 76, MachineIcons.ROTOR_EFFICIENCY, 0, 0, "rotor_efficiency.tooltip", efficiency, efficiency);

        symbol(panel, 110, SYMBOL_Y, MachineIcons.ROTOR_SPEED, 0, 0, key("tachometer.tooltip"));
        drop(panel, 132, SYMBOL_Y, this::intake, MachineIcons.DROP_INPUT_MASK, MachineIcons.DROP_INPUT, key("intake_tank.tooltip"));
        drop(panel, 154, SYMBOL_Y, this::exhaust, MachineIcons.DROP_OUTPUT_MASK, MachineIcons.DROP_OUTPUT, key("exhaust_tank.tooltip"));
        symbol(panel, 176, SYMBOL_Y, MachineIcons.BATTERY, 3, 0, key("internal_battery.tooltip"));
        gauge(panel, 109, GAUGE_Y, (c, x, y) -> MachineArt.speed(c, x, y, state().currentRPM, state().maxRPM))
                .tip(() -> String.format("%.1f/%.1f RPM", state().currentRPM, state().maxRPM));
        tank(panel, 131, GAUGE_Y, () -> state().intakeStored, () -> state().intakeCapacity, this::intake);
        tank(panel, 153, GAUGE_Y, () -> state().exhaustStored, () -> state().exhaustCapacity, this::exhaust);
        energy(panel, 175, GAUGE_Y, () -> state().energyStored, () -> state().energyCapacity);

        toggleRow(panel, 98, StatusColor.GREEN, this::active, on -> menu.executeRequest("setActive", on ? 1 : 0),
                () -> translate(key("activity_toggle.tooltip")),
                () -> translate(key(active() ? "activity_toggle.online" : "activity_toggle.offline")), STATUS_WIDTH, () -> true);
        toggleRow(panel, 114, StatusColor.CYAN, () -> state().coilStatus, on -> menu.executeRequest("setCoilEngaged", on ? 1 : 0),
                () -> translate(key("coil_engage_toggle.tooltip")),
                () -> translate(key(state().coilStatus ? "coil_engage_toggle.engaged" : "coil_engage_toggle.disengaged")),
                STATUS_WIDTH, () -> true);
        panel.add(Selector.of(Bind.of(() -> VENTS.indexOf(state().ventState),
                        cell -> menu.executeRequest("setVentState", VENTS.get(cell).toInt())), VENTS.size())
                .cellStatus(0, StatusColor.SILVER).cellStatus(1, StatusColor.YELLOW).cellStatus(2, StatusColor.BLUE)
                .cellTips(ventTip("closed"), ventTip("overflow"), ventTip("all")), SWITCH_X, 130);
        text(panel, 58, 134, WIDTH - 64, () -> translate(key("vent_state_toggle." + switch (state().ventState) {
            case OVERFLOW -> "overflow";
            case ALL -> "all";
            case CLOSED -> "closed";
        })));
        Supplier<String> balanced = () -> translate("thermal.biggerreactorsrework.balanced_outputs");
        toggleRow(panel, 146, StatusColor.CYAN, () -> state().balancedOutputs, on -> menu.executeRequest("balancedOutputs", on),
                balanced, balanced, WIDTH - 6 - SWITCH_LABEL_X, () -> true);

        flowButton(panel, 92, Icons.ARROW_UP, 1, "flow_rate_increase.tooltip");
        flowButton(panel, 108, Icons.ARROW_DOWN, -1, "flow_rate_decrease.tooltip");
    }

    private boolean active() {
        return state().turbineActivity == TurbineActivity.ACTIVE;
    }

    private FluidStack intake() {
        return CoolantVisuals.stack(state().intakeResourceLocation, "");
    }

    private FluidStack exhaust() {
        return CoolantVisuals.stack(state().exhaustResourceLocation, "");
    }

    private static void readout(Panel panel, int y, Icon icon, int iconX, int iconY, String tooltip, Supplier<String> value,
                                Supplier<String> exact) {
        symbol(panel, 8, y, icon, iconX, iconY, key(tooltip));
        text(panel, 27, y + 4, 78, value);
        panel.add(ArtWidget.area(77, 16).tip(exact), 26, y);
    }

    private void flowButton(Panel panel, int y, Icon icon, int direction, String tooltip) {
        panel.add(Button.icon(icon, () -> {
            var steps = Config.CONFIG.Turbine.GUI;
            long amount = shiftDown() && controlDown() ? steps.DeltaMBHCtrlShift : controlDown() ? steps.DeltaMBCtrl
                    : shiftDown() ? steps.DeltaMBShift : steps.DeltaMB;
            menu.executeRequest("changeFlowRate", direction * amount);
        }).size(14, 15).tooltip(() -> ArtWidget.lines(translate(key(tooltip)))), 177, y);
    }
}
