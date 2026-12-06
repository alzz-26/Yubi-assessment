package com.yubi.bond.schedule;

import java.time.LocalDate;

/**
 * One payment to the bondholder: a coupon, or coupon + face value on the maturity date.
 * Created by ScheduleGenerator; read by BondPricer.
 */
public record CashFlow(LocalDate date, double amount) {
}
