package com.yubi.bond.pricing;

import java.time.LocalDate;
import java.util.List;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import com.yubi.bond.schedule.CashFlow;
import com.yubi.bond.schedule.ScheduleGenerator;

public class BondPricer {
    public static PriceResult price(Bond bond, LocalDate settlement, double yield) {
        if (settlement.isBefore(bond.issueDate()) || !settlement.isBefore(bond.maturityDate()))
            throw new IllegalArgumentException("Settlement must be in [issue, maturity)");
        int f = bond.frequency();
        if (!Double.isFinite(yield) || 1 + yield / f <= 0)
            throw new IllegalArgumentException("Invalid yield: " + yield);

        List<CashFlow> flows = ScheduleGenerator.cashFlows(bond);
        int firstIdx = 0;
        while (!flows.get(firstIdx).date().isAfter(settlement)) firstIdx++;

        LocalDate next = flows.get(firstIdx).date();
        LocalDate prev = firstIdx == 0 ? bond.issueDate() : flows.get(firstIdx - 1).date();
        DayCountConvention dc = bond.dayCount();

        double accrued = bond.faceValue() * bond.couponRate() * dc.yearFraction(prev, settlement);
        double w = dc.yearFraction(settlement, next) / dc.yearFraction(prev, next);

        double dirty = 0.0;
        for (int k = 0; firstIdx + k < flows.size(); k++) {
            dirty += flows.get(firstIdx + k).amount() / Math.pow(1 + yield / f, w+k);
        }
        return new PriceResult(dirty, dirty - accrued, accrued);
    }
}
