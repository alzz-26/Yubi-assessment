# Decisions

| # | Decision | Alternatives | Why |
|---|---|---|---|
| 1 | Java 21 + Maven + JUnit 5 | Python | Matches Yubi's Java backend role; Maven pins dependency versions for reproducible builds |
| 2 | `double` for pricing math, rounded only at output | `BigDecimal` everywhere | `BigDecimal` can't do fractional `pow`/`exp`/`log` and is 10–100× slower; industry pricers (QuantLib) use `double`. Precision is kept by tolerance-based tests |
| 3 | Tests in root `tests/` via `<testSourceDirectory>` | Maven default `src/test/java` | The brief's required repo layout |
| 4 | Bond validated in a record's compact constructor | Validate inside the pricing functions | Fail fast: an invalid bond can't exist, so the pricing code never needs to re-check |
