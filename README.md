# StrideX

StrideX is a running web app. You upload a GPX file from a run and it shows your distance, pace and elevation gain, draws the route on a map, and guesses what time you could run for 5K, 10K and a half marathon.

https://stride-x-chi.vercel.app

![Results page](result.png)

## Why I made this

I run and wanted to see what I could do with the data from my own runs. Apps like Strava show a lot of numbers but not how they are calculated, so I decided to build my own version and learn how it works. It also gave me a reason to practise Spring Boot, React and login security on something I actually care about.

## What it does

- Register and login (passwords are hashed with BCrypt, login uses JWT)
- Upload a .gpx file and see distance, average pace, elevation gain, a route map and an elevation chart
- Shows predicted 5K, 10K and half marathon times and 5 training pace zones
- Predictions use your recent runs, not only the one you just uploaded, and there is a chart of how your fitness changes over time
- Activity history with pagination, sorting and delete

| Login | Upload and results | History and trend |
| :---: | :---: | :---: |
| ![](docs/screenshots/stridex-auth.png) | ![](docs/screenshots/stridex-results-map.png) | ![](docs/screenshots/stridex-profile-trend.png) |

## Tech used

- Backend: Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway
- Database: MySQL 8 (Docker for local), TiDB Cloud for the deployed version
- Frontend: React 19, Vite, React Router, Leaflet, Recharts
- Tests: JUnit 5, Mockito, MockMvc, Testcontainers, Vitest
- Other: Docker Compose, GitHub Actions

## How it is built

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

A few things in the code that I want to explain:

**Distance.** The distance between each pair of GPS points is calculated with the Haversine formula and then added up. It assumes the Earth is a perfect sphere, which is good enough for running, but GPS noise can make the total a bit too high.

**Predictions.** I use the Riegel formula: `T2 = T1 * (D2 / D1)^1.06`. For each recent run it works out an equivalent 5K time and takes the best one. Using the best one is optimistic, but it stops slow easy runs from making the prediction worse. Another option would be averaging the top few runs. Riegel is also not very accurate for very short or very long distances.

**GPX upload safety.** GPX is XML, so the parser has external entities and DTDs turned off to block XXE attacks. It also rejects empty files, files over 5 MB, bad coordinates and timestamps that go backwards.

**N+1 queries.** The activity list loads each activity together with its prediction using `@EntityGraph`, so it does not run an extra query for every row.

**Route points.** A marathon file can have 10,000+ points, so the route is reduced to at most 500 points before it is sent to the map.

## Run it

With Docker:

```bash
git clone https://github.com/<your-username>/stridex.git
cd stridex
docker compose up --build
```

Open http://localhost:5173 for the app and http://localhost:8080/actuator/health for the API health check.

Without Docker (needs Java 21, Maven, Node 20+ and MySQL 8):

```bash
# backend
cd backend
export DB_URL="jdbc:mysql://localhost:3306/stridex?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_password"
export JWT_SECRET="any-random-string-at-least-32-characters-long"
mvn spring-boot:run

# frontend (new terminal)
cd frontend
cp .env.example .env
npm install
npm run dev
```

Tests:

```bash
cd backend && mvn test      # Docker must be running for the Testcontainers test
cd frontend && npm test && npm run lint
```

Environment variables:

| Variable | What it is for |
| :--- | :--- |
| DB_URL, DB_USERNAME, DB_PASSWORD | Database connection |
| JWT_SECRET | Key used to sign tokens, at least 32 bytes (app will not start without it) |
| CORS_ALLOWED_ORIGINS | Frontend URLs that are allowed to call the API |
| PREDICTION_HISTORY_SIZE | How many recent runs are used for predictions (default 10) |
| LOGIN_RATE_LIMIT_MAX_ATTEMPTS, LOGIN_RATE_LIMIT_WINDOW_SECONDS | Login limit per IP (default 5 per 60 seconds) |
| VITE_API_BASE_URL | API URL used by the frontend |

## API

| Method | Path | Login needed | What it does |
| :--- | :--- | :--- | :--- |
| POST | /api/v1/auth/register | No | Create account |
| POST | /api/v1/auth/login | No | Login (rate limited) |
| GET | /api/v1/athlete/me | Yes | Current user |
| GET | /api/v1/athlete/me/predictions | Yes | Predictions and pace zones from recent runs |
| GET | /api/v1/athlete/me/trend | Yes | Equivalent 5K times over time |
| POST | /api/v1/activities/upload | Yes | Upload a GPX file |
| GET | /api/v1/activities | Yes | List activities (pages, sorting) |
| GET | /api/v1/activities/{id} | Yes | One activity with route and predictions |
| DELETE | /api/v1/activities/{id} | Yes | Delete an activity |

## Deployment

Database on TiDB Cloud, backend on Render, frontend on Vercel, all free plans.

- TiDB uses port 4000 and needs TLS: `jdbc:mysql://<host>:4000/stridex?sslMode=VERIFY_IDENTITY&serverTimezone=UTC`
- Flyway creates the tables on an empty database and Hibernate only checks them (`JPA_DDL_AUTO=validate`)
- Set `CORS_ALLOWED_ORIGINS` to the Vercel URL and `VITE_API_BASE_URL` to the Render URL

## Limitations

- The JWT is kept in localStorage. It is simple, but it is exposed if there is an XSS bug. An httpOnly cookie would be safer.
- The login rate limiter is stored in memory, so it resets when the server restarts.
- GPS elevation is noisy, so elevation gain can be a bit high.
- Predictions are only estimates.

## Things I want to add

- Smooth the GPS data
- Cookie based login
- Per kilometre splits on the results page
- A personal Riegel exponent for each user instead of fixed 1.06

## License

MIT
