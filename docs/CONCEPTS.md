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

**Maven Wrapper (`mvnw`)**: a script plus `.mvn/wrapper/maven-wrapper.properties` that downloads a pinned Maven version, so nobody has to install Maven. It isn't a Spring feature; Spring Initializr just generates it for you.

Links: [Maven in 5 minutes](https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html), [Java records (Baeldung)](https://www.baeldung.com/java-record-keyword)

## 2. Day-count conventions

**Problem:** a coupon is quoted per year, but money is paid or accrued for some number of *days*. How long is "a year", and how long is a month? Markets agreed on different rules, called **day-count conventions**. The output is a **year fraction**: interest = face value × rate × yearFraction.

**Analogy:** salary for a partial month. Some companies divide by 30 days no matter what, others by the actual days in that month. Same salary, different payout.

| Convention | Formula | Used by |
|---|---|---|
| **30/360 (US bond basis)** | every month = 30 days, year = 360. If D1=31 → 30; if D2=31 **and** D1≥30 → 30 | US corporate bonds, Indian G-Secs |
| **30E/360 (Eurobond)** | same, but D2=31 → 30 always | Eurobonds |
| **ACT/360** | actual days / 360 | money markets, T-bills, floating-rate notes |
| **ACT/365F (Fixed)** | actual days / 365, even in a leap year | Indian corporate bonds (SEBI), GBP |
| **ACT/ACT (ISDA)** | days falling in leap years / 366 + days in other years / 365 | swaps, some government bonds |

30/360 formula: `[360×(Y2−Y1) + 30×(M2−M1) + (D2−D1)] / 360`

**Why it matters:** with the wrong convention the accrued interest is wrong, and so is every price built on it. On ₹100 crore of face value, a 1-day error at 8% is ~₹2.2 lakh.

**Determinism:** `LocalDate` has no time or timezone, so date math is the same on every machine. Never call `LocalDate.now()` inside the engine; take the valuation date as an input, so the same inputs always give the same output.

**Strategy pattern via enum:** each enum constant overrides an abstract method, so a new convention is one new constant, with no `switch` statements scattered across the code (Open/Closed principle).

**Enum with per-constant bodies:** each constant (`ACT_360 { ... }`) overrides the abstract `yearFraction`, so the right formula is chosen through polymorphism instead of a `switch`.

**Integer division trap:** `181 / 365` is `0` in Java (int ÷ int). Make at least one side a `double` (`365.0` or `(double) days`).

Links: [Day count convention (Wikipedia)](https://en.wikipedia.org/wiki/Day_count_convention), [OpenGamma day-count guide (PDF)](https://quant.opengamma.io/Interest-Rate-Instruments-and-Market-Conventions.pdf)

## 3. Cash-flow schedule

**Cash-flow schedule** = the list of (date, amount) the bondholder receives: a coupon every `12 / frequency` months, plus the face value on the maturity date.

**Generate backward from maturity:** maturity is fixed in the term sheet, and the issue date often isn't aligned with it. Stepping back from maturity puts any odd-length period (a **stub**) at the start, which is the market standard.

**Date drift:** stepping month by month from the previous date loses days: 31 Mar → 30 Sep → **30** Mar (should be 31). Fix: always compute from the anchor: `maturity.minusMonths(k × step)`.

**End-of-month (EOM) rule:** if maturity is the last day of its month, every coupon date is the last day of its month (28/29 Feb, 30 Jun, 31 Dec).

**Short first stub:** if the issue date falls between two regular dates, the first coupon pays only for the days actually held: `regular coupon × days(issue, firstCoupon) / days(notionalStart, firstCoupon)`.

Links: [Coupon schedule & stubs (OpenGamma)](https://quant.opengamma.io/Interest-Rate-Instruments-and-Market-Conventions.pdf)

**Test pattern: arrange → act → assert.** Build the input, call the code once, check one rule. **Invariant tests** check rules that hold for *any* input (dates strictly increase, last date = maturity) instead of fixed numbers.

## 4. Price from yield: dirty, clean, accrued

**Settlement date** = the day the buyer pays and receives the bond. Only cash flows strictly *after* settlement belong to the buyer.

**Accrued interest** = the part of the current coupon the seller has already "earned" but won't receive, so the buyer compensates them:
```
accrued = face × couponRate × dayCount.yearFraction(prevCoupon, settlement)
```

**Fraction of the period remaining**, w:
```
w = yearFraction(settlement, nextCoupon) / yearFraction(prevCoupon, nextCoupon)     (0 < w ≤ 1)
```

**Dirty price** (what you actually pay) = PV of the remaining flows:
```
dirty = Σ CF_k / (1 + y/f)^(w + k)        k = 0, 1, 2, … for remaining flows
```
**Clean price** (what is quoted on screens) = dirty − accrued.

**Why quote clean?** The dirty price jumps down by a whole coupon on every coupon date. The clean price moves only when the market (the yield) moves, so traders can compare bonds day to day.

**Why par isn't exactly 100 between coupon dates:** the dirty price grows by *compounding* while accrued interest grows *linearly*, so with coupon = yield the clean price sits a hair under 100 mid-period and is exactly 100 on coupon dates.

**Settle on a coupon date → accrued = 0.** The coupon paid that day goes to the seller, so `prev = that date`. In the first period with no earlier coupon, `prev = issueDate` (when interest started), never `settlement`.

Links: [Clean vs dirty price (Investopedia)](https://www.investopedia.com/terms/c/cleanprice.asp), [Accrued interest (Investopedia)](https://www.investopedia.com/terms/a/accruedinterest.asp)

## 5. Yield from price: root finding

**Problem:** the market quotes a *price*, and we need the yield. There's no algebraic formula to invert `price(y)`, so we search: find y such that `g(y) = price(y) − targetPrice = 0`. This is **root finding**.

**Newton-Raphson:** start with a guess, follow the tangent line down to zero, repeat:
```
y_next = y − g(y) / g'(y)
```
It converges **quadratically** (the number of correct digits roughly doubles each step), usually in 3–6 iterations. Weakness: with a bad guess or a flat slope it can overshoot into nonsense (e.g. 1 + y/f ≤ 0 → NaN).

**Bisection:** keep an interval [lo, hi] where the price is above the target at lo and below it at hi. Halve the interval every step. Slow (≈40 steps for 1e-12) but **guaranteed** to converge, because price is strictly decreasing in yield (monotonic → exactly one root).

**Hybrid (production pattern):** try Newton first for speed; if a step goes non-finite, leaves the valid domain or doesn't converge, fall back to bisection for safety. Same idea as Brent's method.

**Numerical derivative (central difference):** `g'(y) ≈ (g(y+h) − g(y−h)) / 2h`, with h ≈ 1e-6. Error is O(h²). Trade-off: 2 extra pricings per step versus a hand-written analytic derivative (which turns out to be −dirty × modified duration, Step 6).

**Tolerance:** stop when |price error| < 1e-10 per 100 face, far below the smallest quoted tick (0.0001).

**Round-trip invariant:** `price(solveYield(P)) == P` for any valid P. One property test covers the whole solver.

**Hardcoded inputs vs hardcoded expectations:** inputs and tolerances are hardcoded by design. Expected *outputs* must come from a closed-form formula, a known identity (coupon = yield ⇔ par) or a round trip, never from a magic number computed elsewhere (see bug #5).

Links: [Newton's method (Wikipedia)](https://en.wikipedia.org/wiki/Newton%27s_method), [Bisection method (Wikipedia)](https://en.wikipedia.org/wiki/Bisection_method)


## 6. CSV batch runner

**Separate parsing from processing:** `CsvParser.parseLine(String)` is a **pure function** (text in, object out, no files, no printing), so it's trivial to unit test. `Main` only wires files, loops and printing.

**Per-row error isolation:** one malformed row must not kill a batch of 10,000. Catch the exception for that row, report it to **stderr** with the line number, count it, and continue. Bad input is *expected* in production.

**One exception type for callers:** `NumberFormatException` and enum `valueOf` errors already extend `IllegalArgumentException`; `DateTimeParseException` doesn't, so the parser wraps it. Callers catch a single type.

**stdout vs stderr:** results go to stdout (pipeable into a file or another program); diagnostics go to stderr. `java -jar app.jar > out.csv` then contains clean data only.

**Streaming vs loading:** `BufferedReader.readLine()` reads one line at a time, so memory is O(1) in file size; `readAllLines` is O(n). That matters at 10× scale.

**`Locale.ROOT` in `String.format`:** `%.6f` uses the machine's locale. On a German/French locale it prints `95,026296`, which **breaks a CSV**. Always format machine-readable output with `Locale.ROOT`.

**Executable jar:** the `Main-Class` entry in the jar manifest (set via `maven-jar-plugin`) lets `java -jar bond-pricer.jar` know where `main` is.
## 7. Docker, Makefile and reproducible builds

**Multi-stage Dockerfile:** stage 1 (`maven` image, ~500 MB) compiles and tests; stage 2 (`eclipse-temurin:21-jre`, ~200 MB) only holds the jar. The final image has no compiler, no source and no Maven cache: smaller, faster to pull, less attack surface.

**Layer caching:** Docker reuses a layer if its inputs haven't changed. Copy `pom.xml` and download dependencies *before* copying `src/`, so editing code doesn't re-download the internet.

**Tests inside the build:** `mvn package` runs the test suite; a failing test fails `docker build`. A broken invariant can't ship.

**Pinned image tags:** `maven:3.9.9-eclipse-temurin-21`, never `maven:latest`. `latest` changes under you, which breaks "total build reproducibility". (Strictest form: pin by `@sha256:` digest.)

**Non-root user:** containers run as root by default; `USER app` limits damage if the process is compromised.

**`ENTRYPOINT` + `CMD`:** `ENTRYPOINT` is the fixed program (`java -jar app.jar`); `CMD` is the default argument (the sample CSV), which `docker run image other.csv` overrides.

**`.dockerignore`:** keeps `target/` and `.git/` out of the build context: faster builds, no stale jars sneaking in.

**CRLF trap:** a shell script saved on Windows with CRLF line endings fails in Linux with `/bin/sh^M: bad interpreter`. Using the image's `mvn` (not `./mvnw`) inside Docker sidesteps it; `.gitattributes` with `mvnw text eol=lf` fixes it at the source.

**Makefile:** a standard one-command entry point (`make run`). Recipe lines **must start with a TAB**, not spaces.

Links: [Multi-stage builds (Docker docs)](https://docs.docker.com/build/building/multi-stage/), [Dockerfile best practices](https://docs.docker.com/build/building/best-practices/)
## 8. Duration, convexity, DV01: price sensitivity

**Question:** if the yield moves a little, how much does the price move? This is the bond's **price elasticity** (sensitivity to rates), and it is the core risk number on any trading desk.

| Measure | Formula | Meaning |
|---|---|---|
| **Modified duration** | `−(1/P) · dP/dy` | % price change per 1.00 (100%) change in yield. D = 4.2 → +1% yield ≈ −4.2% price |
| **Macaulay duration** | `D_mod × (1 + y/f)` | PV-weighted average time (years) until cash is received. Zero coupon: = its maturity |
| **Convexity** | `(1/P) · d²P/dy²` | how much the price-yield curve bends; corrects duration for big moves |
| **DV01** | `D_mod × P × 0.0001` | money change for a 1 basis point (0.01%) move, what traders actually quote |

**Taylor approximation (the elasticity formula):**
```
ΔP / P ≈ −D_mod · Δy + ½ · C · Δy²
```
Duration is the straight-line part, convexity the curve part. That's why +2% and −2% moves weren't symmetric in the warmup (−4.97 vs +5.35).

**Rules of thumb (become tests):** longer maturity → higher duration; higher coupon → lower duration (more cash comes back early); zero coupon → Macaulay = maturity; Macaulay ≤ time to maturity.

**Bump and reprice (finite differences)** using the tested pricer on the **dirty** price:
```
D_mod ≈ (P(y−h) − P(y+h)) / (2h · P)
C     ≈ (P(y+h) + P(y−h) − 2P) / (h² · P)
```

**Step-size trade-off:** smaller h reduces *truncation* error (O(h²)) but increases *rounding* error (≈ ε·P/h² for the second difference, where ε ≈ 1e-16). With h = 1e-6, convexity rounding error ≈ 1e-2 (bad); with h = 1e-4 (1 bp) it's ≈ 1e-6 (good). The industry standard is a 1 bp bump.

Links: [Duration (Investopedia)](https://www.investopedia.com/terms/d/duration.asp), [Convexity (Investopedia)](https://www.investopedia.com/terms/c/convexity.asp), [Finite difference (Wikipedia)](https://en.wikipedia.org/wiki/Finite_difference)
## 9. Benchmarking: throughput and latency

**Throughput** = work per second (bonds/sec). **Latency** = time for one unit of work, reported as **percentiles**: p50 (the typical case), p99 (the slowest 1%, the tail). Averages hide tails; one 50 ms GC pause disappears in a mean but shows in p99.

**Percentile from samples:** sort the latencies; p99 = `sorted[(int) Math.ceil(0.99 * n) - 1]`.

**JIT warm-up:** the JVM first *interprets* bytecode, then compiles hot methods to native code (the JIT). The first ~10k calls are slow, so run a warm-up phase and discard it before measuring.

**Dead-code elimination:** if a result is never used, the JIT may delete the computation and you'd measure nothing. "Consume" results (e.g. add them to a checksum that gets printed).

**Seeded randomness:** `new Random(42)` gives the same "random" bonds every run, so the benchmark is reproducible yet still covers a wide, unbiased input space (out-of-sample stress, not hand-picked cases).

**Embarrassingly parallel:** each bond is priced independently with pure functions and no shared mutable state, so `parallelStream()` scales across cores with no locks and no race conditions. Thread safety comes from immutability (records), not from synchronization.

**JMH** (Java Microbenchmark Harness) is the gold standard (forks, warm-up, blackholes, statistics). Trade-off: a hand-rolled harness has no extra dependency and is easy to explain; JMH would be the next step for publication-grade numbers.

Links: [JMH](https://github.com/openjdk/jmh), [How NOT to measure latency (Gil Tene)](https://www.youtube.com/watch?v=lJ8ydIuPFeU)