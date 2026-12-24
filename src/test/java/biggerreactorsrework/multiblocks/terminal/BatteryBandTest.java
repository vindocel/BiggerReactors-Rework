package biggerreactorsrework.multiblocks.terminal;

import org.junit.jupiter.api.Test;
import static biggerreactorsrework.multiblocks.terminal.TerminalRules.*;
import static org.junit.jupiter.api.Assertions.*;

class BatteryBandTest {
    @Test void bandsFollowTheCharge() {
        assertEquals(BATTERY_BLUE, batteryBand(0.85, -1));
        assertEquals(BATTERY_BLUE, batteryBand(0.61, -1));
        assertEquals(BATTERY_YELLOW, batteryBand(0.60, -1));
        assertEquals(BATTERY_YELLOW, batteryBand(0.50, -1));
        assertEquals(BATTERY_YELLOW, batteryBand(0.25, -1));
        assertEquals(BATTERY_RED, batteryBand(0.249, -1));
        assertEquals(BATTERY_RED, batteryBand(0, -1));
    }

    @Test void bandsWaitForTheMarginBeforeChanging() {
        assertEquals(BATTERY_BLUE, batteryBand(0.59, BATTERY_BLUE));
        assertEquals(BATTERY_YELLOW, batteryBand(0.57, BATTERY_BLUE));
        assertEquals(BATTERY_YELLOW, batteryBand(0.615, BATTERY_YELLOW));
        assertEquals(BATTERY_BLUE, batteryBand(0.63, BATTERY_YELLOW));
        assertEquals(BATTERY_YELLOW, batteryBand(0.235, BATTERY_YELLOW));
        assertEquals(BATTERY_RED, batteryBand(0.22, BATTERY_YELLOW));
        assertEquals(BATTERY_RED, batteryBand(0.26, BATTERY_RED));
        assertEquals(BATTERY_YELLOW, batteryBand(0.28, BATTERY_RED));
        assertEquals(BATTERY_RED, batteryBand(0.05, BATTERY_BLUE), "a big jump goes straight to its band");
        assertEquals(BATTERY_BLUE, batteryBand(0.95, BATTERY_RED));
    }

    @Test void onlyARedBatteryThatKeepsLosingEnergyBlinks() {
        int ticks = 0;
        for (int i = 0; i < TerminalMonitor.HOLD - 1; i++) ticks = batteryDrainTicks(ticks, 10, 20);
        assertFalse(batteryDraining(BATTERY_RED, ticks), "one tick short of the hold");
        ticks = batteryDrainTicks(ticks, 10, 20);
        assertTrue(batteryDraining(BATTERY_RED, ticks));
        assertFalse(batteryDraining(BATTERY_YELLOW, ticks));
        assertFalse(batteryDraining(BATTERY_BLUE, ticks));
        assertEquals(0, batteryDrainTicks(ticks, 20, 20), "balanced flow is not a loss");
        assertEquals(0, batteryDrainTicks(ticks, 30, 20), "charging is not a loss");
        assertEquals(1, batteryDrainTicks(0, 0, 1), "any loss counts");
    }
}
