package biggerreactorsrework.multiblocks.reactor.simulation.base;

import biggerreactorsrework.multiblocks.reactor.simulation.IReactorSimulation;
import biggerreactorsrework.core.serialization.ISerializable;
import biggerreactorsrework.core.serialization.DataCompound;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class FuelTank implements IReactorSimulation.IFuelTank, ISerializable {

    private final long capacity;

    private long fuel = 0;
    private long waste = 0;
    /** Added 2026-12-24: part of the fuel (not the waste) that came in as blutonium; only drawn, never used by the simulation. */
    private double blutoniumShare = 0;

    private double partialUsed = 0;

    private double burnedLastTick = 0;

    public FuelTank(long capacity) {
        this.capacity = capacity;
    }

    // Modified 2026-11-02: only unconsumed fuel can pay for heat, including the final fractional unit.
    public double usableFuel() { return Math.max(0, fuel - partialUsed); }

    double fuelForBurnRate(long wasteAllowance) {
        return usableFuel() + Math.min(wasteAllowance, waste + partialUsed);
    }

    public void burn(double amount) {
        burnedLastTick = 0;
        if (!Double.isFinite(amount) || amount <= 0 || fuel <= 0) return;
        double available = usableFuel();
        double consumed = Math.min(amount, available);
        if (consumed <= 0) return;
        double toProcess = partialUsed + consumed;
        long whole = Math.min(fuel, (long) toProcess);
        fuel -= whole;
        waste = waste > Long.MAX_VALUE - whole ? Long.MAX_VALUE : waste + whole;
        partialUsed = fuel == 0 ? 0 : Math.max(0, toProcess - whole);
        if (fuel == 0) blutoniumShare = 0;
        burnedLastTick = consumed;
    }

    @Override
    public long capacity() {
        return capacity;
    }

    @Override
    public long totalStored() {
        // Modified 2026-10-30: retain overfilled stock without wrapping its sum.
        return fuel > Long.MAX_VALUE - waste ? Long.MAX_VALUE : fuel + waste;
    }

    @Override
    public long fuel() {
        return fuel;
    }

    @Override
    public long waste() {
        return waste;
    }

    @Override
    public long insertFuel(long amount, boolean simulated) {
        return insertFuel(amount, 0, simulated);
    }

    @Override
    public long insertFuel(long amount, double share, boolean simulated) {
        if (totalStored() >= capacity) {
            // if we are overfilled, then we need to *not* insert more
            return 0;
        }

        amount = Math.max(0, Math.min(amount, capacity - totalStored()));

        if (!simulated && amount > 0) {
            blutoniumShare = mix(fuel, blutoniumShare, amount, share);
            fuel += amount;
        }

        return amount;
    }

    /** Share of a mix weighted by the fuel each part brings. */
    public static double mix(long fuelA, double shareA, long fuelB, double shareB) {
        double total = (double) Math.max(0, fuelA) + Math.max(0, fuelB);
        if (!(total > 0)) return 0;
        return valid((Math.max(0, fuelA) * valid(shareA) + Math.max(0, fuelB) * valid(shareB)) / total);
    }

    /** Added 2026-12-24: steps of blue between uranium (0) and blutonium fuel drawn in the rods. */
    public static final int ROD_STEPS = 4;

    /** A little of either fuel always moves the color one step away from the other. */
    public static int rodStep(long fuel, double share) {
        int steps = ROD_STEPS;
        if (fuel <= 0 || !(share > 0)) return 0;
        if (share >= 1) return steps;
        return Math.clamp(Math.round(share * steps), 1, steps - 1);
    }

    /**
     * Rows of the rod picture covered by waste and blutonium together, between the waste rows and the whole stock.
     * A little blutonium or uranium keeps at least one row while there is room.
     */
    public static int terminalRows(int wasteRows, int storedRows, long waste, long blutonium, long uranium, long capacity, int size) {
        int rows = Math.clamp(biggerreactorsrework.multiblocks.terminal.TerminalDisplay.pixels(waste + blutonium, capacity, size), wasteRows, storedRows);
        if (blutonium > 0 && rows == wasteRows && rows < storedRows) rows++;
        if (uranium > 0 && rows == storedRows && rows > wasteRows + (blutonium > 0 ? 1 : 0)) rows--;
        return blutonium > 0 ? rows : wasteRows;
    }

    public static double valid(double share) {
        return Double.isNaN(share) ? 0 : Math.clamp(share, 0, 1);
    }

    @Override
    public double blutoniumShare() {
        return blutoniumShare;
    }

    @Override
    public long insertWaste(long amount, boolean simulated) {
        if (totalStored() >= capacity) {
            // if we are overfilled, then we need to *not* insert more
            return 0;
        }

        amount = Math.max(0, Math.min(amount, capacity - totalStored()));

        if (!simulated) {
            waste += amount;
        }

        return amount;
    }

    @Override
    public long extractFuel(long amount, boolean simulated) {
        amount = Math.max(0, Math.min(fuel - (partialUsed > 0 ? 1 : 0), amount));
        if (!simulated) {
            fuel -= amount;
            if (fuel == 0) blutoniumShare = 0;
        }
        return amount;
    }

    @Override
    public long extractWaste(long amount, boolean simulated) {
        amount = Math.max(0, Math.min(waste, amount));
        if (!simulated) {
            waste -= amount;
        }
        return amount;
    }

//? if =26.1.2 || =26.3 {
    @Override
    public void restoreStored(long fuel, long waste) {
        this.fuel = fuel;
        this.waste = waste;
        if (fuel <= 0) blutoniumShare = 0;
    }

    @Override
    public void restoreStored(long fuel, long waste, double share) {
        restoreStored(fuel, waste);
        if (fuel > 0) blutoniumShare = valid(share);
    }

    @Override
    public double burnedLastTick() {
//?} else if =1.21.1 {
/*    @Override
    public double burnedLastTick() {
*/
//?}
        return burnedLastTick;
    }

    @Nullable
    @Override
    public DataCompound save() {
        DataCompound compound = new DataCompound();
        compound.put("fuel", fuel);
        compound.put("waste", waste);
        compound.put("partialUsed", partialUsed);
        compound.put("blutoniumShare", blutoniumShare);
        return compound;
    }

    @Override
    public void load(@Nonnull DataCompound compound) {
        fuel = Math.max(0, compound.getLong("fuel"));
        waste = Math.max(0, compound.getLong("waste"));
        partialUsed = biggerreactorsrework.core.util.SavedValues.nonNegative(compound.getDouble("partialUsed"), 0);
        if (partialUsed >= 1 || fuel == 0) partialUsed = 0;
        blutoniumShare = fuel == 0 ? 0 : valid(compound.getDouble("blutoniumShare"));
    }
}
