package biggerreactorsrework.multiblocks.terminal;

import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * Added 2026-12-23: the screen of a multiblock terminal, sent to every client that sees the block.
 * Gauges are whole screen pixels, so a client only hears about changes it can draw. Their order belongs to each machine.
 */
public record TerminalDisplay(TerminalStatus status, boolean liquid, List<Integer> gauges) {
    public static final TerminalDisplay EMPTY = new TerminalDisplay(TerminalStatus.OFF, false, List.of());

    public TerminalDisplay {
        gauges = List.copyOf(gauges);
    }

    public static TerminalDisplay of(TerminalStatus status, boolean liquid, Integer... gauges) {
        return new TerminalDisplay(status, liquid, List.of(gauges));
    }

    /** Missing values are drawn empty. */
    public int gauge(int index) {
        return index < gauges.size() ? gauges.get(index) : 0;
    }

    /** Any amount lights one pixel and only the full amount lights all of them. */
    public static int pixels(double amount, double capacity, int size) {
        if (!(amount > 0) || !(capacity > 0)) return 0;
        return amount >= capacity ? size : Math.clamp((int) (amount / capacity * size), 1, size - 1);
    }

    /** Lights the pixel that contains the value, for scales whose colors mark ranges. */
    public static int reading(double value, double maximum, int size) {
        return value > 0 && maximum > 0 ? Math.clamp((int) Math.ceil(value / maximum * size), 1, size) : 0;
    }

    /** Kept apart so the record itself does not need the game classes. */
    public static final class Tags {
        private Tags() {
        }

        public static CompoundTag save(TerminalDisplay display) {
            var tag = new CompoundTag();
            tag.putInt("status", display.status().ordinal());
            tag.putBoolean("liquid", display.liquid());
            tag.putIntArray("gauges", display.gauges().stream().mapToInt(Integer::intValue).toArray());
            return tag;
        }

//? if =26.1.2 || =26.3 {
        public static TerminalDisplay load(CompoundTag tag) {
            return load(tag.getIntOr("status", 0), tag.getBooleanOr("liquid", false), tag.getIntArray("gauges").orElseGet(() -> new int[0]));
        }
//?} else if =1.21.1 {
/*        public static TerminalDisplay load(CompoundTag tag) {
            return load(tag.getInt("status"), tag.getBoolean("liquid"), tag.getIntArray("gauges"));
        }
*/
//?}

        private static TerminalDisplay load(int status, boolean liquid, int[] gauges) {
            var known = TerminalStatus.values();
            return new TerminalDisplay(status >= 0 && status < known.length ? known[status] : TerminalStatus.OFF, liquid,
                    Arrays.stream(gauges).map(value -> Math.clamp(value, 0, 32)).boxed().toList());
        }
    }
}
