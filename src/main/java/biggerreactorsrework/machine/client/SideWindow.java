package biggerreactorsrework.machine.client;

import biggerreactorsrework.client.screen.MachineScreen;
import biggerreactorsrework.machine.containers.IndustrialProcessorContainer;
import biggerreactorsrework.machine.side.RelativeFace;
import biggerreactorsrework.machine.side.SideConfiguration;
import biggerreactorsrework.machine.side.SideRoute;
import biggerreactorsrework.machine.side.SideRules;
import biggerreactorsrework.machine.side.Transmission;
import biggerreactorsrework.machine.state.IndustrialProcessorState;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import steelframe.api.icon.Icon;
import steelframe.api.icon.Icons;
import steelframe.api.paint.Canvas;
import steelframe.api.screen.Panel;
import steelframe.api.screen.Tab;
import steelframe.api.screen.Window;
import steelframe.api.style.Style;
import steelframe.api.widget.Button;
import steelframe.api.widget.Widget;
import steelframe.api.widget.WidgetState;

/** Routes of each face of the processor, one side tab per material, with the faces unfolded as a cross. */
final class SideWindow {
    private static final int WIDTH = 164, HEIGHT = 119, CLEAR = 18;

    private final IndustrialProcessorContainer menu;
    private final Supplier<IndustrialProcessorState> state;
    private final SideConfiguration sides = new SideConfiguration(SideRules.INDUSTRIAL_PROCESSOR);
    private Transmission shown = Transmission.ITEM;

    SideWindow(IndustrialProcessorContainer menu, Supplier<IndustrialProcessorState> state) {
        this.menu = menu;
        this.state = state;
    }

    Transmission shown() {
        return shown;
    }

    private static Component text(String key) {
        return Component.translatable("screen.biggerreactorsrework.side_config" + key);
    }

    Window window() {
        Window window = Window.of(MachineScreen.SIDES_WINDOW, text(""), WIDTH, HEIGHT)
                .titleWhen(() -> Component.translatable("screen.biggerreactorsrework.side_config.type",
                        Component.translatable(shown.translationKey())))
                .headerButton(Button.icon(Icons.AUTO_INPUT, () -> menu.executeRequest(automation(), 0))
                        .activeWhen(this::automated)
                        .disabledWhen(() -> !automatic(), Component.empty())
                        .tooltip(this::automationTooltip))
                .content(this::content);
        for (Transmission transmission : Transmission.VALUES) {
            window.tab(Tab.left(icon(transmission), Component.translatable(transmission.translationKey()))
                    .selectedWhen(() -> shown == transmission)
                    .onClick(() -> shown = transmission));
        }
        return window;
    }

    private static Icon icon(Transmission transmission) {
        return switch (transmission) {
            case ITEM -> Icons.ITEMS;
            case FLUID -> Icons.FLUIDS;
            case ENERGY -> Icons.ENERGY;
        };
    }

    private boolean automatic() {
        return shown != Transmission.ENERGY;
    }

    private List<Component> automationTooltip() {
        if (!automatic()) return List.of(text(".cant_eject"));
        return List.of(text(shown == Transmission.FLUID ? ".auto_input_fluid" : ".auto_input"),
                text(automated() ? ".on" : ".off").copy().withStyle(ChatFormatting.GRAY),
                text(".auto.toggle").copy().withStyle(ChatFormatting.DARK_GRAY));
    }

    private IndustrialProcessorState state() {
        return state.get();
    }

    private String automation() {
        return shown == Transmission.FLUID ? "autoInputFluid" : "autoInput";
    }

    private boolean automated() {
        return automatic() && (shown == Transmission.FLUID ? state().autoInputFluid : state().autoInput);
    }

    private SideRoute route(RelativeFace face) {
        sides.unpack(Transmission.ITEM, state().itemSides);
        sides.unpack(Transmission.FLUID, state().fluidSides);
        sides.unpack(Transmission.ENERGY, state().energySides);
        return sides.get(face, shown);
    }

    private void content(Panel panel) {
        panel.paint(c -> {
            c.glass(42, 9, 80, 12);
            // Output faces always push on their own; only the input can be switched.
            Component mode = text(!automatic() ? ".no_eject" : automated() ? ".auto.both" : ".auto.eject");
            c.displayText(mode.getString(), 45, 11, 74);
            String caption = text(".slots").getString();
            int width = Math.min(c.font().width(caption), WIDTH - 8);
            c.scrollingPanelText(caption, (WIDTH - width) / 2, 104, width, c.theme().textMuted());
        });
        panel.add(new Face(RelativeFace.UP), 71, 30);
        panel.add(new Face(RelativeFace.LEFT), 48, 53);
        panel.add(new Face(RelativeFace.FRONT), 71, 53);
        panel.add(new Face(RelativeFace.RIGHT), 94, 53);
        panel.add(new Face(RelativeFace.BACK), 48, 76);
        panel.add(new Face(RelativeFace.DOWN), 71, 76);
        panel.add(Button.icon(Icons.CLEAR_SIDES, () -> all(true)).onRightClick(() -> all(false)).size(CLEAR, CLEAR).tooltip(() -> {
            route(RelativeFace.FRONT);
            SideRoute target = sides.batchTarget(shown, true);
            Component all = text(".clear_all").copy().withStyle(ChatFormatting.GRAY);
            return IndustrialProcessorScreen.clearsAll() || target == SideRoute.NONE ? List.of(text(".clear"), all)
                    : List.of(Component.translatable("screen.biggerreactorsrework.side_config.increment",
                            Component.translatable(target.translationKey()).withColor(target.color() & 0xFFFFFF)), all);
        }), 136, 77);
    }

    private ItemStack neighbor(RelativeFace face) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return ItemStack.EMPTY;
        BlockPos pos = menu.machinePos();
        BlockState machine = level.getBlockState(pos);
        if (!machine.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return ItemStack.EMPTY;
        Direction side = face.toDirection(machine.getValue(BlockStateProperties.HORIZONTAL_FACING));
        return NeighborIcon.of(level, pos.relative(side), side.getOpposite());
    }

    private void all(boolean forward) {
        if (IndustrialProcessorScreen.clearsAll()) menu.executeRequest("sideClearAll", 0);
        else menu.executeRequest("sideBatch", shown.ordinal() * 2 + (forward ? 0 : 1));
    }

    /** One face: a button in the color of its route, with the block that touches it. */
    private final class Face extends Widget<Face> {
        static final int SIZE = 22;
        private final RelativeFace face;

        Face(RelativeFace face) {
            super(SIZE, SIZE);
            this.face = face;
            tooltip(this::lines);
        }

        private boolean locked() {
            return face == RelativeFace.FRONT;
        }

        private List<Component> lines() {
            Component name = Component.translatable(face.translationKey());
            if (locked()) return List.of(name, text(".locked").copy().withStyle(ChatFormatting.GRAY));
            SideRoute route = route(face);
            List<Component> lines = new ArrayList<>(List.of(name,
                    Component.translatable(route.translationKey()).withColor(route.color() & 0xFFFFFF)));
            ItemStack neighbor = neighbor(face);
            if (!neighbor.isEmpty()) lines.add(neighbor.getHoverName());
            lines.add(text(".cycle.hint").copy().withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }

        @Override
        protected void paint(Canvas c, Style style, WidgetState state, int mouseX, int mouseY) {
            style.button(c, x, y, SIZE, SIZE, locked() ? new WidgetState(false, false, false, true, false) : state);
            SideRoute route = route(face);
            if (!locked() && route != SideRoute.NONE) {
                c.fill(x + 2, y + 2, x + SIZE - 2, y + SIZE - 2, route.color());
                if (state.showsHover()) c.fill(x + 2, y + 2, x + SIZE - 2, y + SIZE - 2, 0x33FFFFFF);
            }
            ItemStack neighbor = neighbor(face);
            if (!neighbor.isEmpty()) c.item(neighbor, x + 3, y + 3);
            style.focusRing(c, x, y, SIZE, SIZE, state);
        }

        @Override
        protected boolean focusable() {
            return !locked();
        }

        private boolean cycle(boolean forward) {
            if (locked()) return false;
            MachineScreen.clickSound();
            menu.executeRequest("sideCycle", face.ordinal() * 8 + shown.ordinal() * 2 + (forward ? 0 : 1));
            return true;
        }

        @Override
        protected boolean onPointerDown(double mouseX, double mouseY, int button, boolean doubleClick) {
            boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
            return (left || button == InputConstants.MOUSE_BUTTON_RIGHT) && cycle(left);
        }

        @Override
        protected boolean onActivate() {
            return cycle(true);
        }
    }
}
