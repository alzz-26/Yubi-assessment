package com.yubi.bond;

import com.yubi.bond.io.CsvParser;
import com.yubi.bond.io.QuoteRow;
import com.yubi.bond.io.QuoteType;
import com.yubi.bond.pricing.BondPricer;
import com.yubi.bond.pricing.PriceResult;
import com.yubi.bond.pricing.YieldSolver;
import com.yubi.bond.risk.RiskCalculator;
import com.yubi.bond.risk.RiskMetrics;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class Main {
    public static void main(String[] args) throws IOException {
        Path input = Path.of(args.length > 0 ? args[0] : "data/sample_bonds.csv");
        int ok = 0, failed = 0, lineNo = 0;
        long start = System.nanoTime();

        System.out.println("id,settlement,yield,cleanPrice,dirtyPrice,accruedInterest,modDuration,convexity,dv01");
        try (BufferedReader reader = Files.newBufferedReader(input)) {   // streams: one line in memory at a time
            String line;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 || line.isBlank()) continue;              // skip the header and empty lines
                try {
                    QuoteRow row = CsvParser.parseLine(line);
                    double y = row.type() == QuoteType.YIELD
                            ? row.quote()
                            : YieldSolver.solveYield(row.bond(), row.settlement(), row.quote());
                    PriceResult p = BondPricer.price(row.bond(), row.settlement(), y);
                    RiskMetrics r = RiskCalculator.compute(row.bond(), row.settlement(), y);
                    System.out.println(String.format(Locale.ROOT, "%s,%s,%.8f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f",
                        row.bond().id(), row.settlement(), y,
                        p.cleanPrice(), p.dirtyPrice(), p.accruedInterest(),
                        r.modifiedDuration(), r.convexity(), r.dv01()));
                    ok++;
                } catch (IllegalArgumentException e) {
                    System.err.println("line " + lineNo + ": " + e.getMessage());
                    failed++;
                }
            }
        }
        double ms = (System.nanoTime() - start) / 1e6;
        System.err.printf(Locale.ROOT, "priced=%d failed=%d time=%.1fms%n", ok, failed, ms);
    }
}