package biggerreactorsrework.multiblocks.terminal;

/** Added 2026-12-23: what a multiblock terminal reports in the world. */
public enum TerminalStatus {
    OFF, IDLE, ACTIVE, CHARGED,
    NO_FUEL, RODS_CLOSED, NO_COOLANT, OUTPUT_LOST, WASTE,
    NO_CONTACT, NO_HOT_FLUID, NO_WATER, STEAM_FULL, COOLED_FULL,
    NO_COIL, NO_STEAM, WATER_FULL, ENERGY_FULL, INEFFICIENT,
    NO_INLET, NO_OUTLET, EMPTY, INPUT_LIMIT, OUTPUT_LIMIT;

    public boolean alert() {
        return ordinal() > CHARGED.ordinal();
    }
}
