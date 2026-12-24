package biggerreactorsrework.client.screen;

import biggerreactorsrework.Config;
import biggerreactorsrework.client.GuiThemes;
import net.minecraft.core.BlockPos;
import steelframe.api.style.Style;
import steelframe.api.style.Styles;
import steelframe.api.theme.Accent;
import steelframe.api.theme.Metal;
import steelframe.api.theme.Theme;

/** Fixed colors of each machine family, taken from its casing: the metal of the frame, the selected buttons and the glass. */
public enum MachineLook {
    REACTOR(Metal.DARK_GREY, true, 0xFF3C3C3C, 0xFF6A6A6A, 0xFF50555A, 0xFFE6EAED),
    TURBINE(Metal.LIGHT_BLUE_GREY, true, 0xFF3F4F58, 0xFF7B8B94, 0xFF364853, 0xFFC9DCE6),
    HEAT_EXCHANGER(Metal.REDDISH_BROWN, true, 0xFF84492F, 0xFF84492F, 0xFF472A1E, 0xFFF2BE9E),
    BATTERY(Metal.WARM_WHITE, false, 0xFF858069, 0xFF8F8A74, 0xFF4A4738, 0xFFF1EBD2),
    INDUSTRIAL_PROCESSOR(Metal.MEDIUM_GREY, true, 0xFF454545, 0xFF787878, 0xFF565B60, 0xFFE6EAED);

    private final Metal metal;
    private final boolean sound;
    private final MachineStyle style;

    MachineLook(Metal metal, boolean sound, int selected, int selectedDark, int glass, int glassText) {
        this.metal = metal;
        this.sound = sound;
        this.style = new MachineStyle(selected, selectedDark, glass, glassText);
    }

    /** The style of the machine's screens: its own, or the classic one when the player prefers it. */
    public Style style() {
        return Config.CONFIG.ClassicInterface ? Styles.PLAIN : style;
    }

    /** The machine's own style, for art that does not follow the player's preference. */
    public Style steelframeStyle() {
        return style;
    }

    public Theme theme(boolean dark) {
        return new Theme(dark, Accent.DEFAULT, null, metal).withFixedMetal(true);
    }

    /** The look the player chose for the machine at {@code pos}. */
    public Theme theme(BlockPos pos) {
        return theme(GuiThemes.dark(pos));
    }

    public boolean hasSound() {
        return sound;
    }
}
