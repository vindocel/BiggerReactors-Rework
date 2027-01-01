package biggerreactorsrework.multiblocks.battery.state;

/**
 * What the cells of an assembled battery show: empty bars at zero energy, rising bars while more energy enters than
 * leaves, falling bars while more leaves than enters, and twinkling bars otherwise.
 */
public enum BatteryCellFlow {
    EMPTY,
    IDLE,
    CHARGING,
    DISCHARGING;

    /** Ticks a new flow must last before the cells follow it, so a fluctuating flow does not flicker. */
    public static final int HOLD = 20;

    /** Input and output within 1% of the larger one count as balanced. */
    public static BatteryCellFlow of(long stored, long input, long output) {
        if (stored <= 0) return EMPTY;
        long margin = Math.max(input, output) / 100;
        if (Math.abs(input - output) <= margin) return IDLE;
        return input > output ? CHARGING : DISCHARGING;
    }

    /** Reaching or leaving zero energy shows at once; other changes wait for {@link #HOLD} ticks. */
    public static final class Tracker {
        private BatteryCellFlow shown = EMPTY;
        private BatteryCellFlow pending = EMPTY;
        private int ticks;

        public BatteryCellFlow shown() {
            return shown;
        }

        public void reset(long stored) {
            shown = pending = stored > 0 ? IDLE : EMPTY;
            ticks = 0;
        }

        /** Returns true when the shown state changed. */
        public boolean update(long stored, long input, long output) {
            BatteryCellFlow target = of(stored, input, output);
            if (target == shown) {
                pending = shown;
                ticks = 0;
                return false;
            }
            if (target == EMPTY || shown == EMPTY) return show(target);
            if (target != pending) {
                pending = target;
                ticks = 0;
            }
            return ++ticks >= HOLD && show(target);
        }

        private boolean show(BatteryCellFlow target) {
            shown = pending = target;
            ticks = 0;
            return true;
        }
    }
}
