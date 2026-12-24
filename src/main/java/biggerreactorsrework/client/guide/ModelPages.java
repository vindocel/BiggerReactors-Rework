package biggerreactorsrework.client.guide;

import net.minecraft.network.chat.Component;
import steelframe.api.guide.GuideContext;
import steelframe.api.guide.GuideElement;
import steelframe.api.guide.GuideSpread;
import steelframe.api.guide.GuideStructure;
import steelframe.api.guide.Guides;
import steelframe.api.paint.Canvas;

import java.util.List;

/** A machine on facing pages: the 3D model under its title, and its parts. */
record ModelPages(Component title, GuideStructure structure) implements GuideSpread {
    private static final int TITLE = 18;

    @Override
    public List<GuideElement> pages(int pageHeight) {
        return List.of(new Model(title, Guides.structureViewer(structure, pageHeight - TITLE)),
                new Parts(Guides.structureParts(structure), pageHeight));
    }

    private record Model(Component title, GuideElement viewer) implements GuideElement {
        @Override
        public int height(GuideContext guide, int width) {
            return TITLE + viewer.height(guide, width);
        }

        @Override
        public void render(GuideContext guide, Canvas canvas, int x, int y, int width, int mx, int my) {
            guide.fittedText(canvas, title, x, y + 2, width, GuideArt.HEADING, false);
            canvas.fill(x, y + 12, x + width, y + 13, GuideArt.RULE);
            viewer.render(guide, canvas, x, y + TITLE, width, mx, my);
        }

        @Override
        public boolean click(GuideContext guide, double mx, double my, int x, int y, int width, int button) {
            return viewer.click(guide, mx, my, x, y + TITLE, width, button);
        }

        @Override
        public boolean drag(GuideContext guide, double dx, double dy) {
            return viewer.drag(guide, dx, dy);
        }

        @Override
        public boolean scroll(GuideContext guide, double mx, double my, int x, int y, int width, double amount) {
            return my >= y + TITLE && viewer.scroll(guide, mx, my, x, y + TITLE, width, amount);
        }

        @Override
        public void release() {
            viewer.release();
        }
    }

    /** The parts list, which scrolls where the page is shorter than it. */
    private static final class Parts implements GuideElement {
        private static final int STEP = 24;
        private final GuideElement list;
        private final int height;
        private int scroll;

        Parts(GuideElement list, int height) {
            this.list = list;
            this.height = height;
        }

        @Override
        public int height(GuideContext guide, int width) {
            return height;
        }

        private int hidden(GuideContext guide, int width) {
            return Math.max(0, list.height(guide, width) - height);
        }

        @Override
        public void render(GuideContext guide, Canvas canvas, int x, int y, int width, int mx, int my) {
            int hidden = hidden(guide, width);
            if (hidden == 0) {
                list.render(guide, canvas, x, y, width, mx, my);
                return;
            }
            scroll = Math.min(scroll, hidden);
            canvas.clip(x, y, width, height, () -> list.render(guide, canvas, x, y - scroll, width - 4, mx, my));
            int thumb = Math.max(8, height * height / (height + hidden)), top = y + (height - thumb) * scroll / hidden;
            canvas.fill(x + width - 2, y, x + width, y + height, GuideArt.TINT);
            canvas.fill(x + width - 2, top, x + width, top + thumb, GuideArt.RULE);
        }

        @Override
        public boolean scroll(GuideContext guide, double mx, double my, int x, int y, int width, double amount) {
            int hidden = hidden(guide, width);
            if (hidden == 0) return false;
            scroll = Math.clamp(scroll - (int) Math.signum(amount) * STEP, 0, hidden);
            return true;
        }
    }
}
