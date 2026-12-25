# Krikbuzz Live

A real-time cricket match centre: live scoreboard, ball-by-ball feed, over predictions, leaderboard, fan chat and "Ask the match". A simulator keeps a demo match (id `demo`) running forever.

See [ARCHITECTURE.md](ARCHITECTURE.md) for how it works.

## Tech stack

- **Backend:** Java 17, Spring Boot 4.2, Spring Security (JWT), Spring Data JPA, WebSocket, Spring AI 2.1
- **Database:** PostgreSQL
- **Frontend:** React 19, Vite 8

## Project layout

```
krikbuzz_backend/    Spring Boot API, WebSocket hub, simulator
krikbuzz_frontend/   React web app
```

## Run locally

You need JDK 17+, PostgreSQL and a Node version supported by Vite 8.

### 1. Database

```sql
CREATE DATABASE krikbuzz_db;
```

Tables are created on first start.

### 2. Backend

Set these environment variables (PowerShell shown):

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "your-db-password"
$env:APP_JWT_SECRET = "a-long-random-string-of-at-least-32-characters"
$env:APP_ADMIN_PASSWORD = "your-admin-password"
$env:OPENAI_API_KEY = "your-llm-key"
# Needed when the key is from Groq (the default model is a Groq model)
$env:SPRING_AI_OPENAI_BASE_URL = "https://api.groq.com/openai/v1"

cd krikbuzz_backend
.\mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`. Check `GET /api/health`.

| Variable | Purpose | Default |
|---|---|---|
| `OPENAI_MODEL` | LLM model | `llama-3.1-8b-instant` |
| `RAPIDAPI_KEY` | Optional real-world scores | off |
| `CRICKET_POLL_MS` | How often to fetch them | `600000` |

The admin account is `admin@krikbuzz.local`. It is created only if it doesn't exist, so changing the password later has no effect.

### 3. Frontend

```powershell
cd krikbuzz_frontend
copy .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173`. `VITE_API_URL` and `VITE_WS_URL` in `.env` point to the backend.

## Using the app

- Anyone can view matches, the live feed, the scorecard and the leaderboard.
- Log in to predict, chat and ask questions.
- Predict the next over's runs: `0-5`, `6-10` or `11+`. The right range scores 10 points and a neighbouring range 3.
- Chat allows 5 messages per 10 seconds. Abusive messages are blocked.
- Admins can bowl a ball by hand.
- Use the header button to switch between light and dark themes.

## API

| Method and path | Access |
|---|---|
| `GET /api/health` | Public |
| `POST /api/auth/signup`, `POST /api/auth/login` | Public |
| `GET /api/matches` | Public |
| `GET /api/matches/{id}/balls?since={seq}` | Public |
| `GET /api/matches/{id}/leaderboard` | Public |
| `POST /api/matches/{id}/predictions` | Logged in |
| `GET`, `POST /api/matches/{id}/chat` | Logged in |
| `POST /api/matches/{id}/ask` | Logged in |
| `POST /api/matches/{id}/simulate` | Admin |
| `GET /api/live-matches` | Public |
| `POST /api/live-matches/refresh` | Admin |
| `WS /ws?matchId={id}&since={seq}` | Public |

Send the token as `Authorization: Bearer <token>`.

## Tests

```powershell
cd krikbuzz_backend
.\mvnw.cmd test

cd ..\krikbuzz_frontend
npm run lint
npm run build
```

## Before deploying

- Remove passwords and secrets from `application.properties` and keep them in environment variables.
- Add the frontend's address to `CorsConfig`, which currently allows only localhost.
- Set `VITE_API_URL` (`https://`) and `VITE_WS_URL` (`wss://`) before building.
- Configure the host to serve `index.html` for all routes.
