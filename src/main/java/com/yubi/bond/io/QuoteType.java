package com.yubi.bond.io;

/**
 * What the `quote` column of an input row holds.
 * YIELD = an annual yield (0.07 = 7%); PRICE = a clean price, from which the yield is solved.
 */
public enum QuoteType {
    YIELD,
    PRICE
}
