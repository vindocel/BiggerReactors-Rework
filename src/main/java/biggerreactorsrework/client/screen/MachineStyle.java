package biggerreactorsrework.client.screen;

import javax.annotation.Nullable;
import steelframe.api.icon.Icon;
import steelframe.api.paint.Canvas;
import steelframe.api.style.Style;
import steelframe.api.style.Styles;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.WidgetState;

/**
 * The Steelframe style in the tones of the machine's frame: selected buttons, one tone for each look, and glass
 * displays and fields with their text.
 */
record MachineStyle(int selected, int selectedDark, int glass, int glassText) implements Style {
    private static final Style BASE = Styles.STEELFRAME;
    /** Slate of the library's idle buttons. */
    private static final int IDLE = 0xFF69767E;

    @Override
    public void button(Canvas c, int x, int y, int width, int height, WidgetState state) {
        BASE.button(c, x, y, width, height, state);
        if (state.active() && !state.disabled()) c.fill(x + 2, y + 2, x + width - 2, y + height - 2, fill(c, state));
    }

    private int fill(Canvas c, WidgetState state) {
        int tone = !state.active() ? c.theme().chrome(IDLE) : c.theme().dark() ? selectedDark : selected;
        return state.showsPress() ? pressed(tone) : tone;
    }

    @Override
    public void display(Canvas c, int x, int y, int width, int height) {
        BASE.display(c, x, y, width, height);
        paintGlass(c, x, y, width, height);
    }

    @Override
    public int displayText(Canvas c) {
        return glassText;
    }

    @Override
    public int displayLabel(Canvas c) {
        return shade(glassText, 0.65F);
    }

    /** The inside of the glass: a dark rim, lighter toward the bottom, with a faint diagonal reflection. */
    private void paintGlass(Canvas c, int x, int y, int width, int height) {
        int left = x + 2, top = y + 2, right = x + width - 2, rows = height - 4;
        c.fill(x + 1, y + 1, x + width - 1, y + height - 1, shade(glass, 0.42F));
        for (int row = 0; row < rows; row++) c.fill(left, top + row, right, top + row + 1, glassRow(row, rows));
        int start = rows * 3 / 5;
        for (int column = 0; column < start * 2 && left + column < right; column++) {
            int row = start - column / 2;
            c.fill(left + column, top + row, left + column + 1, top + row + 2, shade(glassRow(row, rows), 1.3F));
        }
    }

    private int glassRow(int row, int rows) {
        return shade(glass, rows < 2 ? 1 : 0.5F + 0.5F * row / (rows - 1));
    }

    private static int shade(int argb, float factor) {
        return 0xFF000000 | Math.min(255, (int) ((argb >> 16 & 255) * factor)) << 16
                | Math.min(255, (int) ((argb >> 8 & 255) * factor)) << 8 | Math.min(255, (int) ((argb & 255) * factor));
    }

    /** One step darker, as the library shades its own buttons. */
    private static int pressed(int argb) {
        return 0xFF000000 | Math.max(0, (argb >> 16 & 255) - 15) << 16 | Math.max(0, (argb >> 8 & 255) - 15) << 8
                | Math.max(0, (argb & 255) - 15);
    }

    @Override
    public int buttonLabel(Canvas c, WidgetState state, int requested) {
        return BASE.buttonLabel(c, state, requested);
    }

    @Override
    public int iconTint(Canvas c, WidgetState state, Icon icon) {
        return BASE.iconTint(c, state, icon);
    }

    @Override
    public void focusRing(Canvas c, int x, int y, int width, int height, WidgetState state) {
        BASE.focusRing(c, x, y, width, height, state);
    }

    @Override
    public void toggle(Canvas c, int x, int y, WidgetState state, @Nullable StatusColor status) {
        BASE.toggle(c, x, y, state, status);
    }

    @Override
    public void selector(Canvas c, int x, int y, int cells, int height, int selectedCell, @Nullable int[] lit,
                         int hoveredCell, WidgetState state) {
        BASE.selector(c, x, y, cells, height, selectedCell, lit, hoveredCell, state);
    }

    @Override
    public void slider(Canvas c, int x, int y, int width, double fraction, WidgetState state) {
        BASE.slider(c, x, y, width, fraction, state);
    }

    @Override
    public void field(Canvas c, int x, int y, int width, int height, WidgetState state) {
        BASE.field(c, x, y, width, height, state);
        paintGlass(c, x, y, width, height);
        if (state.disabled()) c.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0x55000000);
    }

    @Override
    public void gauge(Canvas c, int x, int y, int width, int height, double fraction, int argb, int idleArgb) {
        BASE.gauge(c, x, y, width, height, fraction, argb, idleArgb);
    }

    @Override
    public void listRow(Canvas c, int x, int y, int width, int height, int argb, WidgetState state) {
        BASE.listRow(c, x, y, width, height, argb, state);
    }
}
