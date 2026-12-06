package com.yubi.bond.io;

import com.yubi.bond.daycount.DayCountConvention;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests CSV parsing: a valid line with spaces, and that every kind of bad line raises IllegalArgumentException.
 */
class CsvParserTest {
    @Test void parsesValidLineWithSpaces() {
        QuoteRow r = CsvParser.parseLine(" B1, 100, 0.08, 2, 2025-01-15, 2030-01-15, ACT_365F, 2026-06-01, PRICE, 101.5 ");
        assertEquals("B1", r.bond().id());
        assertEquals(DayCountConvention.ACT_365F, r.bond().dayCount());
        assertEquals(LocalDate.of(2026, 6, 1), r.settlement());
        assertEquals(QuoteType.PRICE, r.type());
        assertEquals(101.5, r.quote());
    }

    @Test void rejectsMalformedLinesWithOneExceptionType() {
        String ok = "B1,100,0.08,2,2025-01-15,2030-01-15,ACT_365F,2026-06-01,PRICE,";
        assertThrows(IllegalArgumentException.class, () -> CsvParser.parseLine("B1,100,0.08"));          // too few columns
        assertThrows(IllegalArgumentException.class, () -> CsvParser.parseLine(ok + "abc"));             // bad number
        assertThrows(IllegalArgumentException.class, () -> CsvParser.parseLine(ok.replace("ACT_365F", "ACT_999") + "1"));  // unknown convention
        assertThrows(IllegalArgumentException.class, () -> CsvParser.parseLine(ok.replace("2025-01-15", "2025-13-15") + "1")); // bad date
    }
}