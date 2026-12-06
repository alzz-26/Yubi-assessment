package com.yubi.bond.bench;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import com.yubi.bond.pricing.BondPricer;
import com.yubi.bond.pricing.YieldSolver;
import com.yubi.bond.risk.RiskCalculator;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class Benchmark {
    private static final DayCountConvention[] DC = DayCountConvention.values();
    private static final int[] FREQ = {1, 2, 4, 12};

    private Benchmark() {}

    record Case(Bond bond, LocalDate settlement, double yield) {}
    record Result(double roundTripError, double dv01) {}

    /** Seeded → the same 'random' bonds every run. Odd maturities create stubs on purpose. */
    static List<Case> generate(int n, long seed) {
        Random rnd = new Random(seed);
        List<Case> cases = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            LocalDate issue = LocalDate.of(2015, 1, 1).plusDays(rnd.nextInt(3650));
            LocalDate maturity = issue.plusYears(1 + rnd.nextInt(30)).plusDays(rnd.nextInt(365));
            long life = ChronoUnit.DAYS.between(issue, maturity);
            LocalDate settlement = issue.plusDays(rnd.nextLong(life));          // in [issue, maturity)
            Bond b = new Bond("R" + i, 100, rnd.nextDouble() * 0.15,
                    FREQ[rnd.nextInt(FREQ.length)], issue, maturity, DC[rnd.nextInt(DC.length)]);
            cases.add(new Case(b, settlement, rnd.nextDouble() * 0.15));
        }
        return cases;
    }

    /** Full pipeline for one bond: price → solve the yield back → risk. */
    static Result run(Case c) {
        double clean = BondPricer.price(c.bond(), c.settlement(), c.yield()).cleanPrice();
        double solved = YieldSolver.solveYield(c.bond(), c.settlement(), clean);
        double dv01 = RiskCalculator.compute(c.bond(), c.settlement(), solved).dv01();
        return new Result(Math.abs(solved - c.yield()), dv01);
    }

    static long percentile(long[] sorted, double p) {
        return sorted[(int) Math.ceil(p * sorted.length) - 1];
    }

    public static void main(String[] args) {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 100_000;
        List<Case> cases = generate(n, 42L);

        // 1. Warm-up: let the JIT compile the hot paths; timings discarded
        for (int i = 0; i < Math.min(n, 20_000); i++) run(cases.get(i));

        // 2. Single-thread: time every bond individually
        long[] lat = new long[n];
        double checksum = 0;
        int roundTripFailures = 0;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            long s = System.nanoTime();
            Result r = run(cases.get(i));
            lat[i] = System.nanoTime() - s;
            checksum += r.dv01();                                  // consume → no dead-code elimination
            if (r.roundTripError() > 1e-8) roundTripFailures++;
        }
        double singleSec = (System.nanoTime() - t0) / 1e9;
        Arrays.sort(lat);                                          // percentiles need sorted data

        // 3. Parallel: pure functions + immutable records → no locks needed
        long t1 = System.nanoTime();
        double parChecksum = cases.parallelStream().mapToDouble(c -> run(c).dv01()).sum();
        double parSec = (System.nanoTime() - t1) / 1e9;

        System.out.printf(Locale.ROOT, "bonds=%d  cores=%d  java=%s%n",
                n, Runtime.getRuntime().availableProcessors(), System.getProperty("java.version"));
        System.out.printf(Locale.ROOT, "single-thread : %,.0f bonds/sec  p50=%.1fus  p99=%.1fus  p99.9=%.1fus  max=%.1fus%n",
                n / singleSec, percentile(lat, 0.50) / 1e3, percentile(lat, 0.99) / 1e3,
                percentile(lat, 0.999) / 1e3, lat[n - 1] / 1e3);
        System.out.printf(Locale.ROOT, "parallel      : %,.0f bonds/sec  (%.1fx speed-up)%n",
                n / parSec, singleSec / parSec);
        System.out.printf(Locale.ROOT, "round-trip yield failures (>1e-8): %d of %d%n", roundTripFailures, n);
        System.out.printf(Locale.ROOT, "checksum=%.6f / %.6f (must match: same work, any thread order)%n", checksum, parChecksum);
    }
}