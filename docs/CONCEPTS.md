# Concepts

What I learned while building the bond pricing engine, in my own learning order.

## 0. Bond basics (warmup)

**Bond** = a loan you can trade. The investor lends money to an issuer and gets paid back on a fixed schedule.

| Term | Meaning | Example |
|---|---|---|
| Face value / par | The amount repaid at maturity | ₹100 |
| Coupon rate | Yearly interest, as a % of face value | 8% → ₹8/year |
| Frequency | Coupon payments per year | 2 (semi-annual) → ₹4 every 6 months |
| Maturity date | Date of the last payment (coupon + face value) | 15-Jun-2030 |
| Yield (YTM) | The single discount rate that makes PV(cash flows) = price | 7.5% |
| Price | What the market pays today, quoted per 100 of face value | 101.80 |

**Core formula:** price = sum of discounted cash flows

```
Price = Σ  CF_i / (1 + y/f)^(t_i)       t_i = number of coupon periods until payment i
```

**Key relationships (these later become test invariants):**
- Yield goes up → price goes down (and the reverse).
- Coupon = yield → price = par (100).
- Coupon > yield → premium (price > 100). Coupon < yield → discount (price < 100).
- The curve is convex: a price rise for −1% in yield is bigger than a price fall for +1%.

**Analogy:** a bond is like an EMI received in reverse. The yield tells you how much a rupee that arrives later is worth to you today.

Links: [Investopedia – Bond basics](https://www.investopedia.com/terms/b/bond.asp), [Investopedia – YTM](https://www.investopedia.com/terms/y/yieldtomaturity.asp)
