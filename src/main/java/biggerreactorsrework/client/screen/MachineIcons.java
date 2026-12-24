package biggerreactorsrework.client.screen;

import biggerreactorsrework.BiggerReactors;
import steelframe.api.icon.Icon;

/** Illustrated icons of the machine screens, each declared at the size of its file and drawn in its own colors. */
public final class MachineIcons {
    public static final Icon BATTERY = of("battery", 10, 16);
    public static final Icon CASE_HEAT = of("case_heat", 16, 16);
    public static final Icon CONDENSER_EXHAUST = of("condenser_exhaust", 16, 16);
    public static final Icon CONDENSER_FLOW_RATE = of("condenser_flow_rate", 16, 16);
    public static final Icon CONDENSER_INTAKE = of("condenser_intake", 16, 16);
    public static final Icon CONDENSER_TEMPERATURE = of("condenser_temperature", 16, 16);
    public static final Icon CONTROL_ROD_INSERTION = of("control_rod_insertion", 13, 16);
    public static final Icon EJECT_WASTE = of("eject_waste", 16, 16);
    public static final Icon ENERGY_GENERATION_RATE = of("energy_generation_rate", 12, 14);
    public static final Icon ENERGY_INPUT = of("energy_input", 12, 14);
    public static final Icon ENERGY_OUTPUT = of("energy_output", 12, 14);
    public static final Icon EVAPORATOR_EXHAUST = of("evaporator_exhaust", 16, 16);
    public static final Icon EVAPORATOR_FLOW_RATE = of("evaporator_flow_rate", 16, 16);
    public static final Icon EVAPORATOR_INTAKE = of("evaporator_intake", 16, 16);
    public static final Icon EVAPORATOR_TEMPERATURE = of("evaporator_temperature", 16, 16);
    public static final Icon FLOW_RATE = of("flow_rate", 16, 16);
    public static final Icon FUEL_AMOUNT = of("fuel_amount", 15, 16);
    public static final Icon FUEL_ENRICHMENT = of("fuel_enrichment", 15, 16);
    public static final Icon FUEL_HEAT = of("fuel_heat", 16, 16);
    public static final Icon FUEL_MIX = of("fuel_mix", 15, 16);
    public static final Icon FUEL_USAGE_RATE = of("fuel_usage_rate", 16, 13);
    public static final Icon REACTIVITY = of("reactivity", 16, 16);
    public static final Icon REACTOR_ACTIVITY = of("reactor_activity", 16, 12);
    public static final Icon ROTOR_EFFICIENCY = of("rotor_efficiency", 16, 16);
    public static final Icon ROTOR_SPEED = of("rotor_speed", 16, 16);
    public static final Icon TACHOMETER = of("tachometer", 16, 16);
    public static final Icon TEMPERATURE = of("temperature", 8, 16);
    public static final Icon WASTE_AMOUNT = of("waste_amount", 15, 16);
    public static final Icon DROP_INPUT = of("drop_input", 13, 16);
    public static final Icon DROP_INPUT_MASK = of("drop_input_mask", 16, 16);
    public static final Icon DROP_OUTPUT = of("drop_output", 13, 16);
    public static final Icon DROP_OUTPUT_MASK = of("drop_output_mask", 16, 16);
    public static final Icon DROP_RATE = of("drop_rate", 13, 16);
    public static final Icon DROP_RATE_MASK = of("drop_rate_mask", 16, 16);
    public static final Icon WATER_DROP = of("water_drop", 11, 16);
    public static final Icon WATER_DROP_MASK = of("water_drop_mask", 16, 16);

    private MachineIcons() {}

    /** Loads this class, so every icon is protected before the first resource load. */
    static void load() {}

    private static Icon of(String name, int width, int height) {
        return Icon.mod(BiggerReactors.modid, "textures/gui/icons/" + name + ".png", width, height).protect();
    }
}
