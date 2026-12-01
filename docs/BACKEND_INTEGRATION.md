# Backend Integration

Momentum talks to the **Momentum API** (async FastAPI + PostgreSQL + Redis, in `~/BitFuse/Python/momentum-api`, port 8004). This work lives on the `feature/api-binding` branch; `main` keeps the fake-API app.

| Step | What | Status |
| --- | --- | --- |
| 8A | Login/sign-up/logout, encrypted tokens + silent refresh, Room v2 with an **outbox**, the **sync engine** (push, then pull) in WorkManager, local dates, the UTC-day and REPLACE/CASCADE fixes | ✅ Done (review), [summary](PHASE_8A_SUMMARY.md) |
| 8B | The server's dashboard, analytics, stats and achievements; settings synced; notifications; search; Android + iOS on one account | ⏳ Next |

## How the pieces fit

```text
ViewModel -> UseCase -> Repository ── LocalWriter.write { row + mutation }   ONE Room transaction
                           │                    └─> SyncScheduler.requestSync()  (2 s debounce)
                           └── reads: Room Flows (never the network)

WorkManager (CONNECTED, backoff) -> SyncWorker -> SyncEngine.sync()      one at a time (Mutex)
    1. push   pending_mutations, oldest first, 200 per POST /sync/push
              results replace local rows (unless a newer edit is pending); outbox rows deleted
    2. pull   GET /sync/changes?since=<cursor>[&bootstrap=true]
              each page + the new cursor in one transaction (RoomSyncStore)
              409 SYNC_RESET_REQUIRED -> wipe synced tables (not the outbox), download again

OkHttp (authenticated): AuthInterceptor + TokenAuthenticator (refresh once on 401)
MomentumSessionGate: Loading -> spinner, LoggedOut -> AuthScreen, LoggedIn -> the app (+ sync now, periodic 15 min)
```

## What changed, screen by screen

| Screen | Before (fake API) | Now |
| --- | --- | --- |
| Login | none | `AuthScreen`: log in or sign up (the phone's time zone is sent) |
| Habits, Dashboard | demo habits; stats stored on the habit | synced habits; streaks/rates computed from synced check-ins when read |
| Check-in / skip | `epochDay` of the **UTC** day; editing the habit wiped its check-ins | the **local date**; a habit edit is an in-place update |
| Routines | `sortOrder` renumbering; `isCompleted` forever | a move changes one **rank**; ticks are **per day** |
| Goals | one counter that never reset; "Due day 20788" | progress **per window** (day/week/month); "Ends Sun 6 Dec" |
| Reminders | a table only the fake API filled | derived from each habit's reminder time, on its days |
| Achievements | fake, pre-unlocked | the same 5 badges, locked until the local rules unlock them (server badges in 8B) |
| Settings | "Backup simulation" | "Account and sync": changes waiting, last sync, rejections, Sync now, Log out (warns about unsent edits) |

## Run it

```bash
cd ~/BitFuse/Python/momentum-api && docker compose up -d        # or: fastapi dev app/main.py --port 8004
```

Then run the app on the emulator and log in as `demo@momentum.app` (password: `DEMO_USER_PASSWORD` in the API's `.env`). Check the phone against the server with the API's `python -m scripts.compare_phone`.
