# Decisions

| # | Decision | Alternatives | Why |
|---|---|---|---|
| 1 | Java 21 + Maven + JUnit 5 | Python | Matches Yubi's Java backend role; Maven pins dependency versions for reproducible builds |
| 2 | `double` for pricing math, rounded only at output | `BigDecimal` everywhere | `BigDecimal` can't do fractional `pow`/`exp`/`log` and is 10–100× slower; industry pricers (QuantLib) use `double`. Precision is kept by tolerance-based tests |
| 3 | Tests in root `tests/` via `<testSourceDirectory>` | Maven default `src/test/java` | The brief's required repo layout |
| 4 | Bond validated in a record's compact constructor | Validate inside the pricing functions | Fail fast: an invalid bond can't exist, so the pricing code never needs to re-check |
| 5 | Yield solver: Newton-Raphson with bisection fallback | Newton only; bisection only; Brent | Newton converges in ~3–6 steps (fast path); bisection is guaranteed because price is strictly decreasing in yield (safe path); covers bad guesses, zero-coupon long bonds and extreme prices |
| 6 | Central-difference derivative for Newton | Analytic derivative | Reuses the tested `BondPricer` with no duplicated formula; O(h²) error is irrelevant since convergence is judged on price error, not the derivative |
| 7 | Plain Java CLI, no Spring Boot | Spring Boot REST service | A stateless batch engine needs no container; it keeps the build small and the 3-minute run easy. A REST layer can wrap the engine later without changing it |
| 8 | Per-row error isolation in the CSV runner | Fail the whole batch on the first bad row | Unseen/adversarial input is expected; one bad row is reported to stderr with its line number and the rest still price |
| 9 | Risk by bump-and-reprice with a 1 bp bump | Analytic duration/convexity formulas | Same single-source-of-truth argument as #6; 1 bp balances truncation error (O(h²)) against rounding error (≈ ε/h² for convexity) |
| 10 | Multi-stage Dockerfile with tests in the build | Single-stage image; tests run separately | Final image holds only the JRE + jar; a failing invariant test makes `docker build` fail, so it can't ship |
| 11 | No Docker Compose | Compose file | One stateless container with no dependent services (no DB or cache); Compose would add config with no benefit |
