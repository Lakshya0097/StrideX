# StrideX

Full-stack running analytics and race-time prediction web application built with **Spring Boot 3 (Java 21)**, **MySQL (TiDB Cloud in production)**, and **React (Vite)**.

## Architecture

```text
+-------------------+       HTTPS / REST + JWT       +------------------------+       JDBC / TLS       +-----------------------+
|  React (Vite) UI  | -----------------------------> |  Spring Boot 3 API     | ---------------------> |  MySQL 8 / TiDB Cloud |
|  (Vercel)         | <----------------------------- |  (Render / Docker)     | <--------------------- |  Serverless           |
+-------------------+      JSON (Metrics & Zones)    +------------------------+                        +-----------------------+
                                                                |
                                                                +-- GPX XML Parser (XXE-safe DOM)
                                                                +-- Haversine Distance & Elevation Gain
                                                                +-- Riegel Predictor (T2 = T1*(D2/D1)^1.06)
```

## Features

- **Authentication**: Athlete registration & login with BCrypt password hashing, password strength validation (`8+` chars with upper/lowercase + digit), in-memory per-IP login rate limiting (`5` attempts / `60s`), and stateless HS256 JWT (`GET /api/v1/athlete/me`). Fail-fast startup rejects missing or `< 32`-byte `JWT_SECRET`.
- **Security Tradeoffs (JWT Storage & Rate Limiter)**:
  - **JWT in `localStorage`**: Chosen for simplicity across cross-origin Vercel + Render deployments. Tradeoff: tokens in `localStorage` are readable by JavaScript if an XSS vulnerability exists; a production hardening upgrade would store the JWT in an `httpOnly`, `Secure`, `SameSite` cookie paired with CSRF protection.
  - **In-memory Login Rate Limiter**: `LoginRateLimiter` tracks sliding-window attempts in memory per JVM instance (and reads `X-Forwarded-For`, which assumes deployment behind a trusted proxy). It resets on restart and does not share state across multiple backend instances (which would require Redis).
- **Database Migrations (Flyway)**: Schema is versioned in `backend/src/main/resources/db/migration/V1__init.sql` with `spring.jpa.hibernate.ddl-auto=validate` on MySQL.
- **GPX Upload & Parsing**: Multipart `.gpx` upload (5 MB limit) parsing `<trkpt lat lon>` with `<ele>` and `<time>`, rejecting malformed or oversized files with structured JSON errors.
- **Metrics Engine**: Great-circle distance via the **Haversine formula**, duration, average pace (`/km`), and cumulative positive elevation gain.
- **Riegel Predictions & Pace Zones**: Predicts **5K**, **10K**, and **Half Marathon** finish times using Pete Riegel's formula `T2 = T1 * (D2 / D1)^1.06`, plus 5 training pace zones, persisted per activity (`"this run"`) and aggregated across recent history (`"based on your history"` via `GET /api/v1/athlete/me/predictions` and `/trend`).
- **Historical Best-of-N Design Note**: `PerformanceProfileService` inspects the athlete's most recent `N` activities (`stridex.prediction.history-size`, default `10`), filters out efforts under `1 km` or `5 minutes`, and selects the fastest equivalent 5K effort as the fitness basis. Choosing best-of-N is deliberately optimistic (reflecting peak current fitness rather than easy recovery jogs); alternatives include averaging the top 3 efforts or applying exponential recency weighting.
- **Paginated Activity History**: Sortable & paginated history (`GET /api/v1/activities`) with JPA auditing (`createdAt`, `updatedAt`), global `@RestControllerAdvice` error handling, and SLF4J logging.

## API Endpoints

| Method | Path | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | Register athlete and return JWT |
| `POST` | `/api/v1/auth/login` | Public | Authenticate athlete and return JWT |
| `GET` | `/api/v1/athlete/me` | Bearer | Current authenticated athlete profile |
| `GET` | `/api/v1/athlete/me/predictions` | Bearer | History-based race predictions and pace zones (best-of-N) |
| `GET` | `/api/v1/athlete/me/trend` | Bearer | Chronological equivalent-5K performance trend series |
| `POST` | `/api/v1/activities/upload` | Bearer | Upload `.gpx` file, compute metrics & predictions |
| `GET` | `/api/v1/activities` | Bearer | Paginated, sortable list of athlete activities |
| `GET` | `/api/v1/activities/{id}` | Bearer | Single activity metrics, predictions & pace zones |
| `DELETE` | `/api/v1/activities/{id}` | Bearer | Delete an activity owned by the athlete |
| `GET` | `/actuator/health` | Public | Health check for Render / Docker |

## Local Setup

### 1. Backend (Spring Boot 3 + MySQL)

1. Start MySQL locally (or Docker: `docker run --name stridex-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=stridex -p 3306:3306 -d mysql:8.0`).
2. Copy `backend/.env.example` values into your shell environment (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`).
3. Run tests (uses in-memory H2 in MySQL mode):
   ```bash
   cd backend
   mvn test
   ```
4. Run the API:
   ```bash
   mvn spring-boot:run
   ```

### 2. Frontend (React + Vite)

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

### 3. Docker Build & Run

```bash
cd backend
docker build -t stridex-backend .
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/stridex?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true" \
  -e DB_USERNAME="root" \
  -e DB_PASSWORD="your_password" \
  -e JWT_SECRET="replace-with-32-plus-char-secret-key" \
  stridex-backend
```

## Deployment Notes (TiDB Cloud + Render + Vercel)

- **Database**: Create a free **TiDB Cloud Serverless** cluster and use the TLS JDBC URL (`?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3`).
- **Backend on Render**: Deploy `backend/` as a Docker Web Service and configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS` (your Vercel URL).
  > Note: Render's free tier sleeps when idle, so the first request after inactivity can take ~50-60 seconds.
- **Frontend on Vercel**: Import `frontend/`, set `VITE_API_BASE_URL` to your Render service URL, and deploy.
