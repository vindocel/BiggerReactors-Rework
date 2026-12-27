package biggerreactorsrework.client.screen;

import biggerreactorsrework.client.CoolantVisuals;
import biggerreactorsrework.core.client.gui.GuiSync;
import biggerreactorsrework.core.client.gui.RenderHelper;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.fluids.FluidStack;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Window;
import steelframe.api.style.Metrics;
import steelframe.api.style.Style;
import steelframe.api.widget.Widget;
import steelframe.api.widget.WidgetState;

/** Read-only machine statistics from the server: the condition on top, then a scrolling list grouped by section. */
public final class StatisticsWindow {
    static final String KEY = "statistics";
    private static final String TEXT = "screen.biggerreactorsrework.statistics.";
    private static final int WIDTH = 260;
    static final int HEIGHT = 236;
    private static final int ROW = 11, HEADING = 15, BAR_ROW = 15;
    private static final Pattern AMOUNT = Pattern.compile("(-?[0-9][0-9.,]*) (mB/t|mB|FE/t|FE)");
    private static final Set<String> THERMAL_STRUCTURE = Set.of("thermal_structuralEfficiency", "thermal_contactEfficiency",
            "thermal_occupancy", "thermal_usefulManifolds", "thermal_links");
    private static final Map<String, List<String>> SECTIONS = new LinkedHashMap<>();

    static {
        SECTIONS.put("structure", List.of("dimensions", "fuel_rods", "rotor_shafts", "condenser_channels",
                "evaporator_channels", "contacts", "heat_path"));
        SECTIONS.put("fuel", List.of("fuel_capacity", "fuel_stored", "waste", "fuel_temperature"));
        SECTIONS.put("fluids", List.of("pair", "cold_capacity", "primary_capacity", "water_capacity", "cold_stored",
                "hot_stored", "water_stored", "steam_stored", "input_current", "output_current", "water_discarded", "vent",
                "primary_temperature", "secondary_temperature"));
        SECTIONS.put("performance", List.of("burn_current", "burn_potential", "manual_limit", "conversion_current",
                "conversion_potential", "steam_current", "steam_potential", "water_potential", "power_current",
                "power_gross", "power_potential", "rpm", "efficiency", "flow_selected", "flow_structural",
                "flow_efficient", "output_occupancy", "output_retained", "output_limit"));
        SECTIONS.put("energy", List.of("battery_charge", "battery_cells", "battery_stored", "battery_capacity",
                "battery_input", "battery_output", "battery_max_input", "battery_max_output"));
        SECTIONS.put("other", List.of());
    }

    private StatisticsWindow() {}

    static Window create(GuiSync.IGUIPacketProvider machine, int height) {
        return Window.of(KEY, Component.translatable(TEXT + "title"), WIDTH, height - Metrics.WINDOW_BAR)
                .sizeWhen((screenWidth, screenHeight) -> new Window.Size(
                        Math.min(WIDTH, Math.max(140, screenWidth - 16)),
                        Math.min(height, Math.max(72, screenHeight - 20)) - Metrics.WINDOW_BAR))
                .content(panel -> panel.reuse("rows", () -> new Rows(machine), 0, 0).size(panel.width(), panel.height()));
    }

    /** The text of a synchronized value: a condition, a pair of fluids or a plain figure. */
    public static Component value(String value) {
        if (value.startsWith("@status:")) return Component.translatable(TEXT + "status." + value.substring(8));
        if (value.startsWith("@pair:")) {
            String[] parts = value.substring(6).split("\\|", -1);
            if (parts.length >= 3) {
                return Component.empty().append(fluid(parts[0], parts.length >= 4 ? parts[3] : "").copy().withColor(0xFF3A78C0))
                        .append(" \u2192 ").append(fluid(parts[1], parts[2]).copy().withColor(0xFFC8582A));
            }
        }
        return Component.literal(value);
    }

    private static Component fluid(String id, String origin) {
        if (id.equals("minecraft:empty")) return FluidStack.EMPTY.getHoverName();
        var stack = CoolantVisuals.stack(id, origin);
        return stack.isEmpty() ? Component.translatable(TEXT + "status.awaiting_fluid") : stack.getHoverName();
    }

    private static String section(String key) {
        if (key.startsWith("thermal_")) {
            return THERMAL_STRUCTURE.contains(key) ? "structure" : "performance";
        }
        for (var section : SECTIONS.entrySet()) {
            if (section.getValue().contains(key)) return section.getKey();
        }
        return "other";
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text.replace(",", ""));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static double amount(String value) {
        Matcher matcher = AMOUNT.matcher(value);
        return matcher.matches() ? number(matcher.group(1)) : Double.NaN;
    }

    private static Component pretty(String value) {
        Matcher matcher = AMOUNT.matcher(value);
        if (!matcher.matches()) return value(value);
        double number = number(matcher.group(1));
        return Component.literal(switch (matcher.group(2)) {
            case "mB/t" -> RenderHelper.formatValue(number / 1000.0, "B/t", true);
            case "mB" -> RenderHelper.formatValue(number / 1000.0, "B", true);
            default -> RenderHelper.formatValue(number, matcher.group(2));
        });
    }

    private static int statusColor(String status) {
        return switch (status) {
            case "@status:normal", "@status:full_inlet_tanks" -> 0xFF3FA34D;
            case "@status:inactive", "@status:calculating", "@status:awaiting_fluid" -> 0xFF8A8A8A;
            default -> 0xFFD08A22;
        };
    }

    /** One line; {@code progress} is negative when the line has no bar and {@code color} zero for the default ramp. */
    private record Line(Component label, Component value, boolean heading, double progress, int color) {
        int height() {
            return heading ? HEADING : progress >= 0 ? BAR_ROW : ROW;
        }

        int barColor() {
            return color != 0 ? color : progress >= .9 ? 0xFF3FA34D : progress >= .5 ? 0xFFD0A030 : 0xFFC0503A;
        }
    }

    private static List<Line> lines(Map<String, String> values) {
        var grouped = new LinkedHashMap<String, List<Line>>();
        SECTIONS.keySet().forEach(section -> grouped.put(section, new ArrayList<>()));
        values.forEach((key, value) -> {
            if (key.equals("status") || key.equals("reference")) return;
            double progress = -1;
            int color = 0;
            if (key.equals("battery_charge") && value.endsWith("%")) {
                double percent = number(value.substring(0, value.length() - 1));
                if (Double.isFinite(percent)) {
                    progress = Math.clamp(percent / 100, 0, 1);
                    color = 0xFF2DAFCE;
                }
            } else if (key.endsWith("_current") || key.equals("power_gross")) {
                String limit = key.equals("power_gross") ? "power_potential" : key.replace("_current", "_potential");
                double potential = amount(values.getOrDefault(limit, "")), current = amount(value);
                if (potential > 0 && !Double.isNaN(current)) progress = Math.clamp(current / potential, 0, 1);
            }
            grouped.get(section(key)).add(new Line(Component.translatable(TEXT + key), pretty(value), false, progress, color));
        });
        var lines = new ArrayList<Line>();
        grouped.forEach((section, rows) -> {
            if (rows.isEmpty()) return;
            lines.add(new Line(Component.translatable(TEXT + "section." + section), Component.empty(), true, -1, 0));
            lines.addAll(rows);
        });
        return lines;
    }

    private static final class Rows extends Widget<Rows> {
        private static final int LEFT = 8, RIGHT = 10, TOP = 6, BOTTOM = 7, STEP = 22;
        private final GuiSync.IGUIPacketProvider machine;
        private int scroll, maxScroll, listTop, span, thumb;
        private double grab = -1;

        Rows(GuiSync.IGUIPacketProvider machine) {
            super(WIDTH, HEIGHT - Metrics.WINDOW_BAR);
            this.machine = machine;
        }

        @Override
        protected void paint(Canvas c, Style style, WidgetState state, int mouseX, int mouseY) {
            boolean dark = c.theme().dark();
            var values = new LinkedHashMap<String, String>();
            for (var row : GuiSync.statistics(machine)) {
                values.putIfAbsent(String.valueOf(row.get("key")), String.valueOf(row.get("value")));
            }
            int left = x + LEFT, right = x + width - RIGHT, bottom = y + height - BOTTOM;
            listTop = y + TOP;
            if (values.isEmpty() || values.containsKey("status") || values.containsKey("reference")) {
                listTop += condition(c, values, left, listTop, right) + 4;
            }
            var lines = lines(values);
            int total = lines.stream().mapToInt(Line::height).sum();
            span = Math.max(0, bottom - listTop);
            maxScroll = Math.max(0, total - span);
            scroll = Math.clamp(scroll, 0, maxScroll);
            if (span <= 0) return;
            int rowRight = maxScroll > 0 ? right - 4 : right;
            c.clip(left, listTop, x + width - 6 - left, span, () -> rows(c, lines, left, rowRight, bottom, dark));
            if (maxScroll > 0) {
                thumb = Math.max(10, span * span / total);
                int barX = x + width - 8, thumbTop = listTop + (span - thumb) * scroll / maxScroll;
                c.fill(barX, listTop, barX + 2, bottom, dark ? 0x30FFFFFF : 0x30000000);
                c.fill(barX, thumbTop, barX + 2, thumbTop + thumb, c.theme().text());
            }
        }

        /** The condition of the machine, always visible above the list; returns its height. */
        private int condition(Canvas c, Map<String, String> values, int left, int top, int right) {
            String status = values.get("status"), reference = values.get("reference");
            List<FormattedCharSequence> notes = reference == null ? List.of() : c.font().split(
                    Component.translatable(TEXT + "reference").append(": ").append(value(reference)), right - left - 10);
            int cardHeight = 14 + notes.size() * 10;
            int color = status == null ? 0xFF8A8A8A : statusColor(status);
            c.fill(left, top, right, top + cardHeight, c.theme().dark() ? 0x22FFFFFF : 0x22000000);
            c.fill(left, top, left + 2, top + cardHeight, color);
            c.fill(left + 6, top + 4, left + 11, top + 9, color);
            MachineArt.scrollingText(c, value(status == null ? "@status:calculating" : status), left + 14, top + 3,
                    right - left - 18, color);
            int muted = c.theme().dark() ? 0xFF9A9A9A : 0xFF6A6A6A;
            for (int i = 0; i < notes.size(); i++) c.text(notes.get(i), left + 6, top + 14 + i * 10, muted);
            return cardHeight;
        }

        private void rows(Canvas c, List<Line> lines, int left, int right, int bottom, boolean dark) {
            int top = listTop - scroll, stripe = 0, text = c.theme().text(), heading = c.theme().headingColor();
            for (Line line : lines) {
                int rowHeight = line.height();
                if (top + rowHeight >= listTop && top <= bottom) {
                    if (line.heading()) {
                        c.text(line.label(), left + 1, top + 4, heading);
                        c.fill(left, top + 13, right, top + 14, heading & 0xFFFFFF | 0x80000000);
                    } else {
                        if (stripe % 2 == 1) c.fill(left, top, right, top + rowHeight, dark ? 0x14FFFFFF : 0x14000000);
                        int valueWidth = Math.min(c.font().width(line.value()), (right - left) / 2);
                        MachineArt.scrollingText(c, line.label(), left + 3, top + 2, right - left - valueWidth - 10, text);
                        MachineArt.scrollingText(c, line.value(), right - 2 - valueWidth, top + 2, valueWidth, text);
                        if (line.progress() >= 0) {
                            int barLeft = left + 3, barRight = right - 2, barTop = top + 11;
                            int filled = (int) Math.round((barRight - barLeft) * line.progress());
                            c.fill(barLeft, barTop, barRight, barTop + 2, dark ? 0x40FFFFFF : 0x40000000);
                            c.fill(barLeft, barTop, barLeft + filled, barTop + 2, line.barColor());
                        }
                    }
                }
                stripe = line.heading() ? 0 : stripe + 1;
                top += rowHeight;
            }
        }

        private boolean scrollBy(int pixels) {
            scroll = Math.clamp(scroll + pixels, 0, maxScroll);
            return true;
        }

        private void dragTo(double mouseY) {
            scroll = Math.clamp(Math.round((mouseY - grab - listTop) * maxScroll / (span - thumb)), 0, maxScroll);
        }

        @Override
        protected boolean onScroll(double mouseX, double mouseY, double amount) {
            return scrollBy((int) (-amount * STEP));
        }

        @Override
        protected boolean onKeyDown(int key, int scanCode, int modifiers) {
            if (key == InputConstants.KEY_DOWN) return scrollBy(STEP);
            return key == InputConstants.KEY_UP && scrollBy(-STEP);
        }

        @Override
        protected boolean onPointerDown(double mouseX, double mouseY, int button, boolean doubleClick) {
            if (button != InputConstants.MOUSE_BUTTON_LEFT || maxScroll == 0 || span <= thumb
                    || mouseX < x + width - RIGHT || mouseY < listTop || mouseY >= listTop + span) {
                return false;
            }
            double thumbTop = listTop + (double) (span - thumb) * scroll / maxScroll;
            grab = mouseY >= thumbTop && mouseY < thumbTop + thumb ? mouseY - thumbTop : thumb / 2.0;
            dragTo(mouseY);
            return true;
        }

        @Override
        protected void onPointerDrag(double mouseX, double mouseY, int button, double dx, double dy) {
            if (grab >= 0 && button == InputConstants.MOUSE_BUTTON_LEFT && maxScroll > 0 && span > thumb) dragTo(mouseY);
        }

        @Override
        protected void onPointerUp(double mouseX, double mouseY, int button) {
            grab = -1;
        }
    }
}
