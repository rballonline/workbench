# workbench

Examples and showcase of various back and front end code

## Getting started

There are three ways to run this, depending on whether you're actively developing or just want the whole thing running.

### VSCode Day-to-day development (hot reload)

- Bring up MySQL (`docker compose up`), :
- (Ctrl+Shift+D) to bring up the Run and Debug panel.
- Choose **"Full stack: spring-reactive + vue-app"** (or **"Full stack: spring-mvc + vue-app"**)

### Day-to-day development (hot reload)

- Bring up MySQL (`docker compose up`)

Backend:

```bash
# spring-reactive/
./gradlew bootRun          # spring-boot-devtools auto-restarts on change
```

Backend API (Spring): http://localhost:8080

`spring-mvc/` is the same backend on the blocking servlet stack (same API, same port), so the frontends work against either - run one at a time:

```bash
# spring-mvc/
./gradlew bootRun
```

Frontend:

```
# vue-app/
npm run dev                # Vite HMR on :3002, proxies /api and /ws to :8080
```

Open the site at http://localhost:3002.

### Full stack in Docker

```
docker compose -f docker-compose.spring-reactive-vue.yml up --build
# or the blocking backend:
docker compose -f docker-compose.spring-mvc-vue.yml up --build
```

- Frontend (Vue app): http://localhost:3002
- Backend API (Spring): http://localhost:8080

Note: changes to source code aren't picked up automatically here - rerun with `--build` after editing backend or frontend code.

## Tests and coverage

| Project | Runner | Command |
| --- | --- | --- |
| `spring-reactive` | JUnit 5 + JaCoCo | `./gradlew test` (unit), `./gradlew integrationTest` (Testcontainers, needs Docker) |
| `spring-mvc` | JUnit 5 + JaCoCo | `./gradlew test` (unit), `./gradlew integrationTest` (Testcontainers, needs Docker) |
| `vue-app` | Vitest + Vue Test Utils | `npm test` |
| `angular-app` | Vitest via Analog's Angular plugin | `npm test` |

To run everything with coverage and refresh the in-app **Test coverage** page (both front ends have one):

```bash
scripts/coverage.sh
```

This runs both backends' unit and integration tests, both front-end suites, and writes `coverage-summary.json` for the pages to read.
The file is generated and git-ignored, so the page shows a hint until you run the script. HTML reports are in
`spring-reactive/build/reports/jacoco/jacocoFullReport/html`, `spring-mvc/build/reports/jacoco/jacocoFullReport/html`, `vue-app/coverage/` and `angular-app/coverage/`.

Angular 19 has no built-in Vitest support (it arrives as the CLI default in 21), so `angular-app` uses `@analogjs/vite-plugin-angular`.
Upgrading Angular would let it drop that plugin.
