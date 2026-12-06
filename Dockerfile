# ---------- Stage 1: build + test ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Dependencies first, so this layer is cached until pom.xml changes
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Then the code; `package` compiles AND runs the full test suite
COPY src ./src
COPY tests ./tests
RUN mvn -B package

# ---------- Stage 2: minimal runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/target/bond-pricer-1.0.0.jar app.jar
COPY data ./data
USER app

ENTRYPOINT ["java", "-jar", "app.jar"]
CMD ["data/sample_bonds.csv"]