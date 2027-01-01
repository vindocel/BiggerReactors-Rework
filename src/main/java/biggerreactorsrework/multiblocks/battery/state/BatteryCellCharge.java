package biggerreactorsrework.multiblocks.battery.state;

import net.minecraft.util.StringRepresentable;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Block state value of a battery cell; the rule that picks it is {@link BatteryCellFlow}. */
public enum BatteryCellCharge implements StringRepresentable {
    EMPTY,
    IDLE,
    CHARGING,
    DISCHARGING;

    public static BatteryCellCharge of(BatteryCellFlow flow) {
        return values()[flow.ordinal()];
    }

    @Override
    @Nonnull
    public String getSerializedName() {
        return toString().toLowerCase(Locale.US);
    }
}
