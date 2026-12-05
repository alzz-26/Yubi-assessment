package com.yubi.bond;

import java.time.LocalDate;
import java.util.Set;

import com.yubi.bond.daycount.DayCountConvention;

/**
 * Immutable bond term sheet. The compact constructor enforces validity,
 * so an invalid Bond can never exist.
 */
public record Bond(
    String id,
    double faceValue,
    double couponRate,
    int frequency,
    LocalDate issueDate,
    LocalDate maturityDate,
    DayCountConvention dayCount
) {
    private static final Set<Integer> ALLOWED_FREQUENCIES = Set.of(1, 2, 4, 12);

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

    /** Coupon paid per period, e.g. 100 face value, 8% annual, semi-annual = 4.0 */
    public double couponAmount() {
        return faceValue * couponRate / frequency;
    }
}
