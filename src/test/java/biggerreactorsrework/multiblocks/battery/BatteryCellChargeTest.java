package biggerreactorsrework.multiblocks.battery;

import biggerreactorsrework.multiblocks.battery.state.BatteryCellFlow;
import org.junit.jupiter.api.Test;

import static biggerreactorsrework.multiblocks.battery.state.BatteryCellFlow.*;
import static org.junit.jupiter.api.Assertions.*;

class BatteryCellChargeTest {
    @Test void flowPicksTheState() {
        assertEquals(EMPTY, of(0, 500, 0), "zero energy wins over any flow");
        assertEquals(IDLE, of(100, 0, 0));
        assertEquals(CHARGING, of(100, 500, 100));
        assertEquals(DISCHARGING, of(100, 100, 500));
        assertEquals(IDLE, of(100, 1000, 1000));
        assertEquals(IDLE, of(100, 1000, 990), "within 1% counts as balanced");
        assertEquals(CHARGING, of(100, 1000, 989));
        assertEquals(DISCHARGING, of(100, 9, 10), "small flows need to be equal to be balanced");
    }

    @Test void flowChangesWaitForTheHold() {
        var tracker = new BatteryCellFlow.Tracker();
        tracker.reset(0);
        assertEquals(EMPTY, tracker.shown());
        assertTrue(tracker.update(100, 100, 0), "leaving zero energy shows at once");
        assertEquals(CHARGING, tracker.shown());
        for (int i = 0; i < HOLD - 1; i++) assertFalse(tracker.update(100, 0, 0));
        assertEquals(CHARGING, tracker.shown(), "one tick short of the hold");
        assertTrue(tracker.update(100, 0, 0));
        assertEquals(IDLE, tracker.shown());
        for (int i = 0; i < HOLD - 1; i++) tracker.update(100, 0, 50);
        tracker.update(100, 0, 0);
        assertEquals(IDLE, tracker.shown(), "an interrupted change starts over");
        assertTrue(tracker.update(0, 0, 50), "reaching zero energy shows at once");
        assertEquals(EMPTY, tracker.shown());
    }

    @Test void assemblyStartsFromTheStoredEnergy() {
        var tracker = new BatteryCellFlow.Tracker();
        tracker.reset(500);
        assertEquals(IDLE, tracker.shown());
        tracker.reset(0);
        assertEquals(EMPTY, tracker.shown());
    }
}
