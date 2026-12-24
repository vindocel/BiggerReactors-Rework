package biggerreactorsrework.multiblocks.reactor.client;

import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.client.screen.ArtWidget;
import biggerreactorsrework.client.screen.MachineArt;
import biggerreactorsrework.client.screen.MachineIcons;
import biggerreactorsrework.multiblocks.reactor.containers.ReactorTerminalContainer;
import biggerreactorsrework.multiblocks.reactor.state.ReactorActivity;
import biggerreactorsrework.multiblocks.reactor.state.ReactorState;
import biggerreactorsrework.multiblocks.reactor.state.ReactorType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;

/** Terminal of a reactor cooled by a liquid: coolant and exhaust tanks joined by the conversion pipe. */
public final class ActiveReactorTerminalScreen extends ReactorTerminalScreen {
    ActiveReactorTerminalScreen(ReactorTerminalContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 222);
    }

    @Override
    protected ReactorType type() {
        return ReactorType.ACTIVE;
    }

    /** The labels end before the coolant pipe. */
    @Override
    protected int statusRight() {
        return 185;
    }

    private FluidStack coolant() {
        return CoolantVisuals.stack(state().coolantResourceLocation, "");
    }

    private FluidStack exhaust() {
        return CoolantVisuals.stack(state().exhaustResourceLocation, "");
    }

    @Override
    protected void output(Panel panel) {
        panel.paint(ActiveReactorTerminalScreen::pipe);
        readout(panel, OUTPUT_Y, () -> String.format("%,.1f mB/t", state().reactorOutputRate));
        drop(panel, 8, OUTPUT_Y, this::exhaust, MachineIcons.DROP_RATE_MASK, MachineIcons.DROP_RATE,
                key("exhaust_generation_rate.tooltip"));
        panel.add(ArtWidget.area(77, 16).tip(() -> String.format("%.3f mB/t", state().reactorOutputRate)), 26, OUTPUT_Y);

        drop(panel, 176, SYMBOL_Y, this::coolant, MachineIcons.DROP_INPUT_MASK, MachineIcons.DROP_INPUT,
                key("coolant_intake_tank.tooltip"));
        drop(panel, 198, SYMBOL_Y, this::exhaust, MachineIcons.DROP_OUTPUT_MASK, MachineIcons.DROP_OUTPUT,
                key("exhaust_tank.tooltip"));
        tank(panel, 175, GAUGE_Y, () -> state().coolantStored, () -> state().coolantCapacity, this::coolant);
        tank(panel, 197, GAUGE_Y, () -> state().exhaustStored, () -> state().exhaustCapacity,
                () -> CoolantVisuals.stack(state().exhaustResourceLocation, state().exhaustOrigin));
        panel.add(new ArtWidget(MachineArt.GAUGE_WIDTH, MachineArt.FLOW_HEIGHT, new Flow()), 197, 90);
    }

    /** The pipe from the coolant tank to the small window under the exhaust tank. */
    private static void pipe(Canvas c) {
        c.fillChrome(188, 89, 189, 119, 0xFF373737);
        c.fillChrome(189, 118, 190, 119, 0xFF373737);
        c.fillChrome(189, 119, 198, 120, 0xFF373737);
        c.fillChrome(189, 89, 190, 118, -1);
        c.fillChrome(190, 117, 191, 118, -1);
        c.fillChrome(190, 118, 198, 119, -1);
        c.fillChrome(199, 117, 213, 118, 0xFF8B8B8B);
        c.fillChrome(198, 118, 214, 120, 0xFF8B8B8B);
        c.fillChrome(199, 120, 213, 121, 0xFF8B8B8B);
        c.fillChrome(214, 118, 215, 120, -1);
    }

    /** Conversion of coolant: rises while the reactor runs and stays empty without coolant. */
    private final class Flow implements ArtWidget.Painter {
        private static final int CYCLE = 400;
        private int step;

        @Override
        public void paint(Canvas c, int x, int y) {
            ReactorState state = state();
            if (state.coolantStored <= 0) {
                MachineArt.coolantFlow(c, x, y, 0, FluidStack.EMPTY);
                return;
            }
            double progress = state.reactorActivity == ReactorActivity.ACTIVE ? (double) step / CYCLE : 0;
            MachineArt.coolantFlow(c, x, y, progress, coolant());
            step = (step + 1) % CYCLE;
        }
    }
}
