package biggerreactorsrework.multiblocks.reactor.simulation.base;

import biggerreactorsrework.core.serialization.DataCompound;
import biggerreactorsrework.multiblocks.reactor.simulation.base.FuelTank.Ingot;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FuelTankIngotsTest {
    static final long INGOT = 1000;

    static FuelTank tank(long uranium, long blutonium, long waste) {
        var tank = new FuelTank(1_000_000);
        if (uranium > 0) tank.insertFuel(uranium, 0, false);
        if (blutonium > 0) tank.insertFuel(blutonium, 1, false);
        if (waste > 0) tank.insertWaste(waste, false);
        return tank;
    }

    static List<Ingot> oneByOne(FuelTank tank) {
        var out = new ArrayList<Ingot>();
        for (var run = tank.takeIngots(INGOT, 1, null, true); run.count() > 0; run = tank.takeIngots(INGOT, 1, null, true)) out.add(run.kind());
        return out;
    }

    @Test void theMixDecidesTheOrder() {
        assertEquals(List.of(Ingot.URANIUM, Ingot.URANIUM, Ingot.URANIUM, Ingot.URANIUM), oneByOne(tank(4000, 0, 0)));
        assertEquals(List.of(Ingot.BLUTONIUM, Ingot.BLUTONIUM, Ingot.BLUTONIUM, Ingot.BLUTONIUM), oneByOne(tank(0, 4000, 0)));
        assertEquals(List.of(Ingot.URANIUM, Ingot.BLUTONIUM, Ingot.URANIUM, Ingot.BLUTONIUM), oneByOne(tank(2000, 2000, 0)), "half and half alternates");
        assertEquals(List.of(Ingot.URANIUM, Ingot.URANIUM, Ingot.BLUTONIUM, Ingot.URANIUM), oneByOne(tank(3000, 1000, 0)), "a quarter is one in four");
        assertEquals(List.of(Ingot.URANIUM, Ingot.BLUTONIUM, Ingot.BLUTONIUM, Ingot.BLUTONIUM), oneByOne(tank(1000, 3000, 0)), "three quarters");
    }

    @Test void runsStopAtTheNextKind() {
        var tank = tank(30_000, 10_000, 0);
        var run = tank.nextIngots(INGOT, 64, null, true);
        assertEquals(Ingot.URANIUM, run.kind());
        assertEquals(3, run.count(), "three uranium, then the blutonium one is due");
        assertEquals(40_000, tank.fuel(), "looking changes nothing");
    }

    @Test void everyIngotIsAccountedFor() {
        var random = new Random(7);
        for (int trial = 0; trial < 200; trial++) {
            long uranium = INGOT * random.nextInt(60), blutonium = INGOT * random.nextInt(60);
            var tank = tank(uranium, blutonium, 0);
            long uraniumOut = 0, blutoniumOut = 0;
            for (var run = tank.takeIngots(INGOT, 1 + random.nextInt(64), null, true); run.count() > 0; run = tank.takeIngots(INGOT, 1 + random.nextInt(64), null, true)) {
                if (run.kind() == Ingot.BLUTONIUM) blutoniumOut += run.count() * INGOT; else uraniumOut += run.count() * INGOT;
            }
            assertEquals(blutonium, blutoniumOut, "blutonium in = blutonium out, trial " + trial);
            assertEquals(uranium, uraniumOut, "uranium in = uranium out, trial " + trial);
            assertEquals(0, tank.fuel());
        }
    }

    @Test void blutoniumBurnedPlusTakenPlusLeftIsWhatCameIn() {
        var tank = tank(2500, 1500, 0);
        tank.burn(800);
        long burnedBlutonium = Math.round(800 * 1500 / 4000.0);
        long taken = 0;
        for (var run = tank.takeIngots(INGOT, 64, null, false); run.count() > 0; run = tank.takeIngots(INGOT, 64, null, false))
            if (run.kind() == Ingot.BLUTONIUM) taken += run.count() * INGOT;
        assertEquals(1500, burnedBlutonium + taken + tank.blutonium(), 1);
    }

    @Test void lookingAndTakingGiveTheSameIngots() {
        var random = new Random(11);
        for (int trial = 0; trial < 300; trial++) {
            var tank = tank(random.nextInt(9000), random.nextInt(9000), random.nextInt(2500));
            if (random.nextBoolean()) tank.burn(random.nextInt(900) + 0.5);
            for (int step = 0; step < 20; step++) {
                int max = 1 + random.nextInt(64);
                var looked = tank.nextIngots(INGOT, max, null, true);
                assertEquals(looked, tank.takeIngots(INGOT, max, null, true), "trial " + trial + " step " + step);
            }
        }
    }

    @Test void scrapsTogetherBecomeCyanite() {
        var half = tank(500, 0, 500);
        assertEquals(new FuelTank.IngotRun(Ingot.CYANITE, 1), half.takeIngots(INGOT, 64, null, true), "0.5 uranium + 0.5 waste");
        assertEquals(0, half.fuel());
        assertEquals(0, half.waste());

        var mixed = tank(300, 300, 400);
        assertEquals(Ingot.CYANITE, mixed.takeIngots(INGOT, 64, null, true).kind(), "0.3 uranium + 0.3 blutonium + 0.4 waste");
        assertEquals(0, mixed.totalStored());

        var more = tank(2600, 0, 700);
        assertEquals(new FuelTank.IngotRun(Ingot.URANIUM, 2), more.takeIngots(INGOT, 64, null, true), "whole uranium first");
        assertEquals(new FuelTank.IngotRun(Ingot.CYANITE, 1), more.takeIngots(INGOT, 64, null, true), "then 0.7 waste and 0.3 uranium");
        assertEquals(300, more.fuel());
        assertEquals(0, more.waste());
        assertEquals(FuelTank.IngotRun.NONE, more.takeIngots(INGOT, 64, null, true));
        assertEquals(300, more.fuel(), "less than an ingot stays in the reactor");
    }

    @Test void lessThanAnIngotStays() {
        var tank = tank(500, 0, 400);
        assertEquals(FuelTank.IngotRun.NONE, tank.takeIngots(INGOT, 64, null, true));
        assertEquals(500, tank.fuel());
        assertEquals(400, tank.waste());
    }

    @Test void neverRoundsWithoutBeingAsked() {
        var tank = tank(500, 0, 500);
        assertEquals(FuelTank.IngotRun.NONE, tank.takeIngots(INGOT, 64, null, false));
        assertEquals(FuelTank.IngotRun.NONE, tank.takeIngots(INGOT, 64, true, true), "a forced kind never rounds");
        var withWaste = tank(500, 0, 1200);
        assertEquals(FuelTank.IngotRun.NONE, withWaste.takeIngots(INGOT, 64, null, true), "whole waste leaves through the outlet, the fuel stays");
        assertEquals(500, withWaste.fuel());
    }

    @Test void neverRoundsToFuel() {
        var tank = tank(600, 600, 0);
        assertEquals(new FuelTank.IngotRun(Ingot.CYANITE, 1), tank.takeIngots(INGOT, 64, null, true), "two scraps of fuel make cyanite, not uranium");
        assertEquals(200, tank.fuel());
        assertEquals(100, tank.blutonium());
    }

    @Test void theBurningUnitIsKept() {
        var tank = tank(1000, 0, 0);
        tank.burn(0.5);
        assertEquals(FuelTank.IngotRun.NONE, tank.takeIngots(INGOT, 64, null, true), "the unit being burned cannot leave");
        assertEquals(1000, tank.fuel());
    }

    @Test void forcedKindTakesOneOfIt() {
        var tank = tank(3000, 1000, 0);
        assertEquals(new FuelTank.IngotRun(Ingot.BLUTONIUM, 1), tank.takeIngots(INGOT, 1, true, true));
        assertEquals(0, tank.blutonium());
        assertEquals(FuelTank.IngotRun.NONE, tank.takeIngots(INGOT, 1, true, true), "no blutonium left");
    }

    @Test void oldAndInvalidSavesStartWithoutDebt() {
        var old = new DataCompound();
        old.put("fuel", 3000L);
        var tank = new FuelTank(4000);
        tank.load(old);
        assertEquals(0, tank.blutoniumDebt());
        assertEquals(List.of(Ingot.URANIUM, Ingot.URANIUM, Ingot.URANIUM), oneByOne(tank), "an old world gives only uranium");
        var bad = new DataCompound();
        bad.put("fuel", 3000L);
        bad.put("blutoniumShare", 0.5);
        bad.put("blutoniumDebt", Double.NaN);
        tank.load(bad);
        assertEquals(0, tank.blutoniumDebt());
        var saved = tank(2000, 2000, 0);
        saved.takeIngots(INGOT, 1, null, true);
        var copy = new FuelTank(1_000_000);
        copy.load(saved.save());
        assertEquals(saved.blutoniumDebt(), copy.blutoniumDebt(), 1e-9);
        assertEquals(oneByOne(saved), oneByOne(copy), "the order goes on after a reload");
    }
}
