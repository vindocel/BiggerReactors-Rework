package biggerreactorsrework.machine.state;

import net.minecraft.nbt.CompoundTag;

/**
 * Added 2026-12-23: what the Industrial Processor shows in the world, sent to every client that sees the block.
 * Levels go from 0 to {@link #FULL}; ids are empty when there is nothing to show.
 * {@code duration} is the length of the running process in ticks, 0 when stopped, and {@code phase} is the game time at which it began, modulo the duration: both stay the same from one item to the next, so clients follow the work without new packets.
 */
public record ProcessorDisplay(Status status, String input, int inputLevel, String output, int outputLevel,
                               String item, int itemLevel, String product, int productLevel, String missing, int duration, int phase) {
    public enum Status {
        OFF, IDLE, NO_FLUID, OUTPUT_FULL, WORKING;

        public static Status of(String condition) {
            return switch (condition) {
                case "working" -> WORKING;
                case "no_water" -> NO_FLUID;
                case "output_full" -> OUTPUT_FULL;
                case "no_energy" -> OFF;
                default -> IDLE;
            };
        }
    }

    public static final int FULL = 200;
    public static final ProcessorDisplay EMPTY = new ProcessorDisplay(Status.OFF, "", 0, "", 0, "", 0, "", 0, "", 0, 0);

    /** Any stored amount is at least one step, and only a full store reaches {@link #FULL}. */
    public static int level(long amount, long capacity) {
        if (amount <= 0 || capacity <= 0) return 0;
        if (amount >= capacity) return FULL;
        return (int) Math.clamp(amount * FULL / capacity, 1L, FULL - 1L);
    }

    /** Whole pixels of a gauge {@code height} pixels tall. */
    public static int pixels(int level, int height) {
        if (level <= 0) return 0;
        return level >= FULL ? height : Math.clamp(level * height / FULL, 1, height - 1);
    }

    public static int phase(long gameTime, int progress, int duration) {
        return duration <= 0 ? 0 : (int) Math.floorMod(gameTime - progress, (long) duration);
    }

    /** Completed fraction of the running process at this game time. */
    public float progress(long gameTime, float partialTick) {
        return duration <= 0 ? 0 : Math.min(1, (Math.floorMod(gameTime - phase, (long) duration) + partialTick) / duration);
    }

    /** Kept apart so the record itself does not need the game classes. */
    public static final class Tags {
        private Tags() {}

        public static CompoundTag save(ProcessorDisplay display) {
            var tag = new CompoundTag();
            tag.putInt("status", display.status().ordinal());
            tag.putString("input", display.input());
            tag.putInt("inputLevel", display.inputLevel());
            tag.putString("output", display.output());
            tag.putInt("outputLevel", display.outputLevel());
            tag.putString("item", display.item());
            tag.putInt("itemLevel", display.itemLevel());
            tag.putString("product", display.product());
            tag.putInt("productLevel", display.productLevel());
            tag.putString("missing", display.missing());
            tag.putInt("duration", display.duration());
            tag.putInt("phase", display.phase());
            return tag;
        }

        public static ProcessorDisplay load(CompoundTag tag) {
            return new ProcessorDisplay(Status.values()[Math.clamp(number(tag, "status"), 0, Status.values().length - 1)],
                    text(tag, "input"), level(tag, "inputLevel"), text(tag, "output"), level(tag, "outputLevel"),
                    text(tag, "item"), level(tag, "itemLevel"), text(tag, "product"), level(tag, "productLevel"), text(tag, "missing"),
                    Math.max(0, number(tag, "duration")), number(tag, "phase"));
        }

        private static int level(CompoundTag tag, String key) {
            return Math.clamp(number(tag, key), 0, FULL);
        }

//? if =26.1.2 || =26.3 {
        private static int number(CompoundTag tag, String key) {
            return tag.getIntOr(key, 0);
        }

        private static String text(CompoundTag tag, String key) {
            return tag.getStringOr(key, "");
        }
//?} else if =1.21.1 {
/*        private static int number(CompoundTag tag, String key) {
            return tag.getInt(key);
        }

        private static String text(CompoundTag tag, String key) {
            return tag.getString(key);
        }
*/
//?}
    }
}
