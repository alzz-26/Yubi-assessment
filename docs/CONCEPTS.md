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

**Worked example** (face value 100, 8% annual coupon, 3 years; cash flows 8, 8, 108):

| Yield | Price | Why |
|---|---|---|
| 8% | 100.00 | coupon = yield → par |
| 10% | 95.03 | yield > coupon → discount |
| 6% | 105.35 | yield < coupon → premium |

Note the asymmetry: −2% yield gives +5.35, but +2% yield gives only −4.97. That gap is convexity.

Links: [Investopedia – Bond basics](https://www.investopedia.com/terms/b/bond.asp), [Investopedia – YTM](https://www.investopedia.com/terms/y/yieldtomaturity.asp)

## 1. Project skeleton and the Bond model

**Maven** builds the project, downloads dependencies at the *exact versions* listed in `pom.xml`, and runs the tests. Pinned versions mean the same build on every machine, which is a mandate in the brief.

**Java `record`**: an immutable data class in one line (`record Bond(...)`). It generates the constructor, getters, `equals`, `hashCode` and `toString`. A **compact constructor** lets you validate the inputs, so an invalid Bond can never exist. That is an invariant enforced by the type itself.

**`double` vs `BigDecimal`:**

| | `double` | `BigDecimal` |
|---|---|---|
| Speed | very fast (hardware) | 10–100× slower |
| Exactness | `0.1 + 0.2 = 0.30000000000000004` | exact decimal |
| `pow` with fractional exponent, `exp`, `log` | yes | no |
| Used for | pricing math, solvers (QuantLib uses it) | money ledgers, final rounding |

Rule of thumb: compute in `double`, then round to fixed decimal places only at the output boundary.

**Fail fast:** reject bad input (a negative face value, maturity before issue) at construction time with `IllegalArgumentException`, not deep inside the math.

Links: [Maven in 5 minutes](https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html), [Java records (Baeldung)](https://www.baeldung.com/java-record-keyword)
