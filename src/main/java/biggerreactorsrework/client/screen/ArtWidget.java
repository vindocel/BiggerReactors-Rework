package biggerreactorsrework.client.screen;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import steelframe.api.paint.Canvas;
import steelframe.api.style.Style;
import steelframe.api.widget.Widget;
import steelframe.api.widget.WidgetState;

/** A read-only area of a machine screen: its own drawing, if any, and a tooltip. */
public final class ArtWidget extends Widget<ArtWidget> {
    @FunctionalInterface
    public interface Painter {
        void paint(Canvas canvas, int x, int y);
    }

    private final Painter painter;

    public ArtWidget(int width, int height, Painter painter) {
        super(width, height);
        this.painter = painter;
    }

    /** An area that only shows a tooltip. */
    public static ArtWidget area(int width, int height) {
        return new ArtWidget(width, height, (canvas, x, y) -> {});
    }

    /** Tooltip text read when shown; line breaks separate its lines. */
    public ArtWidget tip(Supplier<String> text) {
        return tooltip(() -> lines(text.get()));
    }

    public ArtWidget tip(String translationKey) {
        return tip(() -> Component.translatable(translationKey).getString());
    }

    /** Splits translated text at its line breaks. */
    public static List<Component> lines(String text) {
        return Arrays.stream(text.split("\n")).<Component>map(Component::literal).toList();
    }

    @Override
    protected void paint(Canvas canvas, Style style, WidgetState state, int mouseX, int mouseY) {
        painter.paint(canvas, x, y);
    }

    @Override
    protected boolean focusable() {
        return false;
    }
}
