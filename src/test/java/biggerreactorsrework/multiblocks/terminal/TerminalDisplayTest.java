package biggerreactorsrework.multiblocks.terminal;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TerminalDisplayTest {
    @Test void gaugesOnlyLookEmptyOrFullAtTheRealLimits() {
        assertEquals(0, TerminalDisplay.pixels(0, 1000, 9));
        assertEquals(1, TerminalDisplay.pixels(1, 1000, 9));
        assertEquals(4, TerminalDisplay.pixels(500, 1000, 9));
        assertEquals(8, TerminalDisplay.pixels(999, 1000, 9));
        assertEquals(9, TerminalDisplay.pixels(1000, 1000, 9));
        assertEquals(9, TerminalDisplay.pixels(1500, 1000, 9));
        assertEquals(0, TerminalDisplay.pixels(5, 0, 9));
        assertEquals(0, TerminalDisplay.pixels(Double.NaN, 10, 9));
        assertEquals(8, TerminalDisplay.pixels(Long.MAX_VALUE * 0.95, Long.MAX_VALUE, 9));
    }

    @Test void chargeRisesWithStoredEnergy() {
        int last = 0;
        for (int stored = 0; stored <= 100; stored++) {
            int pixels = TerminalDisplay.pixels(stored, 100, 9);
            assertTrue(pixels == last || pixels == last + 1);
            last = pixels;
        }
        assertEquals(9, last);
    }

    /** Rows 4 and 8 of the speed gauge are green, row 9 is red. */
    @Test void speedReadingReachesTheColorOfItsRange() {
        for (double rpm : new double[]{900, 950}) assertEquals(4, TerminalDisplay.reading(rpm, 2200, 9));
        for (double rpm : new double[]{1800, 1850, 1900}) assertEquals(8, TerminalDisplay.reading(rpm, 2200, 9));
        assertEquals(9, TerminalDisplay.reading(2200, 2200, 9));
        assertEquals(1, TerminalDisplay.reading(1, 2200, 9));
        assertEquals(0, TerminalDisplay.reading(0, 2200, 9));
    }

    @Test void reactorReportsWhatStopsItBeforeWhatItWastes() {
        assertEquals(TerminalStatus.NO_FUEL, TerminalRules.reactor(0, true, 1, 1, 9000, 1000, 10000));
        assertEquals(TerminalStatus.RODS_CLOSED, TerminalRules.reactor(5, true, 1, 1, 9000, 1000, 10000));
        assertEquals(TerminalStatus.NO_COOLANT, TerminalRules.reactor(5, false, 1, 1, 9000, 1000, 10000));
        assertEquals(TerminalStatus.OUTPUT_LOST, TerminalRules.reactor(5, false, 0, 1, 9000, 1000, 10000));
        assertEquals(TerminalStatus.WASTE, TerminalRules.reactor(5, false, 0, 0, 3500, 1000, 10000));
        assertNull(TerminalRules.reactor(5, false, 0, 0, 3499, 1000, 10000));
        assertNull(TerminalRules.reactor(5, false, 0, 0, 1000, 1000, 1000));
    }

    @Test void exchangerReportsTheTankThatStopsIt() {
        assertEquals(TerminalStatus.NO_CONTACT, TerminalRules.exchanger(false, false, 0, 100, 10, 0, 100, 10));
        assertNull(TerminalRules.exchanger(false, true, 0, 100, 10, 0, 100, 10));
        assertEquals(TerminalStatus.NO_HOT_FLUID, TerminalRules.exchanger(false, true, 9, 100, 10, 50, 100, 10));
        assertEquals(TerminalStatus.NO_WATER, TerminalRules.exchanger(false, true, 50, 100, 10, 9, 100, 10));
        assertEquals(TerminalStatus.STEAM_FULL, TerminalRules.exchanger(false, true, 50, 100, 10, 50, 9, 10));
        assertEquals(TerminalStatus.COOLED_FULL, TerminalRules.exchanger(false, true, 50, 9, 10, 50, 100, 10));
        assertNull(TerminalRules.exchanger(true, true, 0, 100, 10, 50, 100, 10));
        assertNull(TerminalRules.exchanger(false, true, 50, 100, 10, 50, 100, 10));
    }

    @Test void turbineReportsStopsLossesAndSettledInefficiency() {
        assertEquals(TerminalStatus.NO_STEAM, TerminalRules.turbine(true, 0, 100, 0, true, false, true, 0));
        assertEquals(TerminalStatus.NO_STEAM, TerminalRules.turbine(true, 0, 0, 50, true, false, true, 0));
        assertEquals(TerminalStatus.WATER_FULL, TerminalRules.turbine(true, 0, 100, 50, true, false, true, 0));
        assertEquals(TerminalStatus.NO_COIL, TerminalRules.turbine(false, 100, 100, 50, false, true, true, 1));
        assertEquals(TerminalStatus.ENERGY_FULL, TerminalRules.turbine(true, 100, 100, 50, false, true, true, 0.5));
        assertEquals(TerminalStatus.INEFFICIENT, TerminalRules.turbine(true, 100, 100, 50, false, false, true, 0.89));
        assertNull(TerminalRules.turbine(true, 100, 100, 50, false, false, false, 0.5));
        assertNull(TerminalRules.turbine(true, 100, 100, 50, false, false, true, 0.9));
    }

    @Test void batteryReportsPortsChargeAndLimits() {
        assertEquals(TerminalStatus.NO_INLET, TerminalRules.battery(0, 2, 0, 100, 0, 0, 10));
        assertEquals(TerminalStatus.NO_OUTLET, TerminalRules.battery(2, 0, 0, 100, 0, 0, 10));
        assertEquals(TerminalStatus.EMPTY, TerminalRules.battery(1, 1, 0, 100, 0, 0, 10));
        assertEquals(TerminalStatus.CHARGED, TerminalRules.battery(1, 1, 100, 100, 0, 0, 10));
        assertEquals(TerminalStatus.INPUT_LIMIT, TerminalRules.battery(1, 1, 50, 100, 10, 10, 10));
        assertEquals(TerminalStatus.OUTPUT_LIMIT, TerminalRules.battery(1, 1, 50, 100, 9, 10, 10));
        assertNull(TerminalRules.battery(1, 1, 50, 100, 9, 9, 10));
        assertFalse(TerminalStatus.CHARGED.alert());
        assertTrue(TerminalStatus.NO_FUEL.alert());
    }

    @Test void alertsNeedToLastAndDoNotFlicker() {
        var monitor = new TerminalMonitor();
        for (int tick = 1; tick < TerminalMonitor.HOLD; tick++) assertEquals(TerminalStatus.ACTIVE, monitor.observe(true, TerminalStatus.NO_STEAM));
        assertEquals(TerminalStatus.NO_STEAM, monitor.observe(true, TerminalStatus.NO_STEAM));
        for (int tick = 0; tick < 200; tick++) assertEquals(TerminalStatus.NO_STEAM, monitor.observe(true, tick % 2 == 0 ? null : TerminalStatus.NO_STEAM));
        assertEquals(TerminalStatus.IDLE, monitor.observe(false, null));
        assertEquals(TerminalStatus.ACTIVE, monitor.observe(true, null));
    }
}
