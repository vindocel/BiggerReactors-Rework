package biggerreactorsrework.multiblocks.terminal;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TerminalRotorTest {
    @Test void ticksPerFrameFollowTheRealSpeed() {
        assertEquals(4, TerminalRotor.ticksPerFrame(18), 1e-9);
        assertEquals(8, TerminalRotor.ticksPerFrame(9), 1e-9);
        assertEquals(3, TerminalRotor.ticksPerFrame(32), 1e-9);
        assertEquals(20, TerminalRotor.ticksPerFrame(1), 1e-9);
        assertEquals(Double.POSITIVE_INFINITY, TerminalRotor.ticksPerFrame(0));
    }

    @Test void speedStepsHaveHysteresisAndLimits() {
        assertEquals(0, TerminalRotor.speedStep(0, 5));
        assertEquals(0, TerminalRotor.speedStep(Double.NaN, 5));
        assertEquals(1, TerminalRotor.speedStep(3, 0));
        assertEquals(18, TerminalRotor.speedStep(1800, 0));
        assertEquals(32, TerminalRotor.speedStep(9000, 0));
        assertEquals(18, TerminalRotor.speedStep(1855, 18));
        assertEquals(18, TerminalRotor.speedStep(1745, 18));
        assertEquals(19, TerminalRotor.speedStep(1865, 18));
        assertEquals(17, TerminalRotor.speedStep(1735, 18));
    }

    @Test void phaseAdvancesWithGameTimeOnly() {
        var rotor = new TerminalRotor();
        assertEquals(0, rotor.frame(100, 18));
        assertEquals(0, rotor.frame(102, 18));
        assertEquals(1, rotor.frame(104, 18));
        assertEquals(1, rotor.frame(104, 18), "a second terminal or call in the same frame does not move it");
        assertEquals(5, rotor.frame(120, 18));
        assertEquals(0, rotor.frame(124.5, 18));
    }

    @Test void changingSpeedKeepsThePicture() {
        var rotor = new TerminalRotor();
        rotor.frame(0, 18);
        assertEquals(2, rotor.frame(10, 18));
        assertEquals(2, rotor.frame(10, 9));
        assertEquals(2, rotor.frame(13.9, 9));
        assertEquals(3, rotor.frame(14.1, 9));
    }

    @Test void stoppedRotorFreezesOnItsPicture() {
        var rotor = new TerminalRotor();
        rotor.frame(0, 18);
        assertEquals(3, rotor.frame(12, 18));
        assertEquals(3, rotor.frame(500, 0));
        assertEquals(3, rotor.frame(502, 18));
        assertEquals(4, rotor.frame(504, 18));
    }
}
