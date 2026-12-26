---
name: java-modernization
description: Plan and carry out the rebuild of the legacy Order Desk app on Java 21, Maven and Spring Boot with behaviour checks after every step. Use when asked to plan, migrate, modernize, port or verify the new version.
argument-hint: "plan | step N | verify"
---

# Java modernization

Needs `docs/assessment.md`. If it is missing, run the legacy-assessment skill first.

## Target

- Java 21, Maven, and a Spring Boot release that is currently supported. Look up the version; do not rely on memory.
- Spring Data JPA with an H2 file database, and Flyway for the schema and seed data.
- Thymeleaf for the HTML pages, JUnit 5 for tests.
- Code in `modern/`, listening on 127.0.0.1:8081 so both apps can run side by side.

If the user wants a different stack, change this section first.

## Plan

Write `docs/plan.md` with the steps below, adapted to the assessment. For each step give the files, the checks, and the open decisions that block it.

1. **Skeleton:** Maven project that builds, starts and has one passing test.
2. **Domain:** products, orders and pricing as plain classes with unit tests, no framework code.
3. **Persistence:** schema, seed data loaded from `data/*.dat`, repositories. Placing an order and reducing stock happen in one transaction.
4. **Web:** same paths, parameters and response text as the legacy app.
5. **Security:** escape output, validate input, take the admin password from configuration.
6. **Clean-up:** README for the new app, dependency check, optional Dockerfile.

## Rules that are easy to get wrong

- **Money:** use `BigDecimal` built from strings, never from `double`. Round once, where the legacy code does. The legacy code rounds a `double`, so compare both versions over many prices and quantities, and list any that differ by a cent for the user.
- **Dates:** store a `LocalDate`, but show `dd/MM/yy` wherever the legacy app does. The report's `month` parameter is `MM/yy`.
- **Errors:** the legacy app returns HTTP 200 with a body starting `ERROR:`. Keep that until the user approves real status codes, because callers may depend on it.
- **Stock:** two simultaneous orders must not oversell. Use locking or a conditional update, and test it with threads.
- **Order ids:** continue from the highest existing id.
- **Admin password:** read it from the environment. For the baseline run only, set it to the legacy value. Never commit it as a default.

## Checks after each step

```
mvn -f modern/pom.xml verify
```

From step 4 on, also start the new app with freshly loaded seed data and run, from the repository root:

```
java -cp build BaselineCheck http://localhost:8081
```

`BaselineCheck` places orders, so reset the database before every run. If a step fails its checks, fix it before starting the next.

## Final verification

- Both commands above pass on a clean checkout.
- Each risk in the assessment is fixed, or listed as accepted by the user.
- Each approved fix has its own test showing the new behaviour.
- `docs/decisions.md` lists every intended difference from the legacy app.
