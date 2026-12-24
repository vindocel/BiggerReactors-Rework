package biggerreactorsrework.multiblocks.terminal;

/**
 * Added 2026-12-24: the turning rotor on the turbine terminal. The server sends the speed in steps of 100 RPM;
 * each client terminal keeps its own phase, so a change of speed never skips a picture.
 */
public final class TerminalRotor {
    public static final int FRAMES = 6, MAX_STEP = 32;
    private static final double TICKS_AT_1800 = 4, MIN_TICKS = 3, MAX_TICKS = 20;

    private double phase, lastTime = Double.NaN;

    /** Speed in steps of 100 RPM, at least 1 while turning; stays on the previous step until the speed is 0.6 steps away. */
    public static int speedStep(double rpm, int previous) {
        if (!(rpm > 0)) return 0;
        double raw = rpm / 100;
        if (previous > 0 && Math.abs(raw - previous) < 0.6) return previous;
        return (int) Math.clamp(Math.round(raw), 1, MAX_STEP);
    }

    /** Game ticks per picture for a speed step; infinite when stopped. */
    public static double ticksPerFrame(int step) {
        if (step <= 0) return Double.POSITIVE_INFINITY;
        return Math.clamp(TICKS_AT_1800 * 18 / step, MIN_TICKS, MAX_TICKS);
    }

    /** Moves the phase to the given game time (ticks plus partial tick) and returns the picture to draw. */
    public int frame(double time, int step) {
        if (Double.isNaN(lastTime) || time < lastTime) lastTime = time;
        double elapsed = time - lastTime;
        lastTime = time;
        if (elapsed > 0 && step > 0) phase = (phase + elapsed / ticksPerFrame(step)) % FRAMES;
        return Math.clamp((int) phase, 0, FRAMES - 1);
    }
}
