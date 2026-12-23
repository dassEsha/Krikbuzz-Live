# Krikbuzz Live Backend (MVP)

Java 17, Spring Boot 4.2.1, PostgreSQL, Spring Security/JWT, raw WebSocket, Spring AI OpenAI.

## Before running
1. Create PostgreSQL database:
   `CREATE DATABASE krikbuzz_db;`
2. Set environment variables in IntelliJ Run Configuration:
   - `DB_USERNAME=postgres`
   - `DB_PASSWORD=your_postgres_password`
   - `JWT_SECRET=replace-with-a-long-random-secret-at-least-32-bytes`
   - `ADMIN_EMAIL=admin@krikbuzz.local`
   - `ADMIN_PASSWORD=ChangeMe123!` (change this)
   - `OPENAI_API_KEY=your_openai_api_key` (optional for boot; required for real AI calls)
3. Run `BackendApplication`.

The demo match is seeded automatically and the simulator inserts a delivery every 3 seconds.

## API
- GET `/api/health`
- POST `/api/auth/signup` `{ "name":"Fan", "email":"fan@example.com", "password":"password123" }`
- POST `/api/auth/login` `{ "email":"fan@example.com", "password":"password123" }`
- GET `/api/matches`
- GET `/api/matches/demo/balls?since=0`
- WS `ws://localhost:8080/ws?matchId=demo&since=0`
- POST `/api/matches/demo/predictions` (Bearer token) `{ "innings":1, "over":1, "bucket":"0-5" }`
- GET `/api/matches/demo/leaderboard`
- POST `/api/matches/demo/chat` (Bearer token) `{ "text":"Good shot!" }`
- POST `/api/matches/demo/ask` (Bearer token) `{ "question":"What is the current score?" }`
- POST `/api/matches/demo/simulate` (ADMIN bearer token)

## Notes
- Signup always creates FAN. Admin account is seeded from environment variables.
- The demo simulator currently models a simplified innings and legal deliveries only. Extras and innings transitions need extending for full cricket scoring.
- AI calls are best-effort and never block the ball insert/broadcast. Without a valid OpenAI API key, deterministic fallback responses are used.
- Chat moderation includes an AI check when configured plus a small local fallback keyword check. This is a demo-level moderation layer, not production-grade safety.
- WebSocket replay is sequenced. This MVP serializes replay and broadcast per match; for production fan-out across multiple instances use Redis pub/sub and a proper distributed event architecture.
- Prediction points: exact bucket 10, adjacent bucket 3, otherwise 0.
