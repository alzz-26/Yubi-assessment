package com.yubi.bond.pricing;

/**
 * Output of BondPricer.
 * dirtyPrice = what the buyer actually pays; cleanPrice = the quoted price (dirty - accrued);
 * accruedInterest = the seller's share of the current coupon.
 */
public record PriceResult(double dirtyPrice, double cleanPrice, double accruedInterest) {
}
