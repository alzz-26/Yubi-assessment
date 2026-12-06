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

/**
 * Command-line entry point: prices every bond in a CSV file.
 * Results go to stdout as CSV; bad rows and the summary go to stderr, and a bad row
 * never stops the batch. Uses CsvParser, YieldSolver, BondPricer and RiskCalculator.
 */
public final class Main {

    // Reads the CSV path from args[0] (default: data/sample_bonds.csv)
    public static void main(String[] args) throws IOException {
        Path input = Path.of(args.length > 0 ? args[0] : "data/sample_bonds.csv");
        int ok = 0, failed = 0, lineNo = 0;          // lineNo = position in the file, for error messages
        long start = System.nanoTime();

        System.out.println("id,settlement,yield,cleanPrice,dirtyPrice,accruedInterest,modDuration,convexity,dv01");
        // Streams the file one line at a time, so memory doesn't grow with file size
        try (BufferedReader reader = Files.newBufferedReader(input)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 || line.isBlank()) continue;              // skip the header and empty lines
                try {
                    // A PRICE quote is turned into a yield first; then every row is priced at that yield
                    QuoteRow row = CsvParser.parseLine(line);
                    double y = row.type() == QuoteType.YIELD
                            ? row.quote()
                            : YieldSolver.solveYield(row.bond(), row.settlement(), row.quote());
                    PriceResult p = BondPricer.price(row.bond(), row.settlement(), y);
                    RiskMetrics r = RiskCalculator.compute(row.bond(), row.settlement(), y);
                    // Locale.ROOT: always a '.' decimal point, so the CSV is valid on any machine
                    System.out.println(String.format(Locale.ROOT, "%s,%s,%.8f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f",
                        row.bond().id(), row.settlement(), y,
                        p.cleanPrice(), p.dirtyPrice(), p.accruedInterest(),
                        r.modifiedDuration(), r.convexity(), r.dv01()));
                    ok++;
                } catch (IllegalArgumentException e) {
                    // Report the bad row and carry on with the next one
                    System.err.println("line " + lineNo + ": " + e.getMessage());
                    failed++;
                }
            }
        }
        double ms = (System.nanoTime() - start) / 1e6;
        System.err.printf(Locale.ROOT, "priced=%d failed=%d time=%.1fms%n", ok, failed, ms);
    }
}
