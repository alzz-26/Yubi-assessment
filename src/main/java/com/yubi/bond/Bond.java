package com.yubi.bond;

import java.time.LocalDate;
import java.util.Set;

import com.yubi.bond.daycount.DayCountConvention;

/**
 * A bond's term sheet: face value, coupon, payment frequency, dates and day-count convention.
 * Immutable; the constructor rejects invalid values, so every Bond that exists is valid.
 * Used by every other part of the engine.
 */
public record Bond(
    String id,
    double faceValue,                 // amount repaid at maturity (e.g. 100)
    double couponRate,                // annual rate as a decimal: 0.08 = 8%
    int frequency,                    // coupon payments per year: 1, 2, 4 or 12
    LocalDate issueDate,
    LocalDate maturityDate,
    DayCountConvention dayCount       // how days are counted for accrued interest
) {
    private static final Set<Integer> ALLOWED_FREQUENCIES = Set.of(1, 2, 4, 12);

    // Validates every field; throws IllegalArgumentException on the first bad one.
    // Double.isFinite catches NaN, which plain comparisons like NaN <= 0 let through.
    public Bond {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Id cannot be null or blank");
        if (!Double.isFinite(faceValue) || faceValue <= 0) throw new IllegalArgumentException("Face value must be a finite number > 0");
        if (!Double.isFinite(couponRate) || couponRate < 0) throw new IllegalArgumentException("Coupon rate must be a finite number >= 0");
        if (!ALLOWED_FREQUENCIES.contains(frequency)) throw new IllegalArgumentException("Frequency must be 1, 2, 4 or 12");
        if (issueDate == null) throw new IllegalArgumentException("Issue date cannot be null");
        if (maturityDate == null) throw new IllegalArgumentException("Maturity date cannot be null");
        if (!maturityDate.isAfter(issueDate)) throw new IllegalArgumentException("Maturity date must be after issue date");
        if (dayCount == null) throw new IllegalArgumentException("Count of days cannot be null");
    }

    // Returns the coupon paid each period (not per year): 100 face, 8%, semi-annual = 4.0
    public double couponAmount() {
        return faceValue * couponRate / frequency;
    }
}
