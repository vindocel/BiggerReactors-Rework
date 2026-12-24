package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.core.client.gui.RenderHelper;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorTerminalContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import steelframe.api.screen.Panel;

/** Terminal of a reactor that generates energy directly, with its internal battery. */
public final class PassiveReactorTerminalScreen extends ReactorTerminalScreen {
    PassiveReactorTerminalScreen(ReactorTerminalContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 200);
    }

    @Override
    protected ReactorType type() {
        return ReactorType.PASSIVE;
    }

    @Override
    protected int statusRight() {
        return 194;
    }

    @Override
    protected void output(Panel panel) {
        symbol(panel, 8, OUTPUT_Y, MachineIcons.ENERGY_GENERATION_RATE, 1, 1, key("energy_generation_rate.tooltip"));
        readout(panel, OUTPUT_Y, () -> RenderHelper.formatValue(state().reactorOutputRate, "FE/t"));
        panel.add(ArtWidget.area(77, 16).tip(() -> String.format("%.3f FE/t", state().reactorOutputRate)), 26, OUTPUT_Y);
        symbol(panel, 176, SYMBOL_Y, MachineIcons.BATTERY, 3, 0, key("internal_battery.tooltip"));
        energy(panel, 175, GAUGE_Y, () -> state().energyStored, () -> state().energyCapacity);
    }
}
