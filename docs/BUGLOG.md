# Bug Log

Bugs I hit, how I diagnosed them, and the lesson. AI-caused bugs are marked **[AI]** (feeds the AI Assistance Audit Log in SUBMISSION.md).

| # | Symptom | Root cause | Fix | Lesson |
|---|---|---|---|---|
| 1 | A bond with maturity == issue date was accepted | `maturityDate.isBefore(issueDate)` is false when the dates are equal | Use `!maturityDate.isAfter(issueDate)` | Check the boundary of every comparison: "before" is not the same as "not after" |
| 2 | `faceValue = NaN` passed validation | Every comparison with NaN is false, so `NaN <= 0` is false | Add `!Double.isFinite(x)` checks | Validating `double` input needs NaN/Infinity checks; plain comparisons can't catch them |
| 3 | Code wouldn't compile under Maven | No `package` line, and the file sat in the repo root | `package com.yubi.bond;` + `src/main/java/com/yubi/bond/` | The package must match the folder path |
| 4 | Accrued interest was always 0 (and w always 1) in the first coupon period | `prev` fell back to `settlement` instead of `issueDate`, so yearFraction(prev, settlement) = 0 | `prev = issueDate` when there's no earlier coupon | A fallback value must mean the same thing as the normal value: "start of the current accrual period", not "today" |
| 5 **[AI]** | `matchesHandCalculationOnCouponDate` failed: expected 105.34603813591, got 105.34602389892 | The AI-written test hardcoded an "expected" price from memory that was wrong in the 5th decimal place; the engine was correct (hand check: 8/1.06 + 8/1.06² + 108/1.06³ = 105.346024) | Compute expected values from the formula inside the test instead of magic numbers | When code and test disagree, verify both independently; a test is only as trustworthy as its expected value |
| 6 | Batch summary always said `failed=0`, and every error after the first reported the wrong line number | The catch block incremented `lineNo` instead of `failed` | `failed++` in the catch | Keep event counters (failures) separate from position counters (line number); only the loop should move the position |
| 7 | Benchmark latencies grew with every bond, so p50/p99 were meaningless | `lat[i] = nanoTime() - t0` subtracted the start of the *whole run* instead of this bond's start `s`, so it measured cumulative time | `lat[i] = nanoTime() - s` | Name timers for what they measure (`runStart`, `bondStart`); a one-letter mix-up gives numbers that look plausible but are wrong |
| 8 | `bench` target missing from `.PHONY` in the Makefile | New target added without registering it as phony; a file named `bench` would make `make bench` silently do nothing | Add `bench` to `.PHONY` | Declare every non-file target phony |
