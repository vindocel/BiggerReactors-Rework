package biggerreactorsrework.core.client.gui;

import static com.google.common.collect.Iterators.peekingIterator;

import com.google.common.collect.PeekingIterator;
import java.util.Arrays;
import javax.annotation.Nullable;

/** Numbers with SI prefixes, as shown by the screens, the guide and the tooltips. */
public final class RenderHelper {
    /** Each a factor of 1000 from the previous one, starting at milli-. */
    private static final String[] unitPrefixes = {"m", "", "k", "M", "G", "T", "P", "E", "Z", "Y", "R", "Q"};

    private RenderHelper() { }

    /**
     * Format a value to be human-readable.
     * See https://stackoverflow.com/a/3758880.
     *
     * @param value  The value to humanize. This should be in base units.
     * @param suffix The suffix to use/modify. If null, no suffix will appear.
     * @return A string containing the shortened value and the appropriate suffix.
     */
    public static String formatValue(double value, @Nullable String suffix) {
        return RenderHelper.formatValue(value, suffix, false);
    }

    /**
     * Format a value to be human-readable.
     * See https://stackoverflow.com/a/3758880.
     *
     * @param value            The value to humanize. This should be in base units.
     * @param suffix           The suffix to use/modify. If null, no suffix will appear.
     * @param allowMilliSuffix Which unit prefix to treat as "lowest." True uses milli-, false uses base.
     * @return A string containing the shortened value and the appropriate suffix.
     */
    public static String formatValue(double value, @Nullable String suffix, boolean allowMilliSuffix) {
        return RenderHelper.formatValue(value, 1, suffix, allowMilliSuffix);
    }

    /**
     * Format a value to be human-readable.
     * See https://stackoverflow.com/a/3758880.
     *
     * @param value            The value to humanize. This should be in base units.
     * @param precision        How many decimals to use.
     * @param suffix           The suffix to use/modify. If null, no suffix will appear.
     * @param allowMilliSuffix Which unit prefix to treat as "lowest." True uses milli-, false uses base.
     * @return A string containing the shortened value and the appropriate suffix.
     */
    public static String formatValue(double value, int precision, @Nullable String suffix, boolean allowMilliSuffix) {
        // Get the suffix iterator.
        PeekingIterator<String> suffixIter = peekingIterator(Arrays.stream(RenderHelper.unitPrefixes).iterator());

        // If the value is less than one, we can use the first suffix (milli-, must be enabled via allowMilliSuffix).
        if (Math.abs(value) < 1 && allowMilliSuffix) {
            if (suffix != null) {
                return String.format("%." + precision + "f %s", (value * 1000.0), (suffixIter.peek() + suffix));
            } else {
                return String.format("%." + precision + "f", (value * 1000.0));
            }
        }

        // If the value is less than a thousand, we can use the second suffix (base).
        suffixIter.next();
        if (Math.abs(value) < 1000) {
            if (suffix != null) {
                return String.format("%." + precision + "f %s", value, (suffixIter.peek() + suffix));
            } else {
                return String.format("%." + precision + "f", value);
            }
        }

        // If the value is larger, then we iterate and use the rest of the suffixes.
        suffixIter.next();
        while (Math.abs(value) >= 999_950 && suffixIter.hasNext()) {
            value /= 1000;
            suffixIter.next();
        }

        // Return the value and new suffix.
        if (suffix != null) {
            // Append the suffix.
            return String.format("%." + precision + "f %s", (value / 1000.0), (suffixIter.peek() + suffix));
        } else {
            // Do not append the suffix.
            return String.format("%." + precision + "f", (value / 1000.0));
        }
    }
}
