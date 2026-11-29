package biggerreactorsrework.multiblocks.reactor.state;

import biggerreactorsrework.multiblocks.reactor.tiles.ReactorAccessPortTile;
import biggerreactorsrework.core.client.gui.GuiSync;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public class ReactorAccessPortState implements GuiSync.IGUIPacket {

    /**
     * The direction of the port. True for input, false for output.
     */
    public boolean direction = false;

    /**
     * Allows fuel or waste to be extracted. True for fuel extraction, false for waste extraction.
     */
    public boolean recoverFuel = false;
    public boolean autoInput;
    public boolean autoExtract;

    /**
     * The tile whose information this belongs to.
     */
    ReactorAccessPortTile reactorAccessPortTile;

    public ReactorAccessPortState(ReactorAccessPortTile reactorAccessPortTile) {
        this.reactorAccessPortTile = reactorAccessPortTile;
    }

    @Override
    public void read(@Nonnull Map<?, ?> data) {
        // Modified 2026-10-30: resource ports share the terminal's appearance, not its menu origin.
        reactorAccessPortTile.readAppearance(data);
        direction = (Boolean) data.get("direction");
        recoverFuel = (Boolean) data.get("recoverFuel");
        autoInput = Boolean.TRUE.equals(data.get("autoInput"));
        autoExtract = Boolean.TRUE.equals(data.get("autoExtract"));
    }

    @Override
    @Nullable
    public Map<?, ?> write() {
        reactorAccessPortTile.updateState();
        HashMap<String, Object> data = new HashMap<>();
        data.put("appearancePos", reactorAccessPortTile.writeAppearance());

        data.put("direction", direction);
        data.put("recoverFuel", recoverFuel);
        data.put("autoInput", autoInput);
        data.put("autoExtract", autoExtract);

        return data;
    }
}
