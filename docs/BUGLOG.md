# Bug Log

Bugs I hit, how I diagnosed them, and the lesson. AI-caused bugs are marked **[AI]** (feeds the AI Assistance Audit Log in SUBMISSION.md).

| # | Symptom | Root cause | Fix | Lesson |
|---|---|---|---|---|
| 1 | A bond with maturity == issue date was accepted | `maturityDate.isBefore(issueDate)` is false when the dates are equal | Use `!maturityDate.isAfter(issueDate)` | Check the boundary of every comparison: "before" is not the same as "not after" |
| 2 | `faceValue = NaN` passed validation | Every comparison with NaN is false, so `NaN <= 0` is false | Add `!Double.isFinite(x)` checks | Validating `double` input needs NaN/Infinity checks; plain comparisons can't catch them |
| 3 | Code wouldn't compile under Maven | No `package` line, and the file sat in the repo root | `package com.yubi.bond;` + `src/main/java/com/yubi/bond/` | The package must match the folder path |
