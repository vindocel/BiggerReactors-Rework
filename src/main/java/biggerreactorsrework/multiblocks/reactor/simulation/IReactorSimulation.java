package biggerreactorsrework.multiblocks.reactor.simulation;

import biggerreactorsrework.registries.FluidTransitionRegistry;
import biggerreactorsrework.registries.ReactorModeratorRegistry;
import biggerreactorsrework.core.debug.IDebuggable;
import biggerreactorsrework.core.serialization.ISerializable;
import biggerreactorsrework.core.serialization.DataCompound;
import biggerreactorsrework.core.util.NonnullDefault;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@NonnullDefault
public interface IReactorSimulation extends ISerializable, IDebuggable {

    /**
     * tick the reactor simulation
     * call this even if inactive, as there can be some inactive decay
     */
    void tick(boolean active);
    default biggerreactorsrework.thermal.ThermalSnapshot thermal() { return biggerreactorsrework.thermal.ThermalSnapshot.EMPTY; }
    default double burnFraction() { return 1; }
    default double outputLimit() { return 1; }
    default double retainedOutputFraction() { return 0; }
    default int manifoldContacts() { return 0; }

    /** Complete a pending calculation once before saving or moving fuel. */
    default void settle() { }


    @Nullable
    IBattery battery();

    @Nullable
    ICoolantTank coolantTank();

    IFuelTank fuelTank();

    @Nullable
    ControlRod controlRodAt(int x, int z);

    void setAllControlRodInsertions(double insertion);

    double fertility();

    double fuelHeat();

    double stackHeat();

    double ambientTemperature();

    @NotNull
    @Override
    DataCompound save();

    interface ControlRod {
        double insertion();

        void setInsertion(double insertion);
    }

    interface IBattery {
        long extract(long toExtract);

        long stored();

        long capacity();

//? if =26.1.2 || =26.3 {
        long generatedLastTick();

        void restoreStored(long stored);
    }

    interface ICoolantTank extends biggerreactorsrework.core.transfer.TransferSnapshots {
        void dumpLiquid();
//?} else if =1.21.1 {
/*        long generatedLastTick();
    }

    interface ICoolantTank {
        void dumpLiquid();
*/
//?}

        void dumpVapor();

        long insertLiquid(long amount);

        long extractLiquid(long amount);

        long insertVapor(long amount);

        long extractVapor(long amount);

        long liquidAmount();

        long vaporAmount();

        long perSideCapacity();

        void setModeratorProperties(ReactorModeratorRegistry.IModeratorProperties moderatorProperties);

        void setTransitionProperties(FluidTransitionRegistry.ITransitionProperties transitionProperties);

        long transitionedLastTick();

        long maxTransitionedLastTick();

        long rfTransferredLastTick();
    }

    interface IFuelTank {
        long capacity();

        long totalStored();

        long fuel();

        long waste();

        long insertFuel(long amount, boolean simulated);

        /** Added 2026-12-24: share is the blutonium part of the inserted fuel, 0 to 1; only drawn. */
        default long insertFuel(long amount, double share, boolean simulated) { return insertFuel(amount, simulated); }

        default double blutoniumShare() { return 0; }

        long insertWaste(long amount, boolean simulated);

        long extractFuel(long amount, boolean simulated);

        long extractWaste(long amount, boolean simulated);

        default double usableFuel() { return fuel(); }
//? if =26.1.2 || =26.3 {
        double burnedLastTick();

        void restoreStored(long fuel, long waste);

        default void restoreStored(long fuel, long waste, double share) { restoreStored(fuel, waste); }
    }
//?} else if =1.21.1 {
/*        double burnedLastTick();
    }
*/
//?}
}
