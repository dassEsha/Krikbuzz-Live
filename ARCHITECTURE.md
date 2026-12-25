# Architecture

## Overview

```mermaid
flowchart LR
  UI[React app] -- REST + JWT --> API[Spring Boot API]
  UI <-- WebSocket --> HUB[WebSocket hub]
  SIM[Ball simulator] --> DB[(PostgreSQL)]
  SIM --> HUB
  API --> DB
  API --> HUB
  SIM --> AI[LLM]
  API --> AI
```

It is a single Spring Boot instance.

## Components

| Component | Role |
|---|---|
| `MatchSimulator` | Bowls a ball every 2.5 s, updates the score, scores predictions |
| `CricketMatch` | Cricket rules: legal balls, strike, T20 innings, chase, next game |
| `BallWebSocketHandler` | Replays missed balls and broadcasts live messages |
| `PredictionService` | Locking, scoring, leaderboard |
| `ChatService` | Rate limit, moderation, storage, broadcast |
| `AiService`, `CommentaryService`, `MatchStats` | LLM calls and match figures |
| `LiveCricketService` | Optional cached scores from RapidAPI |

## Data

Users, matches, ball deliveries, predictions and chat messages are stored in PostgreSQL.

- Each ball has a `seq` that is unique per match and keeps increasing across games.
- `gameNo` separates one looped game from the next.
- Each ball stores the score after it, so clients can show a correct scoreboard from any ball.
- Wides and no-balls add a run but do not count as legal balls.
- A user can predict an over only once per game and innings.

## Life of a ball

1. Under a shared lock, the simulator creates the ball and updates the match in one transaction.
2. After the commit, the ball is broadcast.
3. Commentary is generated asynchronously, saved and sent as a `commentary` message, so it never delays the ball.
4. When an over or innings ends, predictions are scored. The leaderboard is sent after a completed over or a wicket.

WebSocket message types are `ball`, `commentary`, `chat` and `leaderboard`.

## How a reconnecting fan gets missed balls

The client remembers the last `seq` and reconnects with `since=<seq>`, waiting longer after each failure (up to 10 s). The server sends every later ball in order, then adds the session to the live list. Replay and broadcast are `synchronized`, so live balls cannot overtake the replay. The server tracks the last `seq` sent to each session and skips repeats, and the client ignores them too.

## Prediction locking

The open over is the next one with no balls in it. A wide or no-ball therefore locks an over too. Predictions and the simulator share a lock, so a prediction cannot slip in while a ball is being saved.

## How the AI is stopped from inventing stats

- Java calculates totals, top scorer and bowling figures from stored balls of the current game.
- The model receives only those figures and is told to refuse anything else.
- A reply containing a number that is not in the data is replaced with a refusal.

The number check cannot catch a real number attached to the wrong player, or a false claim with no digits. Commentary is prompted with ball data only, but its output is not checked.

Moderation asks the model for `BLOCK` or `ALLOW`. If the call fails, only a short word list is applied.

## What breaks first at 100,000 fans

1. **WebSocket fan-out.** One thread sends to every session in turn, so delivery will exceed 1 second and delay the simulator. One server is also unlikely to hold that many connections.
2. **Reconnect storms.** Replay blocks live broadcasts, and a new visitor (`since=0`) downloads the whole history.
3. **Leaderboard.** It loads every prediction for the match and looks up names one by one.
4. **Chat.** Every message goes to every fan and needs a moderation call.
5. **Single-instance state.** Rate limits, locks and sessions live in memory.

## Next steps

- Run several instances with Redis pub/sub, and move rate limits to Redis.
- Run the simulator on one instance only.
- Give each session its own send queue, and limit replay size.
- Keep leaderboard totals in a table or Redis.
- Add AI innings summaries.
- Load test with 50 clients against the deployed link.
