package biggerreactorsrework.client.guide;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideContext;
import steelframe.api.guide.GuideElement;
import steelframe.api.guide.GuideSpread;
import steelframe.api.paint.Canvas;

import java.util.ArrayList;
import java.util.List;

/** A table whose headers explain themselves and whose names show the item they stand for. */
record GuideTable(List<Component> headers, List<List<Component>> tips, float[] columns, List<Row> rows) implements GuideElement {
    private static final int ROW = 11;
    /** A table up to this long fits any page; longer ones take pages of their own. */
    private static final int SHORT = 12;

    /** A text, with the item or fluid shown large while it is hovered. */
    record Cell(Component text, ItemStack item, FluidStack fluid) {
        static Cell of(Component text) { return new Cell(text, ItemStack.EMPTY, FluidStack.EMPTY); }

        static Cell of(FluidStack fluid) { return new Cell(fluid.getHoverName(), ItemStack.EMPTY, fluid); }
    }

    record Row(Cell... cells) { }

    boolean fitsAnyPage() {
        return rows.size() <= SHORT;
    }

    GuideSpread pages() {
        return pageHeight -> {
            int perPage = Math.max(1, (pageHeight - 1) / ROW - 1);
            var pages = new ArrayList<GuideElement>();
            for (int from = 0; from < rows.size(); from += perPage)
                pages.add(new GuideTable(headers, tips, columns, rows.subList(from, Math.min(rows.size(), from + perPage))));
            return pages;
        };
    }

    @Override
    public int height(GuideContext guide, int width) {
        return (rows.size() + 1) * ROW + 3;
    }

    @Override
    public void render(GuideContext guide, Canvas canvas, int x, int y, int width, int mx, int my) {
        int[] starts = new int[columns.length + 1];
        float total = 0, before = 0;
        for (float column : columns) total += column;
        for (int i = 0; i < columns.length; i++) {
            starts[i] = x + Math.round(before / total * width);
            before += columns[i];
        }
        starts[columns.length] = x + width;
        canvas.fill(x, y, x + width, y + ROW, 0x3378AC32);
        for (int c = 0; c < columns.length; c++) {
            int w = starts[c + 1] - starts[c];
            guide.fittedText(canvas, headers.get(c), starts[c] + 2, y + 2, w - 3, GuideArt.HEADING, false);
            if (GuideArt.over(mx, my, starts[c], y, w, ROW) && !tips.get(c).isEmpty()) GuideArt.tooltip(guide, canvas, tips.get(c), mx, my);
        }
        for (int r = 0; r < rows.size(); r++) {
            int ry = y + (r + 1) * ROW;
            if (r % 2 == 1) canvas.fill(x, ry, x + width, ry + ROW, GuideArt.TINT);
            var row = rows.get(r);
            for (int c = 0; c < columns.length; c++) {
                int w = starts[c + 1] - starts[c];
                var cell = row.cells()[c];
                guide.fittedText(canvas, cell.text(), starts[c] + 2, ry + 2, w - 3, c == 0 ? GuideArt.HEADING : GuideArt.BODY, false);
                if (!GuideArt.over(mx, my, starts[c], ry, w, ROW)) continue;
                if (!cell.item().isEmpty() || !cell.fluid().isEmpty()) GuideEvents.reference(cell.text(), cell.item(), cell.fluid());
            }
        }
        int end = y + (rows.size() + 1) * ROW;
        canvas.fill(x, end, x + width, end + 1, GuideArt.RULE);
    }
}
