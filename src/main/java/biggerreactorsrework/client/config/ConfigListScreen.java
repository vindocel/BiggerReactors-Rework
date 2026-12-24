package biggerreactorsrework.client.config;

//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import steelframe.api.icon.Icons;
import steelframe.api.paint.Canvas;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class ConfigListScreen extends Screen {
    private final Screen parent;
    private final String key;
    private final List<String> entries = new ArrayList<>();
    private final Consumer<List<?>> apply;
    private int scroll, pageSize;
    private boolean rebuild;
    private Component error = Component.empty();

    ConfigListScreen(Screen parent, Component title, String key, List<?> values, Consumer<List<?>> apply) {
        super(title);
        this.parent = parent;
        this.key = key;
        this.apply = apply;
        values.forEach(value -> entries.add(value.toString()));
    }

    @Override
    protected void init() {
        int rowWidth = Math.min(380, width - 24), left = (width - rowWidth) / 2;
        int top = 32 + font.split(hint(), width - 24).size() * 10;
        pageSize = Math.max(1, (height - top - 58) / 24);
        scroll = Math.clamp(scroll, 0, Math.max(0, entries.size() - pageSize));
        for (int i = scroll; i < Math.min(entries.size(), scroll + pageSize); i++) {
            int index = i, y = top + (i - scroll) * 24;
            var input = new EditBox(font, left, y, rowWidth - 26, 20, title);
            input.setMaxLength(256);
            input.setValue(entries.get(i));
            input.setResponder(value -> { entries.set(index, value); error = Component.empty(); });
            addRenderableWidget(input);
            addRenderableWidget(ConfigControls.icon(Icons.CLOSE, Component.translatable("selectWorld.delete"), left + rowWidth - 20, y, 20,
                    button -> { entries.remove(index); rebuild = true; }));
        }
        var add = addRenderableWidget(ConfigControls.button(PackConfigScreen.text("add_entry"), left, height - 50,
                rowWidth, 20, button -> { entries.add(""); scroll = Math.max(0, entries.size() - pageSize); rebuild = true; }));
        add.active = entries.size() < 1024;
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(left, height - 26, (rowWidth - 4) / 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
            try {
                @SuppressWarnings("unchecked")
                List<?> values = (List<?>) ConfigSettings.checkedValue(key,
                        entries.stream().map(String::trim).filter(value -> !value.isEmpty()).toList(), false);
                apply.accept(values);
                onClose();
            } catch (IllegalArgumentException invalid) { error = PackConfigScreen.text("invalid_entry"); }
        }).bounds(left + (rowWidth + 4) / 2, height - 26, rowWidth / 2 - 2, 20).build());
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        prepare();
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        drawTexts(ConfigControls.canvas(g));
    }
    //?} else {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        prepare();
        super.render(g, mouseX, mouseY, partialTick);
        drawTexts(ConfigControls.canvas(g));
    }
    *///?}

    private void prepare() {
        if (rebuild) {
            rebuild = false;
            rebuildWidgets();
        }
    }

    private void drawTexts(Canvas c) {
        c.text(title, (width - font.width(title)) / 2, 10, ConfigControls.ACCENT);
        Component hint = error.getString().isEmpty() ? hint() : error;
        int y = 27;
        for (var line : font.split(hint, width - 24)) {
            c.text(line, 12, y, error.getString().isEmpty() ? ConfigControls.TEXT : ConfigControls.ERROR);
            y += 10;
        }
    }

    private Component hint() {
        return PackConfigScreen.text("list_hint");
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0) { scroll -= (int) Math.signum(vertical); rebuild = true; return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public void onClose() { ConfigSettings.screen(minecraft, parent); }
}
