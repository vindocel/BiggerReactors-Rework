package biggerreactorsrework.machine;

import biggerreactorsrework.machine.state.ProcessorDisplay;
import biggerreactorsrework.machine.state.SmoothedLevel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProcessorDisplayTest {
    @Test void onlyRealLimitsLookEmptyOrFull() {
        assertEquals(0, ProcessorDisplay.level(0, 5000));
        assertEquals(1, ProcessorDisplay.level(1, 5000));
        assertEquals(100, ProcessorDisplay.level(2500, 5000));
        assertEquals(ProcessorDisplay.FULL - 1, ProcessorDisplay.level(4999, 5000));
        assertEquals(ProcessorDisplay.FULL, ProcessorDisplay.level(5000, 5000));
        assertEquals(0, ProcessorDisplay.level(10, 0));
        assertEquals(ProcessorDisplay.FULL / 2, ProcessorDisplay.level(Integer.MAX_VALUE / 2 + 1, Integer.MAX_VALUE));
        assertEquals(0, ProcessorDisplay.pixels(0, 10));
        assertEquals(1, ProcessorDisplay.pixels(1, 10));
        assertEquals(5, ProcessorDisplay.pixels(100, 10));
        assertEquals(9, ProcessorDisplay.pixels(ProcessorDisplay.FULL - 1, 10));
        assertEquals(10, ProcessorDisplay.pixels(ProcessorDisplay.FULL, 10));
    }

    @Test void arrowFollowsTheProcessWithoutNewData() {
        int phase = ProcessorDisplay.phase(1_003, 3, 20);
        for (int progress = 0; progress < 20; progress++) assertEquals(phase, ProcessorDisplay.phase(1_000 + progress, progress, 20));
        assertEquals(phase, ProcessorDisplay.phase(1_020, 0, 20));
        var display = new ProcessorDisplay(ProcessorDisplay.Status.WORKING, "", 0, "", 0, "", 0, "", 0, "", 20, phase);
        assertEquals(0, display.progress(1_000, 0));
        assertEquals(0.5f, display.progress(1_010, 0));
        assertEquals(0.975f, display.progress(1_019, 0.5f), 1e-6f);
        assertEquals(0, display.progress(1_020, 0));
        assertEquals(0, ProcessorDisplay.EMPTY.progress(1_010, 0.5f));
    }

    @Test void drawnLevelEasesAndRestartsWithAnotherFluid() {
        var level = new SmoothedLevel();
        assertEquals(50, level.update("minecraft:water", 50, 0));
        float eased = level.update("minecraft:water", 100, 100_000_000L);
        assertTrue(eased > 50 && eased < 100);
        assertEquals(100, level.update("minecraft:water", 100, 60_000_000_000L), 1);
        assertEquals(20, level.update("minecraft:lava", 20, 60_000_000_001L));
    }
}
