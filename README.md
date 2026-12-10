# StrideX

StrideX is a full-stack running analytics and race-time prediction web application that parses uploaded GPX files into Haversine distance, average pace, elevation gain, interactive GPS route maps, and Riegel race-time projections (`5K`, `10K`, `Half Marathon`) with five personalized training pace zones computed across both single runs and historical activity trends.

- **Live Demo (Frontend — Vercel)**: `https://your-stridex-app.vercel.app` *(placeholder — deploy `frontend/` to Vercel)*
- **Live API (Backend — Render)**: `https://your-stridex-api.onrender.com` *(placeholder — deploy `backend/` to Render)*

## Screenshots

Replace these placeholder paths with real captures inside `docs/screenshots/` after deploying:

- **Login & Registration**: `docs/screenshots/stridex-auth.png`
- **GPX Upload & Analysis Results (Leaflet Route Map + Elevation Profile)**: `docs/screenshots/stridex-results-map.png`
- **Historical Performance Profile & Equivalent-5K Trend Chart**: `docs/screenshots/stridex-profile-trend.png`
- **Paginated & Sortable Activity History**: `docs/screenshots/stridex-history.png`

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.5.0, Spring Security, Spring Data JPA, Flyway (`V1__init.sql`, `V2__add_activity_route_points.sql`), JJWT 0.12.6, BCrypt, Maven
- **Database**: MySQL 8.0 (local / Docker), TiDB Cloud Serverless (planned production), H2 in MySQL mode (fast `MockMvc` tests) + Testcontainers MySQL 8.0 (`FlywayMySqlSchemaTest`)
- **Frontend**: React 19, Vite 6, React Router 7, Leaflet + `react-leaflet`, Recharts, Vitest, React Testing Library, ESLint
- **DevOps & Quality**: Docker, Docker Compose, Nginx, GitHub Actions CI (`.github/workflows/ci.yml`)

## Architecture

```mermaid
flowchart LR
    U[Browser / React 19 SPA] -->|HTTPS REST + Bearer JWT| API[Spring Boot 3.5 API]
    API --> SEC[JwtAuthenticationFilter + LoginRateLimiter]
    SEC --> SVC[ActivityService + PerformanceProfileService]
    SVC --> GPX[GpxParserService XXE-safe DOM]
    SVC --> MET[GpxMetricsCalculator Haversine + 500-pt Downsampler]
    SVC --> RIEGEL[RiegelPredictionService]
    SVC -->|Spring Data JPA + EntityGraph| DB[(MySQL 8 / TiDB Cloud)]
```

## Features

- **XXE-Safe GPX Parsing**: Parses `<trkpt lat lon>` with `<ele>` and `<time>`, rejecting empty, non-`.gpx`, oversized (`> 5 MB` -> `413`), malformed XML, `< 2` trackpoint, out-of-range coordinate, and non-chronological timestamp files.
- **Metrics & Route Downsampling**: Computes great-circle distance via the Haversine formula (`R = 6,371,000 m`), cumulative positive elevation gain, average pace, and downsamples tracks to at most `500` route points (preserving start/end and cumulative distance) for Leaflet maps and Recharts elevation profiles.
- **Historical & Per-Run Race Predictions**: Predicts `5K`, `10K`, and `Half Marathon` finish times using `T2 = T1 * (D2 / D1)^1.06` and five training pace zones anchored on predicted `15K` threshold pace. Distinguishes single-run (`"this run"`) from historical best-of-N (`"based on your history"`) via `PerformanceProfileService`.
- **Stateless JWT Security**: BCrypt password hashing, `8+` char password complexity rules, per-IP sliding-window login rate limiting (`429 Too Many Requests`), fail-fast `< 32`-byte `JWT_SECRET` startup check, and strict `(id, athleteId)` data isolation.
- **Versioned Database Migrations**: Flyway migrations (`V1__init.sql`, `V2__add_activity_route_points.sql`) with `ddl-auto=validate` on MySQL.

## API Endpoints

| Method | Path | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | Register athlete with email/password validation and return JWT (`201`) |
| `POST` | `/api/v1/auth/login` | Public | Authenticate athlete (rate-limited per IP) and return JWT (`200` / `429`) |
| `GET` | `/api/v1/athlete/me` | Bearer | Current authenticated athlete profile |
| `GET` | `/api/v1/athlete/me/predictions` | Bearer | Historical best-of-N race predictions & 5 pace zones (`404` if no eligible runs) |
| `GET` | `/api/v1/athlete/me/trend` | Bearer | Chronological equivalent-5K time series for charting |
| `POST` | `/api/v1/activities/upload` | Bearer | Upload `.gpx` file, compute metrics, route points, & predictions (`201`) |
| `GET` | `/api/v1/activities` | Bearer | Paginated, allow-listed sortable list of athlete activities |
| `GET` | `/api/v1/activities/{id}` | Bearer | Single activity metrics, downsampled `routePoints`, & predictions (`404` if not owned) |
| `DELETE` | `/api/v1/activities/{id}` | Bearer | Delete an activity owned by the authenticated athlete (`204`) |
| `GET` | `/actuator/health` | Public | Health check for Docker / Render |

## Getting Started

### Prerequisites

- **Docker Compose path**: Docker Desktop (or Docker Engine + Compose v2)
- **Local dev path**: Java 21+, Maven 3.9+, Node.js 20+, and MySQL 8.0

### Environment Variables

| Variable | Default (Local) | Description |
| :--- | :--- | :--- |
| `DB_URL` | `jdbc:mysql://localhost:3306/stridex?...` | JDBC connection URL (MySQL 8 or TiDB Cloud TLS URL) |
| `DB_USERNAME` | `root` | Database username |
| `DB_PASSWORD` | *(empty locally)* | Database password |
| `JWT_SECRET` | *(required — no default)* | HS256 signing secret, minimum `32` UTF-8 bytes (app fails fast if missing/short) |
| `JWT_EXPIRATION_MS` | `86400000` | JWT validity duration in milliseconds (`24h`) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Comma-separated allowed browser origins |
| `JPA_DDL_AUTO` | `validate` | Hibernate DDL mode (`validate` with Flyway) |
| `PREDICTION_HISTORY_SIZE` | `10` | Recent activity window size `N` for `PerformanceProfileService` |
| `LOGIN_RATE_LIMIT_MAX_ATTEMPTS` | `5` | Max login attempts per IP per window |
| `LOGIN_RATE_LIMIT_WINDOW_SECONDS` | `60` | Login rate-limit sliding window duration in seconds |
| `PORT` | `8080` | HTTP server port |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Frontend build/dev API base URL |

### Run with Docker Compose

From `stridex/`:

```bash
docker compose up --build
```

- **Web UI**: `http://localhost:5173`
- **Backend Health**: `http://localhost:8080/actuator/health`
- Stop and clean up containers: `docker compose down` (add `-v` to wipe the MySQL volume).

### Run Without Docker

1. Start MySQL 8.0 locally and create an empty `stridex` database (or keep `createDatabaseIfNotExist=true` in `DB_URL`).
2. Start the backend from `stridex/backend/`:
   ```bash
   export DB_URL="jdbc:mysql://localhost:3306/stridex?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   export DB_USERNAME="root"
   export DB_PASSWORD="your_password"
   export JWT_SECRET="replace-with-a-32-plus-character-random-secret-key"
   mvn spring-boot:run
   ```
3. Start the frontend from `stridex/frontend/`:
   ```bash
   cp .env.example .env
   npm install
   npm run dev
   ```

### Run Tests & Checks

- **Backend** (requires Docker running for `FlywayMySqlSchemaTest` Testcontainers MySQL 8.0):
  ```bash
  cd backend
  mvn test
  ```
- **Frontend** (lint, Vitest, production build):
  ```bash
  cd frontend
  npm ci
  npm run lint
  npm test
  npm run build
  ```

## Design Decisions and Tradeoffs

- **Haversine Distance**: Models Earth as a sphere (`R = 6,371,000 m`), avoiding geodesic/WGS84 ellipsoid complexity. Accurate within ~0.3–0.5% for running distances; raw GPS jitter from watches can still over-report distance slightly without Kalman smoothing.
- **Riegel Formula & Best-of-N History**: `T2 = T1 * (D2/D1)^1.06` assumes aerobic endurance scaling across well-paced efforts between roughly `1.5 km` and `Marathon`. `PerformanceProfileService` inspects the last `N` runs (`>= 1 km` and `>= 5 min`) and picks the fastest equivalent 5K effort—an optimistic choice representing peak current fitness rather than letting recovery jogs pull predictions down. Alternatives include averaging top 3 runs or exponential recency weighting.
- **XXE Prevention**: `GpxParserService` disables `disallow-doctype-decl`, external general/parameter entities, and external DTDs on `DocumentBuilderFactory` before parsing untrusted GPX XML uploads.
- **N+1 Query Fix**: `ActivityRepository` uses `@EntityGraph(attributePaths = "prediction")` on paginated and single-item queries so `Activity` and `Prediction` load in a single `LEFT JOIN` instead of `N+1` selects.
- **Sort Allow-Listing & Bounded Pagination**: `ActivityService` validates `Pageable` sort fields against `ALLOWED_SORT_FIELDS` and clamps page size (`1..50`) to prevent invalid property exceptions or oversized payloads.
- **Route Downsampling**: `GpxMetricsCalculator` downsamples tracks to `<= 500` evenly spaced points (preserving endpoints and cumulative distance) stored as `route_points_json` (`LONGTEXT`), preventing multi-megabyte JSON responses on 10,000+ point marathon GPX files.
- **JWT in `localStorage` & In-Memory Rate Limiter**: Keeping the JWT in `localStorage` simplifies cross-origin Vercel + Render requests, at the tradeoff of exposure if an XSS bug occurs (hardening upgrade: `httpOnly`, `Secure`, `SameSite` cookie + CSRF token). `LoginRateLimiter` is per-JVM-instance in memory and relies on `X-Forwarded-For` behind a trusted proxy; horizontal scaling requires Redis.

## Deployment Readiness (TiDB Cloud + Render + Vercel)

- **TiDB Cloud Serverless (MySQL 8-compatible)**:
  - Connection URL format (note port `4000` and TLS parameters):
    ```text
    jdbc:mysql://<tidb-host>:4000/stridex?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=UTC
    ```
  - Flyway (`flyway-mysql`) applies `V1__init.sql` and `V2__add_activity_route_points.sql` on an empty TiDB Serverless database with `JPA_DDL_AUTO=validate`. Avoid mixing Hibernate `ddl-auto=update` and Flyway on the same schema without baselining.
- **Render (Backend Docker Web Service)**:
  - Point Render at `backend/Dockerfile`, set `PORT=8080`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JPA_DDL_AUTO=validate`, and `CORS_ALLOWED_ORIGINS=https://your-stridex-app.vercel.app`.
  - *Cold start note*: Render's free tier spins down after inactivity; the first request after sleep can take ~50–60 seconds.
- **Vercel (Frontend)**:
  - Import `frontend/`, set `VITE_API_BASE_URL=https://your-stridex-api.onrender.com`, and deploy.

## Limitations and Future Work

- No automated Kalman/spike smoothing on noisy GPS elevation spikes (cumulative positive gain can read slightly high on noisy barometric/GPS tracks).
- Single-node in-memory login rate limiter resets on container restart.
- Future enhancements: OAuth / `httpOnly` cookie auth, split pace-per-km table on `ResultsPage`, and Redis-backed rate limiting.

## License

MIT — see [LICENSE](LICENSE).
