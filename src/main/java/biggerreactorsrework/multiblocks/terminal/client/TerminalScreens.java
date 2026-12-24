package biggerreactorsrework.multiblocks.terminal.client;

import biggerreactorsrework.multiblocks.terminal.TerminalDisplay;
import biggerreactorsrework.multiblocks.terminal.TerminalStatus;
import biggerreactorsrework.multiblocks.terminal.client.TerminalScreen.Gauge;

/** Added 2026-12-23: the screen of each machine. Gauge indexes follow the snapshot made by its controller. */
public final class TerminalScreens {
    private TerminalScreens() {
    }

    private static final Gauge RODS = new Gauge(2, 2, 5, 7, false, 0, 0, 16, 0);
    private static final Gauge COOLANT = new Gauge(10, 1, 2, 9, false, 16, 8, 20, 8);
    private static final Gauge HOT_COOLANT = new Gauge(17, 1, 2, 9, false, 16, 8, 20, 8);
    private static final Gauge REACTOR_ENERGY = new Gauge(17, 1, 2, 9, false, 18, 8, 20, 8);
    private static final Gauge REACTION = new Gauge(1, 11, 18, 2, true, 0, 20, 0, 24);

    /** Fuel with waste, waste, reaction, output, coolant, waste with blutonium (from the bottom: waste, blutonium, uranium). */
    public static void reactor(TerminalScreen screen, TerminalDisplay display) {
        var status = display.status();
        String state = switch (status) {
            case IDLE -> "idle";
            case NO_FUEL, RODS_CLOSED, WASTE -> "alert_fuel";
            case NO_COOLANT -> "alert_input";
            case OUTPUT_LOST -> "alert_output";
            default -> "active";
        };
        screen.background(state + (display.liquid() ? "_liquid" : "_solid"));
        if (status == TerminalStatus.RODS_CLOSED) screen.replace(RODS, 0, 8);
        else {
            if (status == TerminalStatus.NO_FUEL) screen.replace(RODS, 24, 0);
            else screen.gauge(RODS, display.gauge(0));
            screen.bottom(RODS, display.gauge(5), 24, 8, 0.5f);
            screen.bottom(RODS, display.gauge(1), 8, status == TerminalStatus.WASTE ? 8 : 0);
        }
        screen.gauge(REACTION, display.gauge(2));
        screen.gauge(display.liquid() ? HOT_COOLANT : REACTOR_ENERGY, display.gauge(3));
        if (!display.liquid()) return;
        if (status == TerminalStatus.NO_COOLANT) screen.replace(COOLANT, 22, 8);
        else screen.gauge(COOLANT, display.gauge(4));
    }

    private static final Gauge HOT_IN = new Gauge(1, 1, 6, 3, true, 0, 0, 0, 6);
    private static final Gauge COOLED_OUT = new Gauge(13, 1, 6, 3, true, 6, 0, 6, 6);
    private static final Gauge WATER_IN = new Gauge(1, 6, 6, 3, true, 12, 0, 12, 6);
    private static final Gauge STEAM_OUT = new Gauge(13, 6, 6, 3, true, 18, 0, 18, 6);
    private static final Gauge TRANSFER = new Gauge(1, 11, 18, 2, true, 0, 3, 0, 9);

    /** Hot fluid, cooled fluid, water, steam, transfer. */
    public static void exchanger(TerminalScreen screen, TerminalDisplay display) {
        var status = display.status();
        screen.background(switch (status) {
            case IDLE -> "idle";
            case NO_CONTACT -> "alert_no_contact";
            case NO_HOT_FLUID -> "alert_hot_input";
            case NO_WATER -> "alert_water_input";
            case STEAM_FULL -> "alert_water_output";
            case COOLED_FULL -> "alert_hot_output";
            default -> "active";
        });
        if (status == TerminalStatus.NO_HOT_FLUID) screen.replace(HOT_IN, 18, 3);
        else screen.gauge(HOT_IN, display.gauge(0));
        screen.gauge(COOLED_OUT, display.gauge(1));
        if (status == TerminalStatus.NO_WATER) screen.replace(WATER_IN, 24, 3);
        else screen.gauge(WATER_IN, display.gauge(2));
        screen.gauge(STEAM_OUT, display.gauge(3));
        screen.gauge(TRANSFER, display.gauge(4));
    }

    private static final Gauge SPEED = new Gauge(11, 1, 2, 9, false, 0, 0, 24, 9);
    private static final Gauge STEAM_IN = new Gauge(14, 1, 2, 9, false, 2, 0, 26, 9);
    private static final Gauge WATER_OUT = new Gauge(17, 1, 2, 9, false, 4, 0, 28, 9);
    private static final Gauge TURBINE_ENERGY = new Gauge(1, 11, 18, 2, true, 6, 0, 0, 18);

    /** Rotor speed, steam, water, energy, speed step of the turning rotor. */
    public static void turbine(TerminalScreen screen, TerminalDisplay display) {
        var status = display.status();
        screen.background(switch (status) {
            case IDLE -> "idle";
            case NO_STEAM -> "alert_input";
            case WATER_FULL -> "alert_output_fluid";
            case NO_COIL, ENERGY_FULL -> "alert_output_energy";
            case INEFFICIENT -> "alert_speed";
            default -> "active";
        });
        if (!status.alert()) {
            int frame = screen.rotorFrame(display.gauge(4));
            screen.picture("rotor", 2, 2, 6, 6, 8 * (frame % 4), 8 * (frame / 4));
        }
        screen.gauge(SPEED, display.gauge(0));
        if (status == TerminalStatus.NO_STEAM) screen.replace(STEAM_IN, 24, 0);
        else screen.gauge(STEAM_IN, display.gauge(1));
        screen.gauge(WATER_OUT, display.gauge(2));
        if (status == TerminalStatus.NO_COIL) screen.replace(TURBINE_ENERGY, 0, 9);
        else screen.gauge(TURBINE_ENERGY, display.gauge(3));
    }

    private static final Gauge CHARGE = new Gauge(2, 3, 4, 9, false, 0, 0, 16, 0);
    private static final Gauge INPUT = new Gauge(9, 1, 2, 9, false, 4, 0, 20, 0);
    private static final Gauge OUTPUT = new Gauge(17, 1, 2, 9, false, 6, 0, 22, 0);

    /**
     * Charge, input, output, color band, losing energy, moving. Modified 2026-12-24: the screen color follows the charge
     * (blue, yellow, red); moving energy shows the arrows, a still battery the pause sign. Port alerts blink the side they
     * belong to over any color; a red battery that keeps losing energy blinks as a whole.
     */
    public static void battery(TerminalScreen screen, TerminalDisplay display) {
        var status = display.status();
        int band = display.gauge(3);
        boolean moving = display.gauge(5) > 0;
        String background;
        if (status == TerminalStatus.CHARGED) background = "full";
        else if (display.gauge(4) > 0) background = "active_red_alert";
        else if (band == 0) background = moving ? "active" : "idle_blue";
        else if (band == 1) background = moving ? "active_yellow" : "idle_yellow";
        else background = moving ? "active_red" : "idle";
        screen.background(background);
        switch (status) {
            case NO_INLET, INPUT_LIMIT -> screen.overlay("warn_input");
            case NO_OUTLET, OUTPUT_LIMIT -> screen.overlay("warn_output");
            default -> {
            }
        }
        if (status == TerminalStatus.EMPTY) screen.replace(CHARGE, 8, 0);
        else screen.gauge(CHARGE, display.gauge(0));
        if (status == TerminalStatus.NO_INLET) screen.replace(INPUT, 12, 0);
        else screen.gauge(INPUT, display.gauge(1));
        if (status == TerminalStatus.NO_OUTLET) screen.replace(OUTPUT, 14, 0);
        else screen.gauge(OUTPUT, display.gauge(2));
    }
}
