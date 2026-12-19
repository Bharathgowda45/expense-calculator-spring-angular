# Expense Calculator (Spring Boot + Angular)

A database-backed expense calculator: add, edit and delete expenses in ₹,
set a monthly budget, see category and day-by-day breakdowns, search and
filter, move between months, and export a month to CSV.

## Links

- **Live app:** https://expense-calculator-spring-angular.onrender.com
- **Health check:** https://expense-calculator-spring-angular.onrender.com/api/health
- **GitHub repository:** https://github.com/Bharathgowda45/expense-calculator-spring-angular
- **GitHub Actions (CI):** https://github.com/Bharathgowda45/expense-calculator-spring-angular/actions
- **CI workflow file:** https://github.com/Bharathgowda45/expense-calculator-spring-angular/blob/main/.github/workflows/ci.yml
- **Render web service:** https://dashboard.render.com/web/srv-dciubq0u01pc73ajd2a0
- **Render Blueprint:** https://dashboard.render.com/blueprint/exs-dciu9irtqb8s73aljf3g
- **Neon database project:** https://console.neon.tech/app/projects/shy-cell-07059311/branches/br-autumn-night-bi2anbht

> Deployed 19 December 2026 on free plans only: Render free web service
> (Oregon, sleeps after inactivity — first request can take about a minute)
> with a free Neon PostgreSQL database (Singapore, 0.5 GB, scales to zero).
> Login is Basic Auth with username `admin`; the password is the
> `APP_PASSWORD` value in the Render web service's **Environment** tab
> (never commit it). `DATABASE_URL` in Render holds the Neon connection
> string; if you reset the Neon role password in the Neon console, update
> `DATABASE_URL` in Render to match.

## Stack

- **Backend:** Java 21 + Spring Boot 3.5 (Spring Web, Spring Data JPA,
  Bean Validation, Spring Security) in `src/`
- **Frontend:** Angular 22 (standalone components, signals) in `frontend/`,
  calling the relative `/api` endpoints
- **Database:** PostgreSQL in production (`DATABASE_URL`); an H2 file
  database for zero-setup local development and tests
- **Amounts:** stored as integer paise (1 ₹ = 100 paise) to avoid
  floating-point rounding; the API and UI work in rupees
- **Auth:** HTTP Basic Auth when `APP_PASSWORD` is set — always set it
  before exposing the app on a public domain. Username comes from
  `APP_USERNAME` (default `admin`). `/api/health` is always public.
- **Deployment:** one Docker image (Angular build copied into Spring Boot's
  static resources, SPA fallback to `index.html`), Docker Compose, and a
  Render Blueprint (`render.yaml`) with auto-deploy from GitHub

## Run locally

Requires Java 21 and Node 24.

Backend (API on http://localhost:8080, H2 file DB in `./data/`):

```bash
./mvnw spring-boot:run
# or: make run
```

Frontend dev server (http://localhost:4200, proxies `/api` to :8080):

```bash
cd frontend
npm ci
npm start
# or from the repo root: make frontend
```

With no `APP_PASSWORD` set, login is disabled locally and a warning is
logged. To try the login locally: `APP_PASSWORD=secret ./mvnw spring-boot:run`
and sign in as `admin` / `secret`.

## Run with Docker + PostgreSQL

```bash
APP_PASSWORD=change-me docker compose up --build
# or: make docker-up
# open http://localhost:8080 (login: admin / your password)
```

This starts the app and a PostgreSQL 16 database with a named volume, the
same shape as the hosted deployment.

## Build

```bash
make build   # Angular production build + copy into static/ + Maven package
make test    # backend tests + Angular production build
```

The Docker image build (`docker build -t expense-calculator-spring-angular .`)
is the production build artifact used by Render and Docker Compose. It is a
multi-stage build: Node builds Angular, Maven builds the jar with the
Angular output in `src/main/resources/static/`, and a JRE 21 image runs it
on `$PORT` (default 8080).

## Tests

```bash
./mvnw test
```

Covers expense CRUD, search/category filters, monthly summary, budget
set/clear, CSV export, validation errors, and Basic Auth (MockMvc + H2).
GitHub Actions (`.github/workflows/ci.yml`) runs the backend tests, builds
the Angular frontend, and builds the Docker image on every push to `main`
and every pull request.

## Deploy on Render (from this GitHub repo)

1. Create a free account at [render.com](https://render.com) and connect
   your GitHub account.
2. Choose **New → Blueprint** and select this repository. Render reads
   `render.yaml` and creates:
   - the `expense-calculator-spring-angular` web service (Docker), and
   - the `expense-calculator-spring-db` PostgreSQL database,
   wired together with `DATABASE_URL`, plus a generated `APP_PASSWORD`.
   The app converts Render's `postgres://…` `DATABASE_URL` to a JDBC URL
   automatically (honouring `PGSSLMODE`).
3. When the deploy finishes, open the service URL Render gives you and
   check `<url>/api/health` returns `{"ok":true,…}`.
4. Log in with username `admin` and the `APP_PASSWORD` value shown in the
   service's **Environment** tab. Change it there any time.
5. Every push to `main` redeploys automatically.

> ⚠️ Render's **free PostgreSQL database expires about 30 days after
> creation and is then deleted** unless upgraded to a paid plan. Export a
> CSV backup from the app before then, or plan to migrate/upgrade.

## API

All endpoints except `/api/health` require Basic Auth when `APP_PASSWORD`
is set. Months are `YYYY-MM`; amounts are in rupees.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Health check (`{"ok":true,…}`) |
| GET | `/api/meta` | Categories and payment methods |
| GET | `/api/expenses?month=&category=&q=` | List expenses for a month, optional category/search filter |
| POST | `/api/expenses` | Create an expense |
| PUT | `/api/expenses/{id}` | Update an expense |
| DELETE | `/api/expenses/{id}` | Delete an expense |
| GET | `/api/summary?month=` | Monthly total, count, budget, remaining, category + daily breakdowns |
| GET | `/api/budget?month=` | Get the month's budget |
| PUT | `/api/budget` | Set budget (`{"month":"2026-12","amount":20000}`; `amount: null` clears) |
| DELETE | `/api/budget?month=` | Clear the month's budget |
| GET | `/api/export.csv?month=` | Download the month's expenses as CSV |

Validation failures return HTTP 400 with `{"error": "…"}`.
