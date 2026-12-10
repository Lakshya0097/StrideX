# StrideX

A running analytics app I built to learn full-stack development with a real use case. You upload a GPX file from a run, and StrideX works out your distance, pace and elevation gain, draws the route on a map, and predicts what you could run over 5K, 10K and a half marathon.

**Live demo:** [add your Vercel link](https://your-stridex-app.vercel.app) (the backend runs on Render's free tier, so the first request after a quiet period can take around a minute to wake up)

![Results page](docs/screenshots/stridex-results-map.png)

## Why I built it

[Write 2 to 3 honest sentences here in your own words. For example: why you picked running, what you wanted to practise (Spring Security, JWT, working with raw GPS data), and what you were curious about. Delete this line when done.]

## What it does

- Sign up and log in (passwords hashed with BCrypt, sessions use JWT)
- Upload a `.gpx` file and get distance, average pace, elevation gain and a route map with an elevation profile
- See predicted 5K, 10K and half marathon times, plus five training pace zones
- Get predictions based on your recent history, not just the one run you uploaded, and see a trend chart of your fitness over time
- Browse, sort and delete past activities (paginated)

| Login | Upload and results | History and trend |
| :---: | :---: | :---: |
| ![](docs/screenshots/stridex-auth.png) | ![](docs/screenshots/stridex-results-map.png) | ![](docs/screenshots/stridex-profile-trend.png) |

## Tech stack

- **Backend:** Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway
- **Database:** MySQL 8 (Docker locally), TiDB Cloud Serverless in production
- **Frontend:** React 19, Vite, React Router, Leaflet, Recharts
- **Testing:** JUnit 5, Mockito, MockMvc, Testcontainers (MySQL), Vitest, React Testing Library
- **Other:** Docker Compose, GitHub Actions

## How it works

```mermaid
flowchart LR
    U[React app] -->|REST + JWT| API[Spring Boot API]
    API --> AUTH[JWT filter and login rate limiter]
    API --> SVC[Activity and performance services]
    SVC --> GPX[GPX parser]
    SVC --> MET[Haversine metrics and route downsampling]
    SVC --> PRED[Riegel predictions]
    SVC --> DB[(MySQL / TiDB)]
```

The parts I found most interesting to build:

**Distance from GPS points.** I use the Haversine formula to get the distance between consecutive trackpoints and add them up. It treats the Earth as a sphere, which is accurate enough for running, but noisy GPS data can make the total read slightly high.

**Race predictions.** I use the Riegel formula, `T2 = T1 * (D2 / D1)^1.06`. For each recent run I work out an equivalent 5K time and take the best one as a rough measure of current fitness. Taking the best effort is optimistic on purpose, so slow recovery runs don't drag the prediction down. Averaging the top few runs would be a more cautious alternative. Riegel is also less reliable for very short and very long distances.

**Parsing untrusted files.** GPX files are XML, so the parser has external entities and DTDs turned off to prevent XXE attacks. It also rejects empty files, files over 5 MB, bad coordinates and out-of-order timestamps.

**Avoiding N+1 queries.** Activities and their predictions are loaded together with `@EntityGraph`, so listing a page of activities does not fire one extra query per row.

**Route downsampling.** A marathon file can have over 10,000 points. I cut it down to at most 500 evenly spaced points (keeping the start and end) before sending it to the map, so responses stay small.

## Running it

### With Docker (easiest)

```bash
git clone https://github.com/<your-username>/stridex.git
cd stridex
docker compose up --build
```

Then open http://localhost:5173. The API health check is at http://localhost:8080/actuator/health.

### Without Docker

You need Java 21, Maven, Node 20+ and a local MySQL 8.

```bash
# backend
cd backend
export DB_URL="jdbc:mysql://localhost:3306/stridex?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_password"
export JWT_SECRET="use-a-random-string-of-at-least-32-characters"
mvn spring-boot:run

# frontend (new terminal)
cd frontend
cp .env.example .env
npm install
npm run dev
```

### Tests

```bash
cd backend && mvn test        # needs Docker running for the Testcontainers MySQL test
cd frontend && npm test && npm run lint
```

### Configuration

| Variable | Purpose |
| :--- | :--- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Database connection |
| `JWT_SECRET` | Signing key, at least 32 bytes (the app refuses to start without it) |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins |
| `PREDICTION_HISTORY_SIZE` | How many recent runs are used for predictions (default 10) |
| `LOGIN_RATE_LIMIT_MAX_ATTEMPTS` / `LOGIN_RATE_LIMIT_WINDOW_SECONDS` | Login rate limit (default 5 per 60 s) |
| `VITE_API_BASE_URL` | API address used by the frontend |

## API

| Method | Path | Auth | What it does |
| :--- | :--- | :--- | :--- |
| POST | `/api/v1/auth/register` | No | Create an account |
| POST | `/api/v1/auth/login` | No | Log in (rate limited per IP) |
| GET | `/api/v1/athlete/me` | Yes | Current user |
| GET | `/api/v1/athlete/me/predictions` | Yes | Predictions and pace zones from recent history |
| GET | `/api/v1/athlete/me/trend` | Yes | Equivalent 5K times over time |
| POST | `/api/v1/activities/upload` | Yes | Upload a GPX file |
| GET | `/api/v1/activities` | Yes | List activities (paginated, sortable) |
| GET | `/api/v1/activities/{id}` | Yes | One activity with route and predictions |
| DELETE | `/api/v1/activities/{id}` | Yes | Delete an activity |

## Deployment notes

I deployed the database on TiDB Cloud Serverless, the backend on Render and the frontend on Vercel. A few things that matter if you do the same:

- TiDB uses port 4000 and needs TLS, so the JDBC URL looks like `jdbc:mysql://<host>:4000/stridex?sslMode=VERIFY_IDENTITY&serverTimezone=UTC`
- Flyway creates the schema on an empty database, and Hibernate only validates it (`JPA_DDL_AUTO=validate`)
- Set `CORS_ALLOWED_ORIGINS` to your exact Vercel URL and `VITE_API_BASE_URL` to your Render URL

## Known limitations

- The JWT is stored in `localStorage`. That is simple and works across Vercel and Render, but it is exposed if there is ever an XSS bug. An `httpOnly` cookie would be safer.
- The login rate limiter lives in memory, so it resets on restart and would not work across multiple instances without something like Redis.
- GPS elevation is noisy, so elevation gain can read a bit high.
- Riegel is a rough model. Predictions are estimates, not guarantees.

## What I'd do next

- Smooth GPS noise before calculating distance and elevation
- Move to cookie-based auth
- Add a per-kilometre split table on the results page
- Try fitting a personal Riegel exponent per athlete instead of the fixed 1.06

## License

MIT
