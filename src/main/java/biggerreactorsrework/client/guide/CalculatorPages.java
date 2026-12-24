package biggerreactorsrework.client.guide;

import biggerreactorsrework.calculator.CalculationResult;
import biggerreactorsrework.calculator.CalculationStatus;
import biggerreactorsrework.calculator.CalculatorCatalog;
import biggerreactorsrework.calculator.CalculatorRequest;
import biggerreactorsrework.calculator.Route;
import biggerreactorsrework.client.calculator.CalculatorClient;
import biggerreactorsrework.client.calculator.CalculatorLibrary;
import biggerreactorsrework.client.deps.RecipeViewerData;
import biggerreactorsrework.client.screen.MachineArt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.1 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.guide.GuideContext;
import steelframe.api.guide.GuideElement;
import steelframe.api.guide.GuideStructure;
import steelframe.api.guide.Guides;
import steelframe.api.paint.Canvas;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static biggerreactorsrework.client.guide.CalculatorReport.t;

/**
 * The calculator on an open spread. Left page: the tabs New calculation, Recent and Saved, with the form or a list;
 * in the layout view, the parts legend and the ports. Right page: progress, the result with its sections, or the
 * 3D layout of a machine or of the whole plant. All state lives in {@link CalculatorSession}.
 */
final class CalculatorPages {
    private static final int TAB_H = 14, ROW_H = 24, FIELD_H = 14, BUTTON_H = 14;

    private CalculatorPages() { }

    static List<GuideElement> pages(int pageHeight) {
        return List.of(new Left(pageHeight), new Right(pageHeight));
    }

    /** A persistence error in full above {@code bottom}; returns its height. */
    private static int persistenceNotice(GuideContext guide, Canvas canvas, int x, int bottom, int width) {
        var library = CalculatorLibrary.get();
        if (!library.readOnly() && !library.writeFailed()) return 0;
        var lines = guide.font().split(t(library.readOnly() ? "library.read_only" : "library.write_failed"), width);
        int height = lines.size() * GuideArt.LINE + 2;
        for (int i = 0; i < lines.size(); i++)
            canvas.text(lines.get(i), x, bottom - height + i * GuideArt.LINE, CalculatorReport.ERROR);
        return height;
    }

    // ------------------------------------------------------------------ form helpers

    /** Whole number typed by the player, null with a reason key otherwise. Group separators of the game language are accepted when consistent. */
    record Parsed(long value, @Nullable String error) { }

    static Parsed parse(String text) {
        String compact = text.replace(" ", "").replace(" ", "").replace(" ", "").replace("_", "").replace("'", "");
        if (compact.isEmpty()) return new Parsed(0, "target.empty");
        char group = java.text.DecimalFormatSymbols.getInstance(CalculatorReport.locale()).getGroupingSeparator();
        String digits = compact;
        if (compact.indexOf(group) >= 0) {
            if (!compact.matches("\\d{1,3}(" + java.util.regex.Pattern.quote(String.valueOf(group)) + "\\d{3})+")) return new Parsed(0, "target.invalid");
            digits = compact.replace(String.valueOf(group), "");
        }
        if (!digits.matches("\\d+")) return new Parsed(0, "target.invalid");
        if (digits.length() > 10) return new Parsed(0, "target.range");
        long value = Long.parseLong(digits);
        if (value < 1 || value > CalculatorRequest.MAX_TARGET) return new Parsed(0, "target.range");
        return new Parsed(value, null);
    }

    private static EditBox field(GuideContext guide) {
        if (CalculatorSession.target == null) {
            var box = new EditBox(guide.font(), 0, 0, 10, FIELD_H, t("target"));
            box.setMaxLength(20);
            box.setBordered(false);
            box.setTextColor(0xFFE0E0E0);
            box.setResponder(text -> CalculatorSession.formChanged());
            CalculatorSession.target = box;
        }
        return CalculatorSession.target;
    }

    /** Selector kinds: moderator, coolant, coil, fuel. */
    private static final int MODERATOR = 0, COOLANT = 1, COIL = 2, FUEL = 3;
    private static final String[] KIND_LABELS = {"moderator", "coolant", "coil", "fuel"};
    private static final int ROW_STEP = 20, SELECTOR_H = 18, DROP_ROW = 16;
    /** Paper tones of the book, so selectors and their lists read as part of the page. */
    private static final int PAPER_LIGHT = GuideArt.PAPER_LIGHT, PAPER_EDGE = GuideArt.PAPER_EDGE, PAPER_LOCKED = 0xFFD0CAB6, EXPERIMENTAL = 0xFF826015;

    private static int[] kinds() {
        return CalculatorSession.liquid ? new int[]{FUEL, COOLANT, COIL} : new int[]{FUEL, MODERATOR};
    }

    /** Top of the first selector row for a form starting at {@code top}. */
    private static int rowsTop(int top) {
        return top + 10 + FIELD_H + 12 + BUTTON_H + 3;
    }

    private static Component name(int kind, String id) {
        return switch (kind) {
            case COOLANT -> CalculatorReport.fluidName(id);
            case FUEL -> CalculatorReport.itemName(id);
            default -> CalculatorReport.blockName(id);
        };
    }

    private static List<String> options(CalculatorCatalog catalog, int kind) {
        List<String> ids = switch (kind) {
            case MODERATOR -> new ArrayList<>(catalog.moderators());
            case COOLANT -> catalog.coolants().stream().map(CalculatorCatalog.Coolant::id).collect(Collectors.toCollection(ArrayList::new));
            case COIL -> new ArrayList<>(catalog.coils());
            default -> new ArrayList<>(catalog.fuels());
        };
        ids.sort(Comparator.comparing(id -> name(kind, id).getString()));
        return ids;
    }

    @Nullable
    private static String selected(int kind) {
        return switch (kind) {
            case MODERATOR -> CalculatorSession.moderator;
            case COOLANT -> CalculatorSession.coolant;
            case COIL -> CalculatorSession.coil;
            default -> CalculatorSession.fuel;
        };
    }

    private static void select(int kind, @Nullable String id) {
        switch (kind) {
            case MODERATOR -> CalculatorSession.moderator = id;
            case COOLANT -> CalculatorSession.coolant = id;
            case COIL -> CalculatorSession.coil = id;
            default -> CalculatorSession.fuel = id;
        }
        CalculatorSession.formChanged();
    }

    @Nullable
    private static CalculatorRequest request() {
        var catalog = CalculatorClient.catalog();
        if (catalog == null || CalculatorSession.target == null) return null;
        var parsed = parse(CalculatorSession.target.getValue());
        String fuel = CalculatorSession.fuel;
        if (parsed.error() != null || fuel == null || !catalog.fuels().contains(fuel)) return null;
        if (!CalculatorSession.liquid) {
            if (CalculatorSession.moderator == null || !catalog.moderators().contains(CalculatorSession.moderator)) return null;
            return new CalculatorRequest(parsed.value(), fuel, false, CalculatorSession.moderator, "", catalog.fingerprint());
        }
        if (CalculatorSession.coolant == null || CalculatorSession.coil == null || catalog.coolantRoute(CalculatorSession.coolant) == null
                || !catalog.coils().contains(CalculatorSession.coil)) return null;
        return new CalculatorRequest(parsed.value(), fuel, true, CalculatorSession.coolant, CalculatorSession.coil, catalog.fingerprint());
    }

    private static boolean calculate() {
        var request = request();
        if (request == null) return false;
        CalculatorSession.target.setFocused(false);
        CalculatorSession.shown = null;
        CalculatorSession.layout = false;
        CalculatorClient.start(request);
        return true;
    }

    // ------------------------------------------------------------------ left page

    static final class Left implements GuideElement {
        private final int height;
        private int formScroll;
        private static boolean notice() {
            return CalculatorSession.tab == CalculatorSession.Tab.NEW && !CalculatorSession.layout;
        }

        /** The notice belongs to the input form only. */
        private static int noticeSpace(GuideContext guide, int w) {
            return notice() ? 19 + GuideArt.paragraphHeight(guide, t("experimental.text"), w - 10) + GuideArt.GAP : 0;
        }

        private static void experimental(GuideContext guide, Canvas canvas, int x, int y, int w, int h) {
            canvas.fill(x, y, x + w, y + h, 0x38D4AC45);
            canvas.fill(x, y, x + 2, y + h, EXPERIMENTAL);
            canvas.texture(GuideIds.own("textures/gui/icons/guide_warning.png"), x + 6, y + 2, 13, 12, 13, 12, 0xFFFFFFFF);
            guide.fittedText(canvas, t("experimental.title"), x + 23, y + 4, w - 27, EXPERIMENTAL, false);
            GuideArt.paragraph(guide, canvas, t("experimental.text"), x + 6, y + 15, w - 10, GuideArt.BODY);
        }

        Left(int height) { this.height = height; }

        @Override
        public int height(GuideContext guide, int w) { return height; }

        @Override
        public void render(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my) {
            GuideEvents.calculatorShown(guide);
            shownAt = Util.getMillis();
            if (guide.turning()) unfocus();
            CalculatorClient.requestCatalog();
            if (CalculatorSession.layout && CalculatorSession.shown != null) {
                legend(guide, canvas, x, y, w, mx, my);
                return;
            }
            int bottom = y + height;
            int notice = noticeSpace(guide, w);
            if (notice > 0) {
                experimental(guide, canvas, x, y, w, notice - GuideArt.GAP);
                y += notice;
            }
            int tw = (w - 4) / 3;
            var tabs = CalculatorSession.Tab.values();
            for (int i = 0; i < 3; i++) {
                int tx = x + i * (tw + 2);
                boolean active = CalculatorSession.tab == tabs[i];
                boolean hover = !active && GuideArt.over(mx, my, tx, y, tw, TAB_H);
                GuideArt.buttonFace(canvas, tx, y, tw, TAB_H, hover, active, true);
                guide.fittedText(canvas, t("tab." + tabs[i].name().toLowerCase(Locale.ROOT)), tx + 3, y + 3, tw - 6, 0xFFEEEEEE, true);
            }
            int top = y + TAB_H + 4;
            switch (CalculatorSession.tab) {
                case NEW -> form(guide, canvas, x, top, w, bottom - top, mx, my);
                case RECENT -> list(guide, canvas, x, top, w, bottom - top, mx, my, CalculatorLibrary.get().recents(), "recent.empty");
                case SAVED -> list(guide, canvas, x, top, w, bottom - top, mx, my, CalculatorLibrary.get().saved(), "saved.empty");
            }
        }

        private int[] fieldBox(int x, int top, int w) {
            return new int[]{x, top + 10, w, FIELD_H};
        }

        private void form(GuideContext guide, Canvas canvas, int x, int top, int w, int h, int mx, int my) {
            int buttonY = top + h - BUTTON_H;
            int viewport = Math.max(1, buttonY - top - 4);
            formScroll = Math.clamp(formScroll, 0, maxFormScroll(viewport));
            boolean inside = GuideArt.over(mx, my, x, top, w, viewport);
            canvas.clip(x, top, w, viewport, () -> formFields(guide, canvas, x, top - formScroll, w, inside ? mx : -1, inside ? my : -1));
            if (maxFormScroll(viewport) > 0) {
                int thumb = Math.max(6, viewport * viewport / (viewport + maxFormScroll(viewport)));
                int offset = (viewport - thumb) * formScroll / maxFormScroll(viewport);
                canvas.fill(x + w + 1, top, x + w + 3, top + viewport, GuideArt.TINT);
                canvas.fill(x + w + 1, top + offset, x + w + 3, top + offset + thumb, GuideArt.RULE);
            }
            boolean locked = CalculatorClient.running();
            GuideArt.button(guide, canvas, x, buttonY, w, BUTTON_H, locked ? t("cancel") : t("calculate"), mx, my, false, locked || request() != null);
            renderDropdown(guide, canvas, x, top - TAB_H - 4, w, mx, my);
        }

        private int maxFormScroll(int viewport) {
            int content = rowsTop(0) + kinds().length * ROW_STEP;
            return Math.max(0, content - viewport);
        }

        private void formFields(GuideContext guide, Canvas canvas, int x, int top, int w, int mx, int my) {
            var catalog = CalculatorClient.catalog();
            boolean locked = CalculatorClient.running();
            guide.fittedText(canvas, t("target"), x, top, w, GuideArt.MUTED, false);
            var box = fieldBox(x, top, w);
            canvas.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], 0xFF1B1E22);
            canvas.frame(box[0], box[1], box[2], box[3], field(guide).isFocused() ? 0xFF36CFEE : 0xFF4A5560);
            var field = field(guide);
            field.setX(box[0] + 4);
            field.setY(box[1] + 3);
            field.setWidth(box[2] - 8);
            field.setEditable(!locked);
            //? if >=26.1 {
            field.extractRenderState(canvas.graphics(), mx, my, 0);
            //?} else {
            /*field.render(canvas.graphics(), mx, my, 0);
            *///?}
            var parsed = parse(field.getValue());
            Component reading = parsed.error() == null ? t("target.reading", CalculatorReport.whole(parsed.value()))
                    : parsed.error().equals("target.range") ? t("target.range", CalculatorReport.whole(CalculatorRequest.MAX_TARGET)) : t(parsed.error());
            guide.fittedText(canvas, reading, x, box[1] + FIELD_H + 2, w, parsed.error() == null ? GuideArt.TIP : field.getValue().isEmpty() ? GuideArt.MUTED : CalculatorReport.ERROR, false);
            int modeY = box[1] + FIELD_H + 12;
            int half = (w - 2) / 2;
            for (int i = 0; i < 2; i++) {
                boolean active = CalculatorSession.liquid == (i == 1);
                int bx = x + i * (half + 2);
                GuideArt.buttonFace(canvas, bx, modeY, half, BUTTON_H, !active && !locked && GuideArt.over(mx, my, bx, modeY, half, BUTTON_H), active, !locked);
                guide.fittedText(canvas, t(i == 0 ? "mode.solid" : "mode.liquid"), bx + 3, modeY + 3, half - 6, 0xFFEEEEEE, true);
            }
            int rowY = rowsTop(top);
            if (catalog == null) {
                guide.fittedText(canvas, t("loading"), x, rowY, w, GuideArt.MUTED, false);
            } else {
                var kinds = kinds();
                for (int i = 0; i < kinds.length; i++) selector(guide, canvas, x, rowY + i * ROW_STEP, w, mx, my, kinds[i], catalog, locked);
            }
        }

        /** Open list of a selector: {x, y, width, visible rows, kind}; null when closed or not applicable. */
        @Nullable
        private int[] dropdown(GuideContext guide, int x, int y, int w) {
            int kind = CalculatorSession.dropdown;
            var catalog = CalculatorClient.catalog();
            if (kind < 0 || catalog == null || CalculatorClient.running() || CalculatorSession.tab != CalculatorSession.Tab.NEW || CalculatorSession.layout) return null;
            int[] kinds = kinds();
            int index = -1;
            for (int i = 0; i < kinds.length; i++) if (kinds[i] == kind) index = i;
            int count = options(catalog, kind).size();
            if (index < 0 || count == 0) return null;
            int top = y + TAB_H + 4, rowTop = rowsTop(top - formScroll) + index * ROW_STEP;
            int bottom = y + height - noticeSpace(guide, w) - BUTTON_H - 4;
            if (rowTop < top || rowTop + SELECTOR_H > bottom) return null;
            // The list spans the whole page so long names stay readable.
            int lx = x, lw = w;
            int below = (bottom - rowTop - SELECTOR_H) / DROP_ROW, above = (rowTop - top) / DROP_ROW;
            if (below >= Math.min(count, 4) || below >= above) {
                int rows = Math.min(count, below);
                return new int[]{lx, rowTop + SELECTOR_H, lw, rows, kind};
            }
            int rows = Math.min(count, above);
            return new int[]{lx, rowTop - rows * DROP_ROW, lw, rows, kind};
        }

        private void renderDropdown(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my) {
            var list = dropdown(guide, x, y, w);
            if (list != null) GuideArt.above(canvas, () -> openList(guide, canvas, list, mx, my));
        }

        private static void openList(GuideContext guide, Canvas canvas, int[] list, int mx, int my) {
            var options = options(CalculatorClient.catalog(), list[4]);
            CalculatorSession.dropScroll = Math.max(0, Math.min(CalculatorSession.dropScroll, options.size() - list[3]));
            int lx = list[0], ly = list[1], lw = list[2], lh = list[3] * DROP_ROW;
            canvas.fill(lx - 1, ly - 1, lx + lw + 1, ly + lh + 1, PAPER_EDGE);
            canvas.fill(lx, ly, lx + lw, ly + lh, PAPER_LIGHT);
            String current = selected(list[4]);
            for (int i = 0; i < list[3]; i++) {
                int index = i + CalculatorSession.dropScroll;
                String id = options.get(index);
                int ry = ly + i * DROP_ROW;
                boolean hover = GuideArt.over(mx, my, lx, ry, lw, DROP_ROW);
                if (hover) canvas.fill(lx, ry, lx + lw, ry + DROP_ROW, GuideArt.TINT);
                if (i > 0) canvas.fill(lx + 2, ry, lx + lw - 2, ry + 1, GuideArt.RULE & 0x40FFFFFF);
                icon(canvas, list[4], id, lx + 1, ry);
                guide.fittedText(canvas, name(list[4], id), lx + 19, ry + 4, lw - 23, id.equals(current) ? GuideArt.HEADING : GuideArt.BODY, false);
            }
            if (options.size() > list[3]) {
                int barH = Math.max(6, lh * list[3] / options.size());
                int barY = ly + (lh - barH) * CalculatorSession.dropScroll / Math.max(1, options.size() - list[3]);
                canvas.fill(lx + lw - 2, barY, lx + lw, barY + barH, GuideArt.RULE);
            }
        }

        /** Item or fluid of an option, 16 px, at (x, y + 0). */
        private static void icon(Canvas canvas, int kind, String id, int x, int y) {
            if (kind == COOLANT) MachineArt.fluidIcon(canvas, x, y, GuideIds.fluid(id));
            else canvas.item(kind == FUEL ? GuideIds.item(id) : GuideIds.block(id), x, y);
        }

        static void status(GuideContext guide, Canvas canvas, int x, int y, int w) {
            if (!CalculatorClient.running()) return;
            String progress = CalculatorClient.total() > 0 ? CalculatorClient.done() + "/" + CalculatorClient.total() : "";
            Component text = switch (CalculatorClient.phase()) {
                case SEARCHING -> t("phase.searching", progress);
                case VALIDATING -> t("phase.validating", progress);
                default -> t("phase.preparing");
            };
            guide.fittedText(canvas, text, x, y, w, GuideArt.TIP, false);
        }

        /** Label on the left, the selector button on the rest of the row. */
        private static int labelWidth(int w) {
            return w * 2 / 5;
        }

        private void selector(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my, int kind, CalculatorCatalog catalog, boolean locked) {
            int lw = labelWidth(w), bx = x + lw, bw = w - lw;
            guide.fittedText(canvas, t(KIND_LABELS[kind]), x, y + 5, lw - 3, GuideArt.MUTED, false);
            boolean hover = !locked && GuideArt.over(mx, my, bx, y, bw, SELECTOR_H);
            boolean open = CalculatorSession.dropdown == kind;
            canvas.fill(bx, y, bx + bw, y + SELECTOR_H, open || hover ? GuideArt.HEADING : PAPER_EDGE);
            canvas.fill(bx + 1, y + 1, bx + bw - 1, y + SELECTOR_H - 1, locked ? PAPER_LOCKED : PAPER_LIGHT);
            String id = selected(kind);
            if (options(catalog, kind).isEmpty()) {
                guide.fittedText(canvas, t("none_available"), bx + 4, y + 5, bw - 8, GuideArt.MUTED, false);
                return;
            }
            if (id == null) {
                guide.fittedText(canvas, t("choose"), bx + 4, y + 5, bw - 14, GuideArt.MUTED, true);
                canvas.text("\u25BE", bx + bw - 9, y + 5, GuideArt.MUTED);
                return;
            }
            icon(canvas, kind, id, bx + 1, y + 1);
            var name = name(kind, id);
            guide.fittedText(canvas, name, bx + 19, y + 5, bw - 30, GuideArt.BODY, false);
            canvas.text("\u25BE", bx + bw - 9, y + 5, GuideArt.MUTED);
            if (hover && CalculatorSession.dropdown < 0) guide.hoverText(name);
        }

        private void list(GuideContext guide, Canvas canvas, int x, int top, int w, int h, int mx, int my, List<CalculationResult> entries, String empty) {
            int space = h - persistenceNotice(guide, canvas, x, top + h, w);
            if (entries.isEmpty()) {
                guide.fittedText(canvas, t(empty), x, top, w, GuideArt.MUTED, false);
                return;
            }
            int visible = Math.max(1, space / ROW_H);
            CalculatorSession.listScroll = Math.max(0, Math.min(CalculatorSession.listScroll, entries.size() - visible));
            canvas.clip(x - 2, top, w + 4, space, () -> {
                for (int i = 0; i < Math.min(visible, entries.size() - CalculatorSession.listScroll); i++) {
                    var r = entries.get(i + CalculatorSession.listScroll);
                    int ry = top + i * ROW_H;
                    boolean selected = CalculatorSession.shown != null && CalculatorSession.shown.id().equals(r.id());
                    if (selected || GuideArt.over(mx, my, x, ry, w, ROW_H - 2)) canvas.fill(x - 2, ry, x + w + 2, ry + ROW_H - 2, selected ? 0x403D641F : GuideArt.TINT);
                    guide.fittedText(canvas, t("entry", CalculatorReport.whole(r.request().target()), CalculatorReport.material(r)), x, ry + 2, w, GuideArt.HEADING, false);
                    guide.fittedText(canvas, t("entry.predicted", CalculatorReport.whole(r.value(CalculationResult.POWER)), CalculatorReport.date(r.createdAt())), x, ry + 12, w,
                            r.status() == CalculationStatus.TARGET_MET ? GuideArt.MUTED : CalculatorReport.ERROR, false);
                }
            });
        }

        /** Layout view: back button, the warning, the parts of the selected machine with hover highlight, and the ports. */
        private void legend(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my) {
            GuideArt.button(guide, canvas, x, y, w, BUTTON_H, t("back"), mx, my, false, true);
            int top = y + BUTTON_H + 4, bottom = y + height;
            var rows = legendRows(guide, canvas, w);
            int total = rows.stream().mapToInt(row -> row.height).sum();
            CalculatorSession.legendScroll = Math.max(0, Math.min(CalculatorSession.legendScroll, total - (bottom - top)));
            canvas.clip(x - 2, top, w + 4, bottom - top, () -> {
                int ry = top - CalculatorSession.legendScroll;
                for (var row : rows) {
                    boolean over = GuideArt.over(mx, my, x, Math.max(top, ry), w, Math.min(bottom, ry + row.height) - Math.max(top, ry));
                    if (ry + row.height > top && ry < bottom) row.drawing.draw(x, ry, w, over ? mx : -1, over ? my : -1);
                    ry += row.height;
                }
            });
        }

        @Override
        public boolean click(GuideContext guide, double mx, double my, int x, int y, int w, int button) {
            if (CalculatorSession.layout && CalculatorSession.shown != null) {
                if (GuideArt.over(mx, my, x, y, w, BUTTON_H)) {
                    CalculatorSession.layout = false;
                    guide.playClick();
                    return true;
                }
                return false;
            }
            int notice = noticeSpace(guide, w);
            if (my < y + notice) return false;
            y += notice;
            int tw = (w - 4) / 3;
            if (GuideArt.over(mx, my, x, y, w, TAB_H)) {
                int i = Math.min(2, (int) ((mx - x) / (tw + 2)));
                CalculatorSession.tab = CalculatorSession.Tab.values()[i];
                CalculatorSession.listScroll = 0;
                guide.playClick();
                return true;
            }
            int top = y + TAB_H + 4;
            if (CalculatorSession.tab != CalculatorSession.Tab.NEW) {
                var entries = CalculatorSession.tab == CalculatorSession.Tab.RECENT ? CalculatorLibrary.get().recents() : CalculatorLibrary.get().saved();
                int index = (int) ((my - top) / ROW_H) + CalculatorSession.listScroll;
                if (my >= top && index >= 0 && index < entries.size()) {
                    CalculatorSession.show(entries.get(index), false);
                    guide.playClick();
                    return true;
                }
                return false;
            }
            boolean locked = CalculatorClient.running();
            var list = dropdown(guide, x, y, w);
            if (list != null) {
                CalculatorSession.dropdown = -1;
                if (GuideArt.over(mx, my, list[0], list[1], list[2], list[3] * DROP_ROW)) {
                    var options = options(CalculatorClient.catalog(), list[4]);
                    int index = (int) ((my - list[1]) / DROP_ROW) + CalculatorSession.dropScroll;
                    if (index >= 0 && index < options.size()) select(list[4], options.get(index));
                    guide.playClick();
                    return true;
                }
            }
            int buttonY = y + height - notice - BUTTON_H;
            if (GuideArt.over(mx, my, x, buttonY, w, BUTTON_H)) {
                if (locked) { CalculatorClient.abandon(); guide.playClick(); }
                else if (calculate()) guide.playClick();
                return true;
            }
            if (my < top || my >= buttonY - 4) return false;
            top -= formScroll;
            var box = fieldBox(x, top, w);
            if (!locked && GuideArt.over(mx, my, box[0], box[1], box[2], box[3])) {
                var field = field(guide);
                field.setFocused(true);
                //? if >=26.1 {
                field.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(mx, my, new net.minecraft.client.input.MouseButtonInfo(button, 0)), false);
                //?} else {
                /*field.mouseClicked(mx, my, button);
                *///?}
                return true;
            }
            int modeY = box[1] + FIELD_H + 12, half = (w - 2) / 2;
            if (!locked && GuideArt.over(mx, my, x, modeY, w, BUTTON_H)) {
                boolean liquid = mx >= x + half + 2;
                if (liquid != CalculatorSession.liquid) {
                    CalculatorSession.liquid = liquid;
                    CalculatorSession.formChanged();
                    guide.playClick();
                }
                return true;
            }
            int rowY = rowsTop(top);
            int[] kinds = kinds();
            for (int i = 0; i < kinds.length; i++) {
                int by = rowY + i * ROW_STEP;
                if (!locked && GuideArt.over(mx, my, x + labelWidth(w), by, w - labelWidth(w), SELECTOR_H)) {
                    if (list == null || list[4] != kinds[i]) {
                        CalculatorSession.dropdown = kinds[i];
                        var options = options(CalculatorClient.catalog(), kinds[i]);
                        CalculatorSession.dropScroll = Math.max(0, options.indexOf(selected(kinds[i])) - 2);
                    }
                    guide.playClick();
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean scroll(GuideContext guide, double mx, double my, int x, int y, int w, double amount) {
            if (CalculatorSession.layout && CalculatorSession.shown != null) {
                CalculatorSession.legendScroll = Math.max(0, CalculatorSession.legendScroll - (int) Math.signum(amount) * 10);
                return true;
            }
            if (CalculatorSession.tab != CalculatorSession.Tab.NEW) {
                CalculatorSession.listScroll = Math.max(0, CalculatorSession.listScroll - (int) Math.signum(amount));
                return true;
            }
            int notice = noticeSpace(guide, w);
            if (my < y + notice) return true;
            y += notice;
            var list = dropdown(guide, x, y, w);
            if (list != null && GuideArt.over(mx, my, list[0], list[1], list[2], list[3] * DROP_ROW)) {
                int max = Math.max(0, options(CalculatorClient.catalog(), list[4]).size() - list[3]);
                CalculatorSession.dropScroll = Math.max(0, Math.min(max, CalculatorSession.dropScroll - (int) Math.signum(amount)));
                return true;
            }
            int top = y + TAB_H + 4, viewport = Math.max(1, height - notice - TAB_H - 4 - BUTTON_H - 4);
            if (maxFormScroll(viewport) > 0 && my >= top && my < top + viewport) {
                CalculatorSession.dropdown = -1;
                formScroll = Math.clamp(formScroll - (int) Math.signum(amount) * ROW_STEP, 0, maxFormScroll(viewport));
                unfocus();
                return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------------ keyboard

    private static long shownAt;

    private static boolean form() {
        return Util.getMillis() - shownAt < 250 && CalculatorSession.tab == CalculatorSession.Tab.NEW && !CalculatorSession.layout;
    }

    /** Gives the number field what was typed while it is the one being written in. */
    static boolean typing(Consumer<EditBox> input) {
        var field = CalculatorSession.target;
        if (field == null || !field.isFocused() || !form()) return false;
        input.accept(field);
        return true;
    }

    static boolean keyPressed(int key, Consumer<EditBox> input) {
        if (CalculatorSession.dropdown >= 0 && GuideEvents.escape(key) && form()) {
            CalculatorSession.dropdown = -1;
            return true;
        }
        return typing(field -> {
            if (GuideEvents.leave(key)) field.setFocused(false);
            else if (GuideEvents.enter(key)) calculate();
            else input.accept(field);
        });
    }

    static void unfocus() {
        if (CalculatorSession.target != null) CalculatorSession.target.setFocused(false);
    }

    // ------------------------------------------------------------------ legend rows

    private interface Drawing {
        void draw(int x, int y, int w, int mx, int my);
    }

    private record Row(int height, Drawing drawing) { }

    private static List<Row> textRows(GuideContext guide, Canvas canvas, int w, Component text, int color) {
        var rows = new ArrayList<Row>();
        for (FormattedCharSequence line : guide.font().split(text, w))
            rows.add(new Row(GuideArt.LINE, (x, y, width, mx, my) -> canvas.text(line, x, y, color)));
        return rows;
    }

    private static List<Row> legendRows(GuideContext guide, Canvas canvas, int w) {
        var r = CalculatorSession.shown;
        var rows = new ArrayList<Row>();
        for (var line : CalculatorReport.lines(r, CalculatorSession.View.CONNECTIONS).subList(0, 2))
            rows.addAll(textRows(guide, canvas, w, line.text(), line.color()));
        rows.addAll(textRows(guide, canvas, w, t("layout.parts"), GuideArt.HEADING));
        var structure = preview(r, CalculatorSession.machine);
        for (var part : structure.parts()) {
            int count = structure.count(part.id());
            if (count > 0) rows.add(new Row(ROW_H - 2, (x, y, width, mx, my) -> part(guide, canvas, structure, part, count, x, y, width, mx, my)));
        }
        rows.addAll(textRows(guide, canvas, w, t("layout.ports"), GuideArt.HEADING));
        var machines = r.plant().machines();
        for (int m = 0; m < machines.size(); m++) {
            if (CalculatorSession.machine >= 0 && m != CalculatorSession.machine) continue;
            var placed = machines.get(m);
            for (var port : placed.machine().ports())
                rows.addAll(textRows(guide, canvas, w, CalculatorReport.portLine(port, placed.offset()), GuideArt.MUTED));
        }
        return rows;
    }

    private static void part(GuideContext guide, Canvas canvas, GuideStructure structure, GuideStructure.Part part, int count,
                             int x, int y, int w, int mx, int my) {
        var stack = part.icon().get();
        if (mx >= 0) {
            Guides.highlightPart(structure, part.id());
            canvas.fill(x, y, x + w, y + 18, GuideArt.TINT);
        }
        guide.itemSlot(canvas, stack, x, y, mx, my);
        var name = Component.literal(count + "× ").append(stack.getHoverName());
        boolean plain = part.description().getString().isEmpty();
        GuideArt.wholeText(guide, canvas, name, x + 22, y + (plain ? 5 : 1), w - 22, GuideArt.BODY);
        if (!plain) guide.fittedText(canvas, part.description(), x + 22, y + 10, w - 22, GuideArt.MUTED, false);
    }

    /** The structure of one machine of the plant, or of all of them when {@code machine} is -1. */
    static GuideStructure preview(CalculationResult r, int machine) {
        return CalculatorSession.PREVIEWS.computeIfAbsent(r.id() + "/" + machine, id -> {
            var machines = r.plant().machines();
            FluidStack cold = FluidStack.EMPTY, hot = FluidStack.EMPTY;
            if (r.request().liquid()) {
                cold = GuideIds.fluid(r.request().material());
                for (var coolant : RecipeViewerData.coolants()) if (coolant.input().getFluid() == cold.getFluid()) hot = coolant.output();
            }
            return MachineStructures.plant(r.id(), String.valueOf(machine), machine < 0 ? machines : List.of(machines.get(machine)), cold, hot);
        });
    }

    // ------------------------------------------------------------------ right page

    static final class Right implements GuideElement {
        private final int height;
        private boolean draggingViewer;
        @Nullable private GuideStructure viewed;
        @Nullable private GuideElement viewer;

        Right(int height) { this.height = height; }

        @Override
        public int height(GuideContext guide, int w) { return height; }

        private GuideElement viewer(CalculationResult r) {
            var structure = preview(r, CalculatorSession.machine);
            if (viewer == null || viewed != structure) {
                viewed = structure;
                viewer = Guides.structureViewer(structure, height - BUTTON_H - 4);
            }
            return viewer;
        }

        private static final CalculatorSession.View[] VIEWS = CalculatorSession.View.values();
        private static final String[] VIEW_ICONS = {"guide_book", "reactor_terminal", "heat_exchanger_terminal", "turbine_terminal", "reactor_coolant_port"};

        /** Picks up a result that just arrived for the form's calculation. */
        private static void collect() {
            var received = CalculatorClient.result();
            if (received != null && received != CalculatorSession.lastReceived) {
                CalculatorSession.lastReceived = received;
                if (received.status().hasDesign()) CalculatorSession.show(received, true);
            }
        }

        @Override
        public void render(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my) {
            collect();
            var r = CalculatorSession.shown;
            if (CalculatorClient.running()) {
                guide.fittedText(canvas, t("running"), x, y, w, GuideArt.HEADING, false);
                Left.status(guide, canvas, x, y + 14, w);
                var lines = guide.font().split(t("running.text"), w);
                for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), x, y + 28 + i * GuideArt.LINE, GuideArt.BODY);
                return;
            }
            if (r == null) {
                var failure = CalculatorClient.failure();
                Component text = failure != null ? CalculatorReport.status(failure) : t("idle");
                var lines = guide.font().split(text, w);
                for (int i = 0; i < lines.size(); i++)
                    canvas.text(lines.get(i), x, y + i * GuideArt.LINE, failure != null ? CalculatorReport.ERROR : GuideArt.MUTED);
                return;
            }
            if (CalculatorSession.layout) {
                layout(guide, canvas, x, y, w, mx, my, r);
                return;
            }
            for (int i = 0; i < VIEWS.length; i++) {
                int bx = x + i * 20;
                boolean available = available(r, VIEWS[i]);
                boolean active = CalculatorSession.view == VIEWS[i];
                GuideArt.buttonFace(canvas, bx, y, 18, 18, available && GuideArt.over(mx, my, bx, y, 18, 18), active, available);
                canvas.item(GuideIds.item(GuideIds.own(VIEW_ICONS[i])), bx + 1, y + 1);
                if (GuideArt.over(mx, my, bx, y, 18, 18)) guide.hoverText(t("view." + VIEWS[i].name().toLowerCase(Locale.ROOT)));
            }
            int top = y + 22, bottom = y + height - BUTTON_H - 4;
            bottom -= persistenceNotice(guide, canvas, x, bottom, w);
            var lines = new ArrayList<FormattedCharSequence>();
            var colors = new ArrayList<Integer>();
            for (var line : CalculatorReport.lines(r, CalculatorSession.view)) {
                var split = guide.font().split(line.text(), w - 4);
                for (var part : split) {
                    lines.add(part);
                    colors.add(line.color());
                }
                if (line.heading()) {
                    lines.add(FormattedCharSequence.EMPTY);
                    colors.add(0);
                }
            }
            int visible = (bottom - top) / GuideArt.LINE;
            CalculatorSession.scroll = Math.max(0, Math.min(CalculatorSession.scroll, lines.size() - visible));
            for (int i = 0; i < Math.min(visible, lines.size() - CalculatorSession.scroll); i++)
                canvas.text(lines.get(i + CalculatorSession.scroll), x, top + i * GuideArt.LINE, colors.get(i + CalculatorSession.scroll));
            if (lines.size() > visible) {
                int barH = Math.max(8, (bottom - top) * visible / lines.size());
                int barY = top + (bottom - top - barH) * CalculatorSession.scroll / Math.max(1, lines.size() - visible);
                canvas.fill(x + w - 2, top, x + w, bottom, GuideArt.TINT);
                canvas.fill(x + w - 2, barY, x + w, barY + barH, GuideArt.RULE);
            }
            int half = (w - 2) / 2, buttonY = y + height - BUTTON_H;
            var library = CalculatorLibrary.get();
            boolean saved = library.isSaved(r.id()), full = !saved && library.savedFull();
            GuideArt.button(guide, canvas, x, buttonY, half, BUTTON_H, t(saved ? "remove" : full ? "saved_full" : "save"), mx, my, false, !full && !library.readOnly());
            if ((library.writeFailed() || library.readOnly()) && GuideArt.over(mx, my, x, buttonY, half, BUTTON_H))
                guide.hoverText(t(library.readOnly() ? "library.read_only" : "library.write_failed"));
            if (full && GuideArt.over(mx, my, x, buttonY, half, BUTTON_H)) guide.hoverText(t("saved_full.tooltip", CalculatorLibrary.SAVED_LIMIT));
            GuideArt.button(guide, canvas, x + half + 2, buttonY, w - half - 2, BUTTON_H, t("view_layout"), mx, my, false, r.plant() != null);
        }

        private static boolean available(CalculationResult r, CalculatorSession.View view) {
            return switch (view) {
                case EXCHANGER -> r.route() == Route.ADVANCED;
                case TURBINE -> r.route() != Route.SOLID;
                default -> true;
            };
        }

        private void layout(GuideContext guide, Canvas canvas, int x, int y, int w, int mx, int my, CalculationResult r) {
            var machines = r.plant().machines();
            int count = machines.size() + (machines.size() > 1 ? 1 : 0);
            int bw = (w - 2 * (count - 1)) / count;
            for (int i = 0; i < count; i++) {
                int machine = machines.size() > 1 ? i - 1 : 0;
                int bx = x + i * (bw + 2);
                Component label = machine < 0 ? t("layout.plant") : CalculatorReport.machineName(machines.get(machine).machine().kind());
                boolean active = CalculatorSession.machine == machine;
                GuideArt.buttonFace(canvas, bx, y, bw, BUTTON_H, !active && GuideArt.over(mx, my, bx, y, bw, BUTTON_H), active, true);
                guide.fittedText(canvas, label, bx + 2, y + 3, bw - 4, 0xFFEEEEEE, true);
            }
            if (machines.size() == 1) CalculatorSession.machine = 0;
            viewer(r).render(guide, canvas, x, y + BUTTON_H + 4, w, my >= y + BUTTON_H + 4 ? mx : -1, my);
        }

        @Override
        public boolean click(GuideContext guide, double mx, double my, int x, int y, int w, int button) {
            var r = CalculatorSession.shown;
            if (r == null || CalculatorClient.running()) return false;
            if (CalculatorSession.layout) {
                var machines = r.plant().machines();
                int count = machines.size() + (machines.size() > 1 ? 1 : 0);
                int bw = (w - 2 * (count - 1)) / count;
                if (GuideArt.over(mx, my, x, y, w, BUTTON_H)) {
                    int i = Math.min(count - 1, (int) ((mx - x) / (bw + 2)));
                    CalculatorSession.machine = machines.size() > 1 ? i - 1 : 0;
                    CalculatorSession.legendScroll = 0;
                    guide.playClick();
                    return true;
                }
                draggingViewer = viewer(r).click(guide, mx, my, x, y + BUTTON_H + 4, w, button);
                return draggingViewer;
            }
            if (GuideArt.over(mx, my, x, y, VIEWS.length * 20, 18)) {
                int i = (int) ((mx - x) / 20);
                if (i < VIEWS.length && available(r, VIEWS[i])) {
                    CalculatorSession.view = VIEWS[i];
                    CalculatorSession.scroll = 0;
                    guide.playClick();
                }
                return true;
            }
            int half = (w - 2) / 2, buttonY = y + height - BUTTON_H;
            if (GuideArt.over(mx, my, x, buttonY, half, BUTTON_H)) {
                var library = CalculatorLibrary.get();
                if (library.readOnly()) return true;
                if (library.isSaved(r.id())) library.removeSaved(r.id());
                else library.save(r);
                var player = Minecraft.getInstance().player;
                if (library.writeFailed() && player != null) {
                    //? if >=26.1 {
                    player.sendOverlayMessage(t("library.write_failed"));
                    //?} else {
                    /*player.displayClientMessage(t("library.write_failed"), true);
                    *///?}
                }
                guide.playClick();
                return true;
            }
            if (GuideArt.over(mx, my, x + half + 2, buttonY, w - half - 2, BUTTON_H) && r.plant() != null) {
                CalculatorSession.layout = true;
                CalculatorSession.machine = -1;
                CalculatorSession.legendScroll = 0;
                guide.playClick();
                return true;
            }
            return false;
        }

        @Override
        public boolean drag(GuideContext guide, double dx, double dy) {
            var r = CalculatorSession.shown;
            return draggingViewer && r != null && CalculatorSession.layout && viewer(r).drag(guide, dx, dy);
        }

        @Override
        public void release() {
            var r = CalculatorSession.shown;
            if (draggingViewer && r != null && r.plant() != null) viewer(r).release();
            draggingViewer = false;
        }

        @Override
        public boolean scroll(GuideContext guide, double mx, double my, int x, int y, int w, double amount) {
            var r = CalculatorSession.shown;
            if (r == null || CalculatorClient.running()) return false;
            if (CalculatorSession.layout) return viewer(r).scroll(guide, mx, my, x, y + BUTTON_H + 4, w, amount);
            CalculatorSession.scroll = Math.max(0, CalculatorSession.scroll - (int) Math.signum(amount) * 2);
            return true;
        }
    }
}
