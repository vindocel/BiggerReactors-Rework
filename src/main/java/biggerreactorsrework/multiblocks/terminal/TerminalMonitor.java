package biggerreactorsrework.multiblocks.terminal;

import java.util.Collection;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Added 2026-12-23: keeps the terminals of one multiblock up to date without flickering between two conditions. */
public final class TerminalMonitor {
    /** Ticks a condition has to outlast the shown one, so a flow near its limit does not blink the screen. */
    public static final int HOLD = 20;
    private static final int INTERVAL = 5;

    @Nullable
    private TerminalStatus held;
    private int pressure;
    private int cooldown;

    public TerminalStatus observe(boolean running, @Nullable TerminalStatus found) {
        if (found == held) pressure = Math.max(0, pressure - 1);
        else if (found == null && !running || ++pressure >= HOLD) {
            held = found;
            pressure = 0;
        }
        return held != null ? held : running ? TerminalStatus.ACTIVE : TerminalStatus.IDLE;
    }

    public <T extends BlockEntity & TerminalTile> void tick(Level level, Collection<T> terminals, boolean running, @Nullable TerminalStatus found,
                                                            Function<TerminalStatus, TerminalDisplay> snapshot) {
        var status = observe(running, found);
        if (--cooldown > 0) return;
        cooldown = INTERVAL;
        var display = snapshot.apply(status);
        for (T terminal : terminals) {
            if (display.equals(terminal.terminalDisplay())) continue;
            terminal.setTerminalDisplay(display);
            level.sendBlockUpdated(terminal.getBlockPos(), terminal.getBlockState(), terminal.getBlockState(), 2);
        }
    }

    public void reset() {
        held = null;
        pressure = cooldown = 0;
    }
}
