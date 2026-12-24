package biggerreactorsrework.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import steelframe.api.paint.Canvas;
import steelframe.api.style.Metrics;
import steelframe.api.style.Style;
import steelframe.api.style.Styles;
import steelframe.api.theme.StatusColor;
import steelframe.api.widget.Widget;
import steelframe.api.widget.WidgetState;

/** Input or output switch of a port, lit in a status color on both sides because neither of them means off. */
public final class DirectionToggle extends Widget<DirectionToggle> {
    /** Where the well starts after the knob of the classic switch. */
    private static final int KNOB_END = 13;

    private final BooleanSupplier output;
    private final Supplier<StatusColor> inputColor, outputColor;
    private final Runnable action;

    public DirectionToggle(BooleanSupplier output, Supplier<StatusColor> inputColor, Supplier<StatusColor> outputColor,
                           Runnable action) {
        super(Metrics.SWITCH_WIDTH, Metrics.SWITCH_HEIGHT);
        this.output = output;
        this.inputColor = inputColor;
        this.outputColor = outputColor;
        this.action = action;
    }

    @Override
    protected boolean isActive() {
        return output.getAsBoolean();
    }

    @Override
    protected void paint(Canvas c, Style style, WidgetState state, int mouseX, int mouseY) {
        style.toggle(c, x, y, state, outputColor.get());
        if (!state.active() && !state.disabled()) {
            StatusColor color = inputColor.get();
            if (style == Styles.PLAIN) {
                c.fill(x + KNOB_END, y + 1, x + Metrics.SWITCH_WIDTH - 1, y + Metrics.SWITCH_HEIGHT - 1, color.switchFill);
                return;
            }
            c.fillChrome(x + 12, y + 3, x + 20, y + 4, color.switchTop);
            c.fillChrome(x + 12, y + 4, x + 20, y + 10, color.switchFill);
            c.fillChrome(x + 12, y + 10, x + 20, y + 11, color.switchBottom);
        }
    }

    @Override
    protected boolean onPointerDown(double mouseX, double mouseY, int button, boolean doubleClick) {
        return button == InputConstants.MOUSE_BUTTON_LEFT && onActivate();
    }

    @Override
    protected boolean onActivate() {
        MachineScreen.clickSound();
        action.run();
        return true;
    }
}
