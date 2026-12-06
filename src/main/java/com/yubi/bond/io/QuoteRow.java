package com.yubi.bond.io;

import java.time.LocalDate;
import com.yubi.bond.Bond;

/**
 * One parsed input row: the bond, the settlement date, and a quote (a yield or a clean price,
 * depending on `type`). Created by CsvParser; consumed by Main.
 */
public record QuoteRow(Bond bond, LocalDate settlement, QuoteType type, double quote) {
}
