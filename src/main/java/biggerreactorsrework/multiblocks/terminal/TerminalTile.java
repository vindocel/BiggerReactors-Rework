package biggerreactorsrework.multiblocks.terminal;

/** Added 2026-12-23: a terminal whose screen in the world follows its multiblock. */
public interface TerminalTile {
    TerminalDisplay terminalDisplay();

    void setTerminalDisplay(TerminalDisplay display);
}
