# Yubi Challenge: Problem 1, High-Precision Bond Pricing Engine

A deterministic fixed-income pricing engine in plain Java 21. Given a bond's term sheet and a settlement date, it:

- builds the **cash-flow schedule** (end-of-month rule, short first stubs, no date drift)
- applies **5 market day-count conventions** (30/360 US, 30E/360, ACT/360, ACT/365F, ACT/ACT ISDA)
- prices **clean, dirty and accrued interest** from a yield
- solves the **yield to maturity** from a price (Newton-Raphson with a guaranteed bisection fallback)
- measures **price sensitivity** (the brief's price elasticity): modified/Macaulay duration, convexity, DV01

| | |
|---|---|
| **Tests** | 39 unit, edge-case and invariant tests; they run inside `docker build`, so a failing test fails the build |
| **Stress check** | 100,000 seeded random bonds, 0 round-trip failures (price → yield → price) |
| **Speed** | ~22,500 bonds/sec single-thread for the full pipeline (p50 24 µs), ~66,000 bonds/sec in parallel |
| **Write-up** | [SUBMISSION.md](SUBMISSION.md) |

---

## Quick start

**One command** (Linux/macOS, needs Docker):
```bash
make run
```
Without `make` (any OS):
```bash
docker build -t bond-pricer . && docker run --rm bond-pricer
```
This compiles, runs all tests, then prices [`data/sample_bonds.csv`](data/sample_bonds.csv). That file has 7 valid bonds and 3 deliberately invalid rows, to show that bad input is reported and skipped.

| Task | Command |
|---|---|
| Price your own file | `docker run --rm -v "$PWD/my.csv:/app/my.csv" bond-pricer my.csv` |
| Benchmark (100k bonds) | `make bench` |
| Tests, without Docker | `./mvnw test` (Windows: `.\mvnw.cmd test`) |
| Run, without Docker | `./mvnw -q package -DskipTests && java -jar target/bond-pricer-1.0.0.jar data/sample_bonds.csv` |

Builds are reproducible: every dependency, Maven plugin and Docker image tag is pinned, and Maven itself is pinned through the wrapper.

### Input format
```csv
id,faceValue,couponRate,frequency,issueDate,maturityDate,dayCount,settlement,quoteType,quote
GSEC-2033,100,0.0718,2,2023-07-24,2033-07-24,THIRTY_360_US,2026-12-08,YIELD,0.0665
CORP-AAA-5Y,100,0.0825,1,2024-03-15,2029-03-15,ACT_365F,2026-12-08,PRICE,101.40
```
- Rates are decimals (`0.0825` = 8.25%). `frequency` is coupons per year: 1, 2, 4 or 12. Dates are ISO `yyyy-MM-dd`.
- `quoteType` says what `quote` holds: `YIELD` (price the bond at it) or `PRICE` (a clean price; the yield is solved from it).

### Output
```csv
id,settlement,yield,cleanPrice,dirtyPrice,accruedInterest,modDuration,convexity,dv01
GSEC-2033,2026-12-08,0.06650000,102.792735,105.465291,2.672556,5.103458,32.707093,0.053824
```
Results go to **stdout** and errors to **stderr** (`line 9: Frequency must be 1, 2, 4 or 12`), so `> out.csv` captures clean data only.

---

## Execution flow

```
 data/*.csv ──► Main ──► CsvParser.parseLine ──► QuoteRow (Bond + settlement + quote)
                  │
                  ├─ quote is a PRICE? ──► YieldSolver.solveYield ──┐
                  │                                                 ▼ yield
                  ├──────────────────────────────────────► BondPricer.price ──► PriceResult
                  │                                           │   ▲
                  │                     ScheduleGenerator ────┘   │ yearFraction
                  │                     (cash flows)        DayCountConvention
                  │
                  └──────────────────────────────────────► RiskCalculator.compute ──► RiskMetrics
                                                            (bump yield ±1 bp, reprice)
```
`BondPricer` is the single source of truth: the solver and the risk calculator only *call* it, so no pricing formula is written twice.

---

## Repository layout

```
├── src/main/java/com/yubi/bond/   engine source (one package per responsibility)
├── tests/com/yubi/bond/           JUnit 5 tests, mirroring the source packages
├── data/                          sample input CSV
├── docs/                          learning and engineering logs
├── Dockerfile                     multi-stage: build + test, then a slim JRE runtime image
├── Makefile                       build | run | test | bench
├── pom.xml                        Maven build; all versions pinned; test root set to tests/
├── mvnw, mvnw.cmd, .mvn/          Maven wrapper: downloads the pinned Maven, no install needed
├── README.md                      this file
└── SUBMISSION.md                  technical write-up
```

### Packages and classes

| Package | Class | What it does |
|---|---|---|
| `bond` | **`Bond`** | Immutable term sheet (record). Its constructor rejects invalid values, so an invalid bond can't exist. |
| | **`Main`** | Command-line entry point: streams the CSV, prices each row, and isolates errors per row. |
| `bond.daycount` | **`DayCountConvention`** | Enum of the 5 conventions; each constant carries its own `yearFraction` formula. |
| `bond.schedule` | **`ScheduleGenerator`** | Builds coupon dates and cash flows from a `Bond`. |
| | **`CashFlow`** | One payment: `(date, amount)`. |
| `bond.pricing` | **`BondPricer`** | Yield → dirty price, clean price and accrued interest. |
| | **`PriceResult`** | Output of `BondPricer`. |
| | **`YieldSolver`** | Price → yield (Newton-Raphson, with a bisection fallback). |
| `bond.risk` | **`RiskCalculator`** | Duration, convexity and DV01 by bump-and-reprice. |
| | **`RiskMetrics`** | Output of `RiskCalculator`. |
| `bond.io` | **`CsvParser`** | Pure function: one CSV line → `QuoteRow`; every bad field becomes one exception type. |
| | **`QuoteRow`** | A parsed row: bond, settlement date, quote type, quote. |
| | **`QuoteType`** | `YIELD` or `PRICE`: what the `quote` column means. |
| `bond.bench` | **`Benchmark`** | Seeded random stress test: throughput, p50/p99 latency, parallel speed-up, round-trip check. |

### Names that need a word of explanation

| Name | Where | Meaning |
|---|---|---|
| `couponRate` | `Bond` | **Annual** rate as a decimal (`0.08` = 8%), not a percent. |
| `couponAmount()` | `Bond` | Coupon paid **per period**, not per year: 100 face, 8%, semi-annual → `4.0`. |
| `frequency` | `Bond` | Coupon payments **per year** (1, 2, 4, 12), not months between them (that's `step = 12 / frequency`). |
| `yearFraction(start, end)` | `DayCountConvention` | Time between two dates **in years**, by that convention's rules (e.g. 181 days = `0.5` under 30/360). |
| `regularStart` | `ScheduleGenerator` | Where the first coupon period *would* start on the regular grid; differs from `issueDate` when the first period is a short **stub**. |
| `k` | `ScheduleGenerator` | Number of periods counted back **from maturity**. Dates are always computed from maturity to avoid drift. |
| `settlement` | `BondPricer` | The day the buyer pays. Only cash flows **strictly after** it belong to the buyer. |
| `prev` / `next` | `BondPricer` | Start and end of the current coupon period. `prev` is the **issue date** in the first period. |
| `w` | `BondPricer` | Fraction of the current period **still remaining** (0 < w ≤ 1); payment *k* is discounted over `w + k` periods. |
| `dirty` vs `clean` | `PriceResult` | Dirty = cash actually paid; clean = dirty − accrued, the price quoted on screens. |
| `g`, `slope` | `YieldSolver` | `g` = price error at the current yield guess; `slope` = numerical d(price)/d(yield). |
| `lo` / `hi`, `minYield` | `YieldSolver` | Bisection bracket; `minYield` keeps `1 + y/f > 0` so prices stay defined. |
| `H` vs `BUMP` | `YieldSolver` / `RiskCalculator` | Both are yield nudges, of different sizes: `1e-6` for Newton's slope, `1e-4` (1 bp) for risk. Convexity divides by `BUMP²`, so a tiny bump would amplify rounding noise. |
| `dv01` | `RiskMetrics` | Money change for a **0.01%** yield move, in the bond's own currency units (scales with face value). |
| `quote` | `QuoteRow` | A yield **or** a clean price, depending on `type`. |
| `t0` vs `s`, `lat` | `Benchmark` | `t0` = start of the whole run, `s` = start of one bond; `lat` = per-bond latencies in ns. |
| `checksum` | `Benchmark` | Sum of results: makes the JIT keep the work, and must match between the single-thread and parallel runs. |

---

## Tests

| Test class | What it proves |
|---|---|
| `BondTest` | Every invalid field is rejected (including `NaN` and same-day maturity). |
| `DayCountConventionTest` | Hand-worked fractions; invariants run for **every** convention (same day → 0, reversed → error). |
| `ScheduleGeneratorTest` | Regular coupons, end-of-month rule, no date drift, stub proration, zero coupon, totals add up. |
| `BondPricerTest` | Matches hand calculation; par when coupon = yield; dirty = clean + accrued; price falls as yield rises. |
| `YieldSolverTest` | price → yield → price round trip from −1% to 60%; closed-form zero coupon; rejects bad prices. |
| `RiskCalculatorTest` | Closed-form zero-coupon duration and convexity; convexity improves a 200 bp prediction; maturity and coupon effects. |
| `CsvParserTest` | Parses messy whitespace; every malformed line gives one exception type. |

Expected values come from formulas, financial identities or round trips, never from hardcoded "magic" outputs (see [bug #5](docs/BUGLOG.md)).

---

## Docs

| File | Contents |
|---|---|
| [SUBMISSION.md](SUBMISSION.md) | The technical write-up: approach, architecture, invariants, benchmarks, trade-offs, AI audit |
| [docs/CONCEPTS.md](docs/CONCEPTS.md) | Every domain and engineering concept used, step by step, from bond basics to benchmarking |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Design decisions, the alternatives considered, and why |
| [docs/BUGLOG.md](docs/BUGLOG.md) | Every bug hit: symptom, root cause, fix, lesson. AI-caused ones are tagged **[AI]** |
