package biggerreactorsrework.multiblocks.terminal;

import javax.annotation.Nullable;

/**
 * Added 2026-12-23: the condition each machine reports, from the reasons that really stop it or waste its output.
 * What stops the machine comes first, then what it wastes.
 */
public final class TerminalRules {
    /** Fraction of the fuel capacity taken by waste beyond the first ingot, which is free for the burn rate. */
    public static final double WASTE_LIMIT = 0.25;
    public static final double EFFICIENCY_LIMIT = 0.9;

    /** Added 2026-12-24: the battery screen color follows the charge: blue above 60%, yellow down to 25%, red below. */
    public static final int BATTERY_BLUE = 0, BATTERY_YELLOW = 1, BATTERY_RED = 2;
    public static final double BATTERY_HIGH = 0.60, BATTERY_LOW = 0.25, BATTERY_MARGIN = 0.02;

    private TerminalRules() {
    }

    /** Color band of a charge fraction; the previous band (or -1) is kept until the charge is a margin past its edge. */
    public static int batteryBand(double fraction, int previous) {
        int plain = fraction > BATTERY_HIGH ? BATTERY_BLUE : fraction >= BATTERY_LOW ? BATTERY_YELLOW : BATTERY_RED;
        if (plain == previous || previous < 0) return plain;
        if (previous == BATTERY_BLUE && fraction > BATTERY_HIGH - BATTERY_MARGIN) return BATTERY_BLUE;
        if (previous == BATTERY_RED && fraction < BATTERY_LOW + BATTERY_MARGIN) return BATTERY_RED;
        if (previous == BATTERY_YELLOW && fraction <= BATTERY_HIGH + BATTERY_MARGIN && fraction >= BATTERY_LOW - BATTERY_MARGIN) return BATTERY_YELLOW;
        return plain;
    }

    /** Ticks in a row with more energy leaving than entering, counted up to the hold of the terminal monitor. */
    public static int batteryDrainTicks(int previous, long input, long output) {
        return output > input ? Math.min(previous + 1, TerminalMonitor.HOLD) : 0;
    }

    /** Only a red battery that keeps losing energy blinks. */
    public static boolean batteryDraining(int band, int drainTicks) {
        return band == BATTERY_RED && drainTicks >= TerminalMonitor.HOLD;
    }

    @Nullable
    public static TerminalStatus reactor(double usableFuel, boolean rodsClosed, double missingCoolant, double lostOutput,
                                         long waste, long freeWaste, long capacity) {
        if (usableFuel <= 0) return TerminalStatus.NO_FUEL;
        if (rodsClosed) return TerminalStatus.RODS_CLOSED;
        if (missingCoolant > 0) return TerminalStatus.NO_COOLANT;
        if (lostOutput > 0) return TerminalStatus.OUTPUT_LOST;
        return waste - freeWaste >= capacity * WASTE_LIMIT ? TerminalStatus.WASTE : null;
    }

    /** Amounts and spaces are compared with one batch, the least the exchanger can move. */
    @Nullable
    public static TerminalStatus exchanger(boolean converting, boolean linked, long hot, long cooledSpace, long hotBatch,
                                           long water, long steamSpace, long steamBatch) {
        if (!linked) return TerminalStatus.NO_CONTACT;
        if (converting || hot <= 0 && water <= 0) return null;
        if (hot < hotBatch) return TerminalStatus.NO_HOT_FLUID;
        if (water < steamBatch) return TerminalStatus.NO_WATER;
        if (steamSpace < steamBatch) return TerminalStatus.STEAM_FULL;
        return cooledSpace < hotBatch ? TerminalStatus.COOLED_FULL : null;
    }

    @Nullable
    public static TerminalStatus turbine(boolean coilWorking, long flow, long nominalFlow, long steam, boolean waterBlocked,
                                         boolean energyFull, boolean speedSettled, double efficiency) {
        if (flow <= 0 && nominalFlow > 0 && steam > 0 && waterBlocked) return TerminalStatus.WATER_FULL;
        if (flow <= 0) return TerminalStatus.NO_STEAM;
        if (!coilWorking) return TerminalStatus.NO_COIL;
        if (energyFull) return TerminalStatus.ENERGY_FULL;
        return speedSettled && efficiency < EFFICIENCY_LIMIT ? TerminalStatus.INEFFICIENT : null;
    }

    @Nullable
    public static TerminalStatus battery(int inlets, int outlets, long stored, long capacity, long input, long output, long limit) {
        if (inlets == 0) return TerminalStatus.NO_INLET;
        if (outlets == 0) return TerminalStatus.NO_OUTLET;
        if (stored <= 0) return TerminalStatus.EMPTY;
        if (stored >= capacity) return TerminalStatus.CHARGED;
        if (limit > 0 && input >= limit) return TerminalStatus.INPUT_LIMIT;
        return limit > 0 && output >= limit ? TerminalStatus.OUTPUT_LIMIT : null;
    }
}
