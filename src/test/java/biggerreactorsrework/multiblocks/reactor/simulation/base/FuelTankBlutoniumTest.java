package biggerreactorsrework.multiblocks.reactor.simulation.base;

import biggerreactorsrework.core.serialization.DataCompound;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FuelTankBlutoniumTest {
    @Test void mixedInputIsWeightedByWhatGoesIn() {
        var tank = new FuelTank(4000);
        tank.insertFuel(1000, false);
        tank.insertFuel(1000, 1, false);
        assertEquals(0.5, tank.blutoniumShare(), 1e-12);
        tank.insertFuel(2000, 1, true);
        assertEquals(0.5, tank.blutoniumShare(), 1e-12, "a simulated insert changes nothing");
        assertEquals(2000, tank.insertFuel(5000, 1, false), "only what fits goes in");
        assertEquals(0.75, tank.blutoniumShare(), 1e-12);
        assertEquals(0, tank.insertFuel(10, 0, false));
        assertEquals(0.75, tank.blutoniumShare(), 1e-12);
    }

    @Test void burningAndExtractingKeepTheShareAndEmptyResetsIt() {
        var tank = new FuelTank(4000);
        tank.insertFuel(3000, 1, false);
        tank.insertFuel(1000, false);
        tank.burn(500.5);
        assertEquals(0.75, tank.blutoniumShare(), 1e-12);
        tank.extractFuel(1000, false);
        assertEquals(0.75, tank.blutoniumShare(), 1e-12);
        tank.extractFuel(Long.MAX_VALUE, false);
        tank.burn(10);
        assertEquals(0, tank.fuel());
        assertEquals(0, tank.blutoniumShare());
        tank.insertFuel(100, false);
        assertEquals(0, tank.blutoniumShare());
    }

    @Test void oldAndInvalidSavesAreSafe() {
        var tank = new FuelTank(4000);
        var old = new DataCompound();
        old.put("fuel", 1000L);
        old.put("waste", 0L);
        old.put("partialUsed", 0.0);
        tank.load(old);
        assertEquals(0, tank.blutoniumShare());
        for (double bad : new double[]{Double.NaN, -3, 7, Double.POSITIVE_INFINITY}) {
            var tag = tank.save();
            tag.put("blutoniumShare", bad);
            tank.load(tag);
            double share = tank.blutoniumShare();
            assertTrue(share >= 0 && share <= 1, "share " + share + " from " + bad);
        }
        var tag = tank.save();
        tag.put("blutoniumShare", Double.NaN);
        tank.load(tag);
        assertEquals(0, tank.blutoniumShare());
        tank.insertFuel(1000, 1, false);
        var saved = tank.save();
        var copy = new FuelTank(4000);
        copy.load(saved);
        assertEquals(tank.blutoniumShare(), copy.blutoniumShare(), 1e-12);
    }

    @Test void mixingAndRodStepsStayInRange() {
        assertEquals(0, FuelTank.mix(0, 1, 0, 1));
        assertEquals(0.25, FuelTank.mix(300, 0, 100, 1), 1e-12);
        assertEquals(0, FuelTank.rodStep(0, 1));
        assertEquals(0, FuelTank.rodStep(1000, 0));
        assertEquals(1, FuelTank.rodStep(1000, 0.001));
        assertEquals(2, FuelTank.rodStep(1000, 0.5));
        assertEquals(3, FuelTank.rodStep(1000, 0.999));
        assertEquals(4, FuelTank.rodStep(1000, 1));
    }

    @Test void terminalRowsKeepEveryPartVisible() {
        // waste rows, stored rows, waste, blutonium, uranium, capacity, size
        assertEquals(0, FuelTank.terminalRows(0, 7, 0, 0, 7000, 7000, 7));
        assertEquals(7, FuelTank.terminalRows(0, 7, 0, 7000, 0, 7000, 7));
        assertEquals(1, FuelTank.terminalRows(0, 7, 0, 1, 6999, 7000, 7));
        assertEquals(6, FuelTank.terminalRows(0, 7, 0, 6999, 1, 7000, 7));
        assertEquals(4, FuelTank.terminalRows(2, 7, 2000, 2000, 3000, 7000, 7));
        assertEquals(3, FuelTank.terminalRows(2, 7, 2000, 10, 4990, 7000, 7));
        assertEquals(2, FuelTank.terminalRows(2, 2, 2000, 0, 0, 7000, 7));
    }
}
