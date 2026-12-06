# Problem 1: High-Precision Bond Pricing Engine

**Candidate Name:** `Alisha Basa`
**Institution & Roll Identifier:** VIT Bhopal | `23BCE10239`
**GitHub Repository Link:** https://github.com/alzz-26/Yubi-assessment
**Target Commit Hash:** 49ef95e

---

## 1. Problem Definition
Price fixed-rate bonds **deterministically**: the same inputs give the same output on any machine. The engine must handle real term-sheet conventions (day counts, coupon frequencies, month-ends, odd first periods), convert both ways between yield and price, and quantify price sensitivity to yield (the "price elasticity").

## 2. Solution Approach
1. The user supplies a CSV of bonds, each with a **yield** or a **clean price** quote.
2. A PRICE quote is converted into a yield by the solver.
3. For each bond the engine outputs yield, clean/dirty price, accrued interest, duration, convexity and DV01.
4. Bad rows are reported to stderr with their line number; the batch continues.

**Key trade-offs** (full list: [DECISIONS.md](docs/DECISIONS.md))
- **`double` over `BigDecimal`:** fractional powers are needed, and `double` is 10–100× faster. Precision is enforced by tolerance tests (1e-9 to 1e-10), as in QuantLib.
- **Plain Java, no Spring:** a stateless batch engine; an HTTP layer would be a thin addition, not the core.
- **Bump-and-reprice** for the solver slope and risk: `BondPricer` stays the single source of truth.

## 3. User Interface
A CLI with CSV in and CSV out (stdout/stderr split, `Locale.ROOT` formatting). See the [README](README.md#quick-start).

## 4. System Architecture & Technical Approach
```
CsvParser → (YieldSolver) → BondPricer ← ScheduleGenerator, DayCountConvention
                                ↑
                          RiskCalculator
```
- **Day count:** an enum of 5 conventions, each overriding `yearFraction` (strategy pattern; one constant per new convention).
- **Schedule:** generated **backward from maturity** as `maturity − k·(12/f)` months (no date drift), with the end-of-month rule and short-stub proration.
- **Pricing:** with `w` = remaining fraction of the current period,
  `dirty = Σ CFₖ / (1 + y/f)^(w+k)`, `accrued = F·c·τ(prev, settle)`, `clean = dirty − accrued`.
- **Yield:** Newton-Raphson (≈3–6 iterations) with a bisection fallback. Price is strictly decreasing in yield, so a unique root exists and bisection always converges.
- **Risk:** `D_mod = (P₋ − P₊)/(2hP)`, `C = (P₊ + P₋ − 2P)/(h²P)` with h = 1 bp. Elasticity: `ΔP/P ≈ −D·Δy + ½C·Δy²`.
- **Data structures:** immutable records and `List.copyOf`, so there is no shared mutable state.

## 5. Invariants, Concurrency & Edge Conditions
**Guaranteed and tested** (39 tests, run inside `docker build`):
- An invalid `Bond` can't be constructed (NaN, ≤ 0 face value, bad frequency, maturity ≤ issue).
- `dirty = clean + accrued`; `0 ≤ accrued ≤ coupon`; accrued = 0 on coupon dates.
- Price strictly falls as yield rises; coupon = yield ⇒ price = par on coupon dates.
- `price(solveYield(P)) = P` from −1% to 60% yields.
- Coupon dates strictly increase, end at maturity, and never drift.
- Closed-form checks: zero-coupon duration = maturity, convexity = t(t+1)/(1+y)².

**Edge cases:** leap years (ACT/ACT across 2024), day 31 under the US vs Euro rules, month-end maturities, short stubs, zero coupons, settlement on a coupon date, negative yields, a 30-year deep-discount bond, malformed CSV.

**Concurrency:** pricing is a pure function over immutable inputs, so `parallelStream` scales with no locks. Single-thread and parallel checksums match exactly.

## 6. Empirical Benchmarks
*Environment:* Windows 11, 12 logical cores, Java 22.0.2, 100,000 seeded random bonds (seed 42; frequencies 1/2/4/12, all 5 conventions, 1–31 years, coupons and yields 0–15%). Each "bond" is the full pipeline: price → solve yield → risk (≈25 repricings).

| Metric | Result |
|---|---|
| Single-thread throughput | **22,506 bonds/s** |
| Latency p50 / p99 / p99.9 | **23.7 / 254.9 / 661.9 µs** |
| Parallel throughput | **66,080 bonds/s** (2.9×) |
| Round-trip failures (>1e-8) | **0 / 100,000** |

Reproduce with `make bench`.

## 7. Trade-Off Analysis & Scalability Limits
- **Measured bottleneck:** `BondPricer` regenerates the schedule on every call (≈25× per bond), causing CPU waste and GC churn. The p99 tail comes from long monthly bonds (up to 372 flows); the GC churn also limits the parallel speed-up.
- **At 10×:** (1) build the schedule once per bond and pass it in; (2) precompute discount factors per iteration; (3) shard by bond ID across workers, since bonds are independent; (4) `Main` already streams input with O(1) memory.
- **Known limitation:** accrued uses `F·c·τ`. Under ACT/365F a 184-day half-year accrues slightly more than the coupon; adding **ACT/ACT ICMA** (period-based accrual) is the next convention.
- Numerical derivatives cost extra repricings, but there is no duplicated formula to drift out of sync.

## 8. AI Assistance Audit Log
**Tools:** Claude (Anthropic) as a tutor and reviewer: concept explanations, hints, code review, test scaffolding and documentation drafting. Core engine logic was written by me.

**AI-generated flaw ([bug #5](docs/BUGLOG.md)):** an AI-written test hardcoded an expected price of `105.34603813591` for the 6% case. My engine returned `105.34602389892`. I recomputed by hand (8/1.06 + 8/1.06² + 108/1.06³ = 105.346024): the **engine was right and the test was wrong** in the 5th decimal place. **Fix:** expected values are now derived from formulas, identities or round trips, never pasted constants.

All 8 bugs found during development, with root causes, are in the [BUGLOG](docs/BUGLOG.md).
