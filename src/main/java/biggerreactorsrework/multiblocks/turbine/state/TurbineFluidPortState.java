package biggerreactorsrework.multiblocks.turbine.state;

import biggerreactorsrework.multiblocks.turbine.tiles.TurbineFluidPortTile;
import biggerreactorsrework.core.client.gui.GuiSync;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public class TurbineFluidPortState implements GuiSync.IGUIPacket {

    /**
     * The direction of the port. True for input, false for output.
     */
    public boolean direction = false;
    public boolean automaticDirection;

    /**
     * The tile whose information this belongs to.
     */
    TurbineFluidPortTile turbineFluidPortTile;

    public TurbineFluidPortState(TurbineFluidPortTile turbineFluidPortTile) {
        this.turbineFluidPortTile = turbineFluidPortTile;
    }

    @Override
    public void read(@Nonnull Map<?, ?> data) {
        // Modified 2026-10-30: resource ports share the terminal's appearance, not its menu origin.
        turbineFluidPortTile.readAppearance(data);
        direction = (Boolean) data.get("direction");
        automaticDirection = Boolean.TRUE.equals(data.get("automaticDirection"));
    }

    @Override
    @Nullable
    public Map<?, ?> write() {
        turbineFluidPortTile.updateState();
        HashMap<String, Object> data = new HashMap<>();
        data.put("appearancePos", turbineFluidPortTile.writeAppearance());

        data.put("direction", direction);
        data.put("automaticDirection", automaticDirection);

        return data;
    }
}
