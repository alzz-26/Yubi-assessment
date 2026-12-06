package com.yubi.bond.io;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import java.time.LocalDate;

/**
 * Turns one CSV line into a QuoteRow. A pure function: no files, no printing.
 * Every kind of bad input becomes an IllegalArgumentException, so callers catch one type.
 * Called by Main.
 */
public final class CsvParser {
    // Expected column order of the input file
    public static final String HEADER =
        "id,faceValue,couponRate,frequency,issueDate,maturityDate,dayCount,settlement,quoteType,quote";
    private static final int COLUMNS = 10;

    // Static helpers only; never instantiated
    private CsvParser() {}

    // Parses one data line (not the header). Fields may have surrounding spaces.
    public static QuoteRow parseLine(String line) {
        String[] f = line.split(",", -1);            // -1 keeps trailing empty fields, so they're counted
        if (f.length != COLUMNS)
            throw new IllegalArgumentException("Expected " + COLUMNS + " columns, got " + f.length);
        for (int i = 0; i < f.length; i++) f[i] = f[i].trim();

        // Number and enum errors already extend IllegalArgumentException; date errors don't, so wrap them
        try {
            Bond bond = new Bond(
                f[0],
                Double.parseDouble(f[1]),
                Double.parseDouble(f[2]),
                Integer.parseInt(f[3]),
                LocalDate.parse(f[4]),
                LocalDate.parse(f[5]),
                DayCountConvention.valueOf(f[6]));
            return new QuoteRow(bond, LocalDate.parse(f[7]), QuoteType.valueOf(f[8]), Double.parseDouble(f[9]));
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Bad date: " + e.getParsedString(), e);
        }
    }
}
