package biggerreactorsrework.multiblocks.heatexchanger.state;

import biggerreactorsrework.multiblocks.heatexchanger.tiles.HeatExchangerFluidPortTile;
import biggerreactorsrework.core.client.gui.GuiSync;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public class HeatExchangerFluidPortState implements GuiSync.IGUIPacket {

    /**
     * The direction of the port. True for input, false for output.
     */
    public boolean direction = false;
    public boolean automaticDirection;
    public boolean maintenanceCold;

    /**
     * The channel type this is connected to.
     * If true: red for input, blue for output (condenser).
     * If false: blue for input, red for output (evaporator).
     */
    public boolean condenser = false;

    /**
     * The tile whose information this belongs to.
     */
    HeatExchangerFluidPortTile heatExchangerFluidPortTile;

    public HeatExchangerFluidPortState(HeatExchangerFluidPortTile heatExchangerFluidPortTile) {
        this.heatExchangerFluidPortTile = heatExchangerFluidPortTile;
    }

    @Override
    public void read(@Nonnull Map<?, ?> data) {
        maintenanceCold=Boolean.TRUE.equals(data.get("maintenanceCold"));
        // Modified 2026-10-30: resource ports share the terminal's appearance, not its menu origin.
        heatExchangerFluidPortTile.readAppearance(data);
        this.direction = (Boolean) data.get("direction");
        automaticDirection = Boolean.TRUE.equals(data.get("automaticDirection"));
        this.condenser = (Boolean) data.get("condenser");
    }

    @Override
    @Nullable
    public Map<?, ?> write() {
        this.heatExchangerFluidPortTile.updateState();
        HashMap<String, Object> data = new HashMap<>();
        data.put("appearancePos", heatExchangerFluidPortTile.writeAppearance());

        data.put("direction", this.direction);
        data.put("automaticDirection", automaticDirection);
        data.put("condenser", this.condenser);

        data.put("maintenanceCold",maintenanceCold);
        return data;
    }
}
