package biggerreactorsrework.multiblocks.heatexchanger.client;

import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.client.screen.MachineLook;
import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.multiblocks.heatexchanger.containers.HeatExchangerTerminalContainer;
import biggerreactorsrework.multiblocks.heatexchanger.state.HeatExchangerState;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.icon.Icon;
import steelframe.api.screen.Panel;
import steelframe.api.screen.ScreenBuilder;
import steelframe.api.theme.StatusColor;

/** The two circuits side by side: hot coolant giving up its heat, and water taking it to become steam. */
public final class HeatExchangerTerminalScreen extends MachineScreen<HeatExchangerTerminalContainer> {
    private static final int GAUGE_Y = 36, SYMBOL_Y = 17;

    public HeatExchangerTerminalScreen(HeatExchangerTerminalContainer menu, Inventory inventory, Component unused) {
        super(menu, inventory, Component.translatable("screen.biggerreactorsrework.heat_exchanger_terminal"), 168, 164);
    }

    @Override
    protected MachineLook look() {
        return MachineLook.HEAT_EXCHANGER;
    }

    @Override
    protected void buildMachine(ScreenBuilder screen) {
        screen.home(this::home).tab(settingsTab()).tab(statisticsTab());
    }

    private HeatExchangerState state() {
        return (HeatExchangerState) guiState();
    }

    private static String key(String name) {
        return "screen.biggerreactorsrework.heat_exchanger_terminal." + name + ".tooltip";
    }

    private void home(Panel panel) {
        centeredTitle(panel);
        panel.paint(c -> {
            MachineArt.separator(c, 10, 80, 120);
            MachineArt.separator(c, 86, 158, 120);
        });
        symbol(panel, 11, SYMBOL_Y, MachineIcons.CONDENSER_INTAKE, 0, 0, key("intake_gauge.condenser"));
        symbol(panel, 37, SYMBOL_Y, MachineIcons.EVAPORATOR_INTAKE, 0, 0, key("intake_gauge.evaporator"));
        symbol(panel, 63, SYMBOL_Y, MachineIcons.CONDENSER_TEMPERATURE, 0, 0, key("temperature.condenser"));
        symbol(panel, 89, SYMBOL_Y, MachineIcons.EVAPORATOR_TEMPERATURE, 0, 0, key("temperature.evaporator"));
        symbol(panel, 115, SYMBOL_Y, MachineIcons.CONDENSER_EXHAUST, 0, 0, key("exhaust_gauge.condenser"));
        symbol(panel, 141, SYMBOL_Y, MachineIcons.EVAPORATOR_EXHAUST, 0, 0, key("exhaust_gauge.evaporator"));

        tank(panel, 10, GAUGE_Y, () -> state().condenserIntakeFluidAmount, () -> state().condenserTankSize,
                () -> CoolantVisuals.stack(state().condenserIntakeFluid, state().condenserIntakeOrigin));
        tank(panel, 36, GAUGE_Y, () -> state().evaporatorIntakeFluidAmount, () -> state().evaporatorTankSize,
                () -> CoolantVisuals.stack(state().evaporatorIntakeFluid, ""));
        heat(panel, 62, () -> state().thermalInput);
        heat(panel, 88, () -> state().thermalUseful);
        tank(panel, 114, GAUGE_Y, () -> state().condenserExhaustFluidAmount, () -> state().condenserTankSize,
                () -> CoolantVisuals.stack(state().condenserExhaustFluid, ""));
        tank(panel, 140, GAUGE_Y, () -> state().evaporatorExhaustFluidAmount, () -> state().evaporatorTankSize,
                () -> CoolantVisuals.stack(state().evaporatorExhaustFluid, state().evaporatorExhaustOrigin));

        readout(panel, 10, 103, MachineIcons.CONDENSER_TEMPERATURE, "temperature.condenser", 28, 107, 52,
                () -> RenderHelper.formatValue(state().thermalInput, 1, "kJ/t", true));
        readout(panel, 10, 122, MachineIcons.EVAPORATOR_TEMPERATURE, "temperature.evaporator", 28, 127, 52,
                () -> RenderHelper.formatValue(state().thermalUseful, 1, "kJ/t", true));
        readout(panel, 87, 103, MachineIcons.CONDENSER_FLOW_RATE, "flow_rate.condenser", 105, 107, 53,
                () -> RenderHelper.formatValue(state().condenserChannelFlowRate / 1000.0, 1, "B/t", true));
        readout(panel, 87, 122, MachineIcons.EVAPORATOR_FLOW_RATE, "flow_rate.evaporator", 105, 127, 53,
                () -> RenderHelper.formatValue(state().evaporatorChannelFlowRate / 1000.0, 1, "B/t", true));

        Supplier<String> balanced = () -> translate("thermal.biggerreactorsrework.balanced_outputs");
        toggleRow(panel, 145, StatusColor.CYAN, () -> state().balancedOutputs, on -> menu.executeRequest("balancedOutputs", on),
                balanced, balanced, 116, () -> true);
    }

    private void heat(Panel panel, int x, DoubleSupplier value) {
        gauge(panel, x, GAUGE_Y, (c, left, top) -> MachineArt.heat(c, left, top, value.getAsDouble(), state().thermalScale))
                .tip(() -> String.format("%.1f/%.1f kJ/t", value.getAsDouble(), state().thermalScale));
    }

    private static void readout(Panel panel, int x, int y, Icon icon, String tooltip, int textX, int textY, int width,
                                Supplier<String> value) {
        symbol(panel, x, y, icon, 0, 0, key(tooltip));
        text(panel, textX, textY, width, value);
    }
}
