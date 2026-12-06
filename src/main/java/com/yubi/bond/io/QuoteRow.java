package com.yubi.bond.io;

import java.time.LocalDate;
import com.yubi.bond.Bond;

public record QuoteRow(Bond bond, LocalDate settlement, QuoteType type, double quote) {
}