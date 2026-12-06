# Yubi Challenge — Problem 1: High-Precision Bond Pricing Engine

Deterministic fixed-income pricing engine in Java 21: day-count conventions, cash-flow schedules,
clean/dirty pricing with accrued interest, and a yield-to-maturity solver.

## One-command run
```bash
make run
```
Equivalent without make:
```bash
docker build -t bond-pricer . && docker run --rm bond-pricer
```
The build compiles the code and runs the full test suite (a failing test fails the build),
then prices `data/sample_bonds.csv`.

Run on your own file:
```bash
docker run --rm -v "$PWD/my_bonds.csv:/app/my_bonds.csv" bond-pricer my_bonds.csv
```

## Local development
```bash
./mvnw test        # Windows: .\mvnw.cmd test
```

## Docs
- [SUBMISSION.md](SUBMISSION.md): technical write-up
- [docs/CONCEPTS.md](docs/CONCEPTS.md): domain and engineering concepts
- [docs/DECISIONS.md](docs/DECISIONS.md): design decisions and trade-offs
- [docs/BUGLOG.md](docs/BUGLOG.md): bugs found, root causes, lessons (incl. AI-caused)