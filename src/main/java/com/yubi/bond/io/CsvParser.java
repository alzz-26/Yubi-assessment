package com.yubi.bond.io;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import java.time.LocalDate;

public final class CsvParser {
    public static final String HEADER =
        "id,faceValue,couponRate,frequency,issueDate,maturityDate,dayCount,settlement,quoteType,quote";
    private static final int COLUMNS = 10;

    private CsvParser() {}

    /** Pure function: one CSV line → QuoteRow. Throws IllegalArgumentException on any bad field. */
    public static QuoteRow parseLine(String line) {
        String[] f = line.split(",", -1);            // -1 keeps trailing empty fields
        if (f.length != COLUMNS)
            throw new IllegalArgumentException("Expected " + COLUMNS + " columns, got " + f.length);
        for (int i = 0; i < f.length; i++) f[i] = f[i].trim();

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