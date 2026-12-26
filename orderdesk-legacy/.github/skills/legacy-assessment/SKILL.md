---
name: legacy-assessment
description: Analyse a legacy Java codebase before changing it. Use when asked to assess, audit, document or reverse-engineer the legacy app, extract its business rules, or list its risks and technical debt.
argument-hint: "optional: a file or area to focus on"
---

# Legacy assessment

Write `docs/assessment.md`. Do not change any code.

## Steps

1. Confirm the app builds and its behaviour is pinned. From the repository root:

   ```
   javac -nowarn -d build -sourcepath src src/legacy/orderdesk/OrderDesk.java test/BaselineCheck.java
   java -cp build BaselineCheck
   ```

   If a check fails, report it and stop: there is no safe baseline to work from.

2. Read every file in `src/` and `data/`. The code is small, so do not sample it.

3. Write these sections:

   - **Endpoints:** method, path, parameters, response type, and what an error looks like to the caller, including its HTTP status.
   - **Business rules:** each rule in plain language with `file:line`. Give the order in which price rules apply, exact boundaries (`>` or `>=`), and where rounding happens.
   - **Data:** file formats, field types, date format, and what happens when a value is missing or contains the separator.
   - **Risks:** security, data loss, concurrency, error handling, and outdated APIs. Give each a severity, `file:line`, and an input or sequence that triggers it.
   - **Suspected bugs:** behaviour that looks unintended. For each, state what happens now and ask the user whether to keep or fix it.
   - **Not covered by BaselineCheck:** behaviour a rewrite could break without any check failing.

4. Verify each risk and suspected bug by tracing the code or trying it. To try it, copy `data/` to a temporary folder and run `java -cp build legacy.orderdesk.OrderDesk 8090 <that folder>`. Mark anything you could not confirm as unconfirmed.

## Done when

Every endpoint and every branch in `PriceCalc.java` appears in the document, and each finding has a `file:line`.
