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
    /** Added 2026-12-25: blutonium owed to the next ingots taken out, in mB (0 to one ingot), so they follow the mix in order. */
    private double blutoniumDebt = 0;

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
        if (fuel == 0) emptied();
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

    /** Added 2026-12-25: what a run of ingots taken out of the reactor is made of. */
    public enum Ingot { URANIUM, BLUTONIUM, CYANITE }

    /** Added 2026-12-25: a run of whole ingots of one kind taken out of the reactor. */
    public record IngotRun(Ingot kind, int count) {
        public static final IngotRun NONE = new IngotRun(Ingot.URANIUM, 0);
    }

    /** Blutonium part of the fuel, in mB. */
    public long blutonium() {
        return fuel <= 0 ? 0 : Math.clamp(Math.round(fuel * blutoniumShare), 0, fuel);
    }

    private void emptied() {
        blutoniumShare = 0;
        blutoniumDebt = 0;
    }

    /**
     * The next ingots taken out of the fuel, at most max, all of one kind. Each ingot adds the blutonium share times one
     * ingot to a debt; once the debt reaches a whole ingot the ingot is blutonium. A kind without a whole ingot left gives
     * way to the other. force picks the kind regardless of the debt. With round, once neither kind has a whole ingot and
     * the waste has none either, but fuel and waste together make one, one cyanite ingot comes out: all the waste first,
     * then the fuel in the proportion of the mix. Anything smaller stays in the reactor.
     */
    public IngotRun nextIngots(long ingot, int max, @Nullable Boolean force, boolean round) {
        return ingots(ingot, max, force, round, true);
    }

    /** Takes out the ingots nextIngots gives, with the same arguments. */
    public IngotRun takeIngots(long ingot, int max, @Nullable Boolean force, boolean round) {
        return ingots(ingot, max, force, round, false);
    }

    private IngotRun ingots(long ingot, int max, @Nullable Boolean force, boolean round, boolean simulated) {
        if (ingot <= 0 || max <= 0 || fuel <= 0) return IngotRun.NONE;
        long reserve = partialUsed > 0 ? 1 : 0;
        long total = fuel, blutonium = blutonium();
        double debt = Math.clamp(blutoniumDebt, 0, ingot);
        Boolean kind = null;
        int count = 0;
        while (count < max && total - ingot >= reserve) {
            boolean canBlutonium = blutonium >= ingot, canUranium = total - blutonium >= ingot;
            double next = debt + (double) blutonium / total * ingot;
            boolean blue = force != null ? force : next >= ingot ? canBlutonium : !canUranium;
            if (blue ? !canBlutonium : !canUranium) break;
            if (kind != null && kind != blue) break;
            kind = blue;
            debt = Math.clamp(blue ? next - ingot : next, 0, ingot);
            total -= ingot;
            if (blue) blutonium -= ingot;
            count++;
        }
        if (count == 0) return round && force == null ? roundToCyanite(ingot, reserve, simulated) : IngotRun.NONE;
        if (!simulated) {
            fuel = total;
            blutoniumShare = total == 0 ? 0 : (double) blutonium / total;
            blutoniumDebt = debt;
            if (fuel == 0) emptied();
        }
        return new IngotRun(kind ? Ingot.BLUTONIUM : Ingot.URANIUM, count);
    }

    private IngotRun roundToCyanite(long ingot, long reserve, boolean simulated) {
        long blutonium = blutonium(), uranium = fuel - blutonium;
        if (blutonium >= ingot || uranium >= ingot || waste >= ingot) return IngotRun.NONE;
        long fromFuel = ingot - waste;
        if (fromFuel > fuel - reserve) return IngotRun.NONE;
        long blue = Math.min(blutonium, Math.max(fromFuel - uranium, Math.round(fromFuel * blutoniumShare)));
        if (!simulated) {
            long left = fuel - fromFuel;
            waste = 0;
            blutoniumShare = left == 0 ? 0 : (double) (blutonium - blue) / left;
            fuel = left;
            if (fuel == 0) emptied();
        }
        return new IngotRun(Ingot.CYANITE, 1);
    }

    public double blutoniumDebt() {
        return blutoniumDebt;
    }

    public void restoreDebt(double debt) {
        blutoniumDebt = fuel <= 0 || Double.isNaN(debt) ? 0 : Math.max(0, debt);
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
            if (fuel == 0) emptied();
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
        if (fuel <= 0) emptied();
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
        compound.put("blutoniumDebt", blutoniumDebt);
        return compound;
    }

    @Override
    public void load(@Nonnull DataCompound compound) {
        fuel = Math.max(0, compound.getLong("fuel"));
        waste = Math.max(0, compound.getLong("waste"));
        partialUsed = biggerreactorsrework.core.util.SavedValues.nonNegative(compound.getDouble("partialUsed"), 0);
        if (partialUsed >= 1 || fuel == 0) partialUsed = 0;
        blutoniumShare = fuel == 0 ? 0 : valid(compound.getDouble("blutoniumShare"));
        double debt = compound.getDouble("blutoniumDebt");
        blutoniumDebt = fuel == 0 || !Double.isFinite(debt) ? 0 : Math.max(0, debt);
    }
}
