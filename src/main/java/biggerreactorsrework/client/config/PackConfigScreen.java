package biggerreactorsrework.client.config;

import biggerreactorsrework.core.config.PackConfiguration;
import biggerreactorsrework.BiggerReactors;

import biggerreactorsrework.client.GuiThemes;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import steelframe.api.icon.Icons;
import steelframe.api.paint.Canvas;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class PackConfigScreen extends Screen {
    private record Option(String key, int tab, boolean client, boolean appearance, Object fallback) {}
    private record Row(Option option, int y, AbstractWidget control, Button reset) {}
    private static final int PREVIEW_WIDTH = 208, PREVIEW_HEIGHT = 117, PREVIEW_SCALE = 2;
    private static final Map<String, String> PREVIEWS = Map.of(
            "appearance.dark", "dark_backgrounds",
            "AlwaysShowTooltips", "material_tooltips",
            "ClassicInterface", "classic_interface",
            "EnableJEIIntegration", "recipe_viewer",
            "Turbine.GUI.DeltaMB", "turbine_flow_step",
            "Turbine.GUI.DeltaMBShift", "turbine_flow_step",
            "Turbine.GUI.DeltaMBCtrl", "turbine_flow_step",
            "Turbine.GUI.DeltaMBHCtrlShift", "turbine_flow_step");
    private final Screen parent;
    private final List<Option> options = new ArrayList<>();
    private final Map<String, Object> opened = new LinkedHashMap<>(), draft = new LinkedHashMap<>();
    private final Map<String, String> errors = new LinkedHashMap<>();
    private final List<Row> rows = new ArrayList<>();
    private int tab, scroll, panelX, panelWidth, listWidth, contentTop, visibleRows, controlWidth, barRight;
    private String inspected;
    private boolean rebuild, saving;
    private Component saveError = Component.empty();
    private Button done;

    public PackConfigScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        ConfigSettings.clientOptions().forEach((key, value) -> options.add(new Option(key, tabOf(key, 0), true, false, value.getDefault())));
        ConfigSettings.appearanceDefaults().forEach((key, fallback) -> options.add(new Option(key, 0, true, true, fallback)));
        ConfigSettings.serverOptions().forEach((key, value) -> options.add(new Option(key, tabOf(key, 3), false, false, value.getDefault())));
        opened.putAll(ConfigSettings.fileValues(true));
        opened.putAll(ConfigSettings.effectiveServerValues());
        opened.putAll(GuiThemes.globalPreferences());
        draft.putAll(opened);
    }

    /** The tab of the machine an option belongs to; {@code general} for options of no machine. */
    private static int tabOf(String key, int general) {
        return key.startsWith("Reactor.") ? 1 : key.startsWith("Turbine.") ? 2 : key.startsWith("HeatExchanger.") ? 3 : general;
    }

    static Component text(String key, Object... args) {
        return Component.translatable("config.biggerreactorsrework." + key, args);
    }

    private Component name(Option option) { return ConfigSettings.name(option.key); }
    private boolean scripted(Option option) { return !option.client && PackConfiguration.scriptedKeys().contains(option.key); }
    private boolean editable(Option option) {
        return !saving && !scripted(option) && (option.appearance || option.client && ConfigSettings.isLoaded(true)
                || !option.client && minecraft.getSingleplayerServer() != null && ConfigSettings.isLoaded(false));
    }

    @Override
    protected void init() {
        rows.clear();
        panelWidth = Math.clamp((width - 18) * 36 / 100, 110, 224);
        panelX = width - 6 - panelWidth;
        listWidth = panelX - 12;
        contentTop = 30;
        visibleRows = Math.max(1, (height - contentTop - 6) / ConfigControls.ROW);
        barRight = 6 + listWidth - ConfigControls.RESET - 12;
        controlWidth = Math.clamp((barRight - 6) * 42 / 100, 52, 110);
        String[] tabs = {"client", "reactor", "turbine", "machines"};
        int tabWidth = (width - 12 - 6) / 4;
        for (int i = 0; i < 4; i++) {
            int selected = i;
            int x = 6 + i * (tabWidth + 2), w = i == 3 ? width - 6 - x : tabWidth;
            addRenderableWidget(ConfigControls.button(text("tab." + tabs[i]), x, 6, w, 20,
                    button -> { tab = selected; scroll = 0; inspected = null; rebuild = true; }, () -> tab == selected));
        }
        List<Option> current = options.stream().filter(option -> option.tab == tab).toList();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.size() - visibleRows));
        for (int i = scroll; i < Math.min(current.size(), scroll + visibleRows); i++) {
            Option option = current.get(i);
            int y = contentTop + (i - scroll) * ConfigControls.ROW;
            AbstractWidget control;
            if (option.fallback instanceof Boolean) {
                control = new ConfigControls.Toggle(barRight - 34, y + 4, name(option), () -> Boolean.TRUE.equals(draft.get(option.key)),
                        () -> draft.put(option.key, !Boolean.TRUE.equals(draft.get(option.key))));
            } else if (option.fallback instanceof List<?>) {
                control = ConfigControls.button(text("edit_list", ((List<?>) draft.get(option.key)).size()), barRight - controlWidth - 6,
                        y + 1, controlWidth, 20, button -> ConfigSettings.screen(minecraft, new ConfigListScreen(this, name(option),
                                option.key, (List<?>) draft.get(option.key), values -> {
                                    draft.put(option.key, values); rebuild = true;
                                })));
            } else {
                EditBox field = new EditBox(font, barRight - controlWidth - 6, y + 2, controlWidth, 18, name(option));
                field.setMaxLength(option.fallback instanceof String
                        ? Math.max(256, String.valueOf(draft.get(option.key)).length()) : 32);
                field.setValue(String.valueOf(draft.get(option.key)));
                field.setResponder(raw -> {
                    draft.put(option.key, raw);
                    try { ConfigSettings.checkedValue(option.key, raw, option.client); errors.remove(option.key); }
                    catch (IllegalArgumentException error) { errors.put(option.key, error.getMessage()); }
                });
                control = field;
            }
            control.active = editable(option);
            if (scripted(option)) control.setTooltip(Tooltip.create(text("scripted")));
            else if (!editable(option) && !option.client) control.setTooltip(Tooltip.create(text("server_read_only")));
            addRenderableWidget(control);
            Button reset = addRenderableWidget(ConfigControls.icon(Icons.UNDO, text("reset_option"), barRight + 4, y + 1, 20,
                    button -> { draft.put(option.key, option.fallback); errors.remove(option.key); rebuild = true; }));
            reset.setTooltip(Tooltip.create(text("reset_option")));
            rows.add(new Row(option, y, control, reset));
        }
        int footerX = panelX + 8, footerWidth = panelWidth - 16, half = (footerWidth - 4) / 2;
        Button defaults = addRenderableWidget(ConfigControls.button(text("defaults"), footerX, height - 52, half, 20,
                button -> restoreCategory(false)));
        defaults.setTooltip(Tooltip.create(text("category_actions")));
        Button undo = addRenderableWidget(ConfigControls.button(text("undo"), footerX + half + 4, height - 52,
                footerWidth - half - 4, 20, button -> restoreCategory(true)));
        undo.setTooltip(Tooltip.create(text("category_actions")));
        done = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveAndClose())
                .bounds(footerX, height - 28, footerWidth, 20).build());
        updateControls();
    }

    private boolean changed(Option option) {
        try { return !Objects.equals(checked(option), opened.get(option.key)); }
        catch (IllegalArgumentException error) { return true; }
    }

    private Object checked(Option option) {
        return ConfigSettings.checkedValue(option.key, draft.get(option.key), option.client);
    }

    private void restoreCategory(boolean undo) {
        for (Option option : options) if (option.tab == tab && editable(option)) {
            draft.put(option.key, undo ? opened.get(option.key) : option.fallback);
            errors.remove(option.key);
        }
        saveError = Component.empty();
        rebuild = true;
    }

    private void updateControls() {
        for (Row row : rows) {
            row.control.active = editable(row.option);
            row.reset.active = editable(row.option) && !Objects.equals(draft.get(row.option.key), row.option.fallback);
        }
        if (done != null) done.active = !saving && options.stream().noneMatch(option -> editable(option) && errors.containsKey(option.key));
    }

    private void prepare(int mouseX, int mouseY) {
        if (rebuild) {
            rebuild = false;
            rebuildWidgets();
        }
        updateControls();
        for (Row row : rows) if (mouseX >= 6 && mouseX < panelX - 6 && mouseY >= row.y && mouseY < row.y + 24
                || row.control.isFocused() || row.reset.isFocused()) inspected = row.option.key;
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        prepare(mouseX, mouseY);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        drawPanels(ConfigControls.canvas(g));
    }
    //?} else {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        prepare(mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        drawPanels(ConfigControls.canvas(g));
    }
    *///?}

    private void drawPanels(Canvas c) {
        for (Row row : rows) {
            boolean focused = Objects.equals(inspected, row.option.key);
            c.fill(6, row.y, barRight, row.y + 22, focused ? 0x99000000 : 0x66000000);
            if (focused && editable(row.option)) c.fill(6, row.y, 8, row.y + 22, ConfigControls.ACCENT);
            if (errors.containsKey(row.option.key)) c.fill(row.control.getX() - 1, row.y + 1,
                    row.control.getX() + row.control.getWidth() + 1, row.y + 22, 0xFF8B3333);
            c.scrollingText(name(row.option).getString(), 14, row.y + 7,
                    Math.max(1, row.control.getX() - 20), editable(row.option) ? ConfigControls.TEXT : ConfigControls.MUTED);
        }
        c.fill(panelX, contentTop, panelX + panelWidth, height - 6, 0xB4101014);
        c.fill(panelX, contentTop, panelX + panelWidth, contentTop + 1, ConfigControls.ACCENT);
        Option selected = options.stream().filter(option -> option.key.equals(inspected) && option.tab == tab).findFirst().orElse(null);
        int y = contentTop + 8;
        Component heading = selected == null ? title : name(selected);
        Component description = selected == null ? text("intro") : ConfigSettings.description(selected.key);
        y = paragraph(c, heading, y, ConfigControls.ACCENT);
        y = paragraph(c, description, y + 4, ConfigControls.TEXT);
        if (selected != null) {
            y = paragraph(c, text("default_value", String.valueOf(selected.fallback)), y + 6, ConfigControls.MUTED);
            if (!selected.appearance) y = paragraph(c, ConfigSettings.range(selected.key), y + 4, ConfigControls.MUTED);
            if (scripted(selected)) y = paragraph(c, text("scripted"), y + 4, ConfigControls.ACCENT);
            else if (!editable(selected) && !selected.client) y = paragraph(c, text("server_read_only"), y + 4, ConfigControls.MUTED);
            if (errors.containsKey(selected.key)) y = paragraph(c, text("invalid_value"), y + 4, ConfigControls.ERROR);
            preview(c, selected.key, y + 8);
        }
        if (!saveError.getString().isEmpty()) paragraph(c, saveError, contentTop + 8, ConfigControls.ERROR);
        List<Option> current = options.stream().filter(option -> option.tab == tab).toList();
        if (current.size() > visibleRows) {
            int track = visibleRows * 24, thumb = Math.max(12, track * visibleRows / current.size());
            int top = contentTop + (track - thumb) * scroll / Math.max(1, current.size() - visibleRows);
            c.fill(panelX - 9, top, panelX - 7, top + thumb, 0xFFBFBFBF);
        }
    }

    private int paragraph(Canvas c, Component value, int y, int color) {
        for (var line : font.split(value, panelWidth - 16)) {
            if (y + 9 > height - 60) break;
            c.text(line, panelX + 8, y, color);
            y += 10;
        }
        return y;
    }

    private void preview(Canvas c, String key, int y) {
        String file = PREVIEWS.get(key);
        int x = panelX + 8, w = Math.min(PREVIEW_WIDTH, panelWidth - 16), h = w * PREVIEW_HEIGHT / PREVIEW_WIDTH;
        if (file == null || y + h + 1 > height - 60) return;
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3C5A60);
        c.texture(BiggerReactors.modid + ":textures/gui/config/" + file + ".png", x, y, w, h, 0, 0,
                PREVIEW_WIDTH * PREVIEW_SCALE, PREVIEW_HEIGHT * PREVIEW_SCALE, PREVIEW_WIDTH * PREVIEW_SCALE, PREVIEW_HEIGHT * PREVIEW_SCALE, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x < panelX && y >= contentTop && vertical != 0) {
            scroll -= (int) Math.signum(vertical); rebuild = true; return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private void saveAndClose() {
        Map<String, Object> client = new LinkedHashMap<>(), server = new LinkedHashMap<>();
        try {
            for (Option option : options) if (editable(option) && !option.appearance && changed(option))
                (option.client ? client : server).put(option.key, checked(option));
            if (!client.isEmpty()) ConfigSettings.saveValues(true, client);
            if (options.stream().anyMatch(option -> option.appearance && changed(option))) {
                Map<String, Object> appearance = new LinkedHashMap<>();
                for (Option option : options) if (option.appearance) appearance.put(option.key, checked(option));
                GuiThemes.setGlobalPreferences(appearance);
            }
            if (server.isEmpty()) { onClose(); return; }
            var localServer = minecraft.getSingleplayerServer();
            if (localServer == null) throw new IllegalStateException("Server settings are read-only");
            saving = true;
            localServer.execute(() -> {
                try {
                    ConfigSettings.saveValues(false, server);
                    minecraft.execute(() -> { saving = false; onClose(); });
                } catch (RuntimeException error) {
                    BiggerReactors.LOGGER.error("Could not save server configuration", error);
                    minecraft.execute(() -> { saving = false; saveError = text("save_failed"); });
                }
            });
        } catch (RuntimeException error) {
            BiggerReactors.LOGGER.error("Could not save configuration", error);
            saveError = text("save_failed");
        }
    }

    @Override
    public void onClose() { if (!saving) ConfigSettings.screen(minecraft, parent); }

    @Override public boolean shouldCloseOnEsc() { return !saving; }
}
