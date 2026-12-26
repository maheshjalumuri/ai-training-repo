# Order Desk (legacy practice app)

A small order-entry web app written in an old Java style, for practising code modernization with GitHub Copilot. It was written for this purpose and is free to use, change and share (MIT-0, see `LICENSE`).

It contains deliberate security flaws and bugs. It listens on 127.0.0.1 only. Do not deploy it or put real data in it.

## Run it

You need a JDK, version 8 to 21. There is nothing else to install.

```
javac -nowarn -d build -sourcepath src src/legacy/orderdesk/OrderDesk.java test/BaselineCheck.java
java -cp build legacy.orderdesk.OrderDesk
```

On JDK 8, run `mkdir build` first. Then open http://localhost:8080/. Try SKU `KB-100`, quantity `2`. The finance report is at `/admin/report?pw=admin123&month=03/19`.

Orders you place are saved in `data/`. To reset, run `git checkout data`.

## Check its behaviour

```
java -cp build BaselineCheck
```

This starts the app on a temporary copy of the data, so your files are untouched. Run it against a rewritten version with `java -cp build BaselineCheck http://localhost:8081`.

## Modernize it with Copilot in VS Code

1. Run `git init`, then `git add .` and `git commit -m "Legacy baseline"`, so you can review and undo changes.
2. Open this folder itself in VS Code, not its parent, so Copilot finds `.github/`.
3. In the Chat view, choose **Java Modernizer** in the agents dropdown.
4. Send these one at a time and review the result before the next:
   - `Assess the legacy app`
   - `Write the modernization plan`
   - `Build step 1` (then 2, 3 and so on)
   - `Run the final verification`

The rebuild needs JDK 21 and Maven, and downloads libraries from Maven Central.

| File | Purpose |
|---|---|
| `.github/agents/java-modernizer.agent.md` | The agent: its role, limits and stages |
| `.github/skills/legacy-assessment/SKILL.md` | How to document the old app; also `/legacy-assessment` in chat |
| `.github/skills/java-modernization/SKILL.md` | Target stack, steps and checks; also `/java-modernization` in chat |
| `src/`, `data/` | The legacy app and its data files |
| `test/BaselineCheck.java` | Behaviour the new version must keep |
