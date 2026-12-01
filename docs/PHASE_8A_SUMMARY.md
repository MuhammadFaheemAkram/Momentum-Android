# Phase 8A — Auth and the Sync Engine (Momentum API, step 9)

## Phase Goal

Connect the app to the **Momentum API** (`~/BitFuse/Python/momentum-api`, port 8004) as a real **offline-first, two-way sync** client:
- every edit works without a network and reaches the server later;
- edits from other devices arrive;
- two devices that edit the same data offline converge.

This also fixes the two v1 bugs the API's plan found in this app: the UTC-day check-in, and Room's `REPLACE` + `CASCADE`.

Branch: `feature/api-binding` (`main` keeps the fake-API app).

## What Was Implemented

**Network and auth** (ported from Evently Android 8A):
- Retrofit + OkHttp + kotlinx.serialization; desugaring for `java.time`.
- `BuildConfig.API_BASE_URL` (`http://10.0.2.2:8004/api/v1/`, override with `-PmomentumApiBaseUrl=`); cleartext only for local hosts.
- `AuthInterceptor`; `TokenAuthenticator` (one synchronized refresh on 401); the tokens are AES-GCM encrypted with an Android Keystore key, in DataStore.
- `MomentumSessionGate`: spinner / `AuthScreen` / the app.
- Sign-up sends the phone's time zone.

**Room v2** (`core/database/`). The tables mirror the API's records, each with a `version`:
- `habits` (schedule = kind + ISO weekdays + times per week);
- `habit_entries` keyed (habit, **local date**);
- `routines`, `routine_items` (**rank**), `routine_checks` (per day);
- `goals`, `goal_progress` (per window);
- `account_settings` (the server's).

Supporting tables:
- **`pending_mutations`**: the outbox;
- **`sync_state`**: the cursor.

How the tables are written:
- No foreign keys.
- `@Upsert`, never `@Insert(REPLACE)`.
- Destructive migration from v1 (it only ever held fake demo data).

**The write path** (`data/repository/LocalWriter.kt`): every repository writes the row **and** its mutation in **one Room transaction**, then asks for a debounced sync. The UI never waits for the network.

**Mutations** (`core/sync/Mutations.kt`, `SyncCodecs.kt`):
- Made by diffing the row before and after the edit: only the **changed fields** travel, with their old values as `base`. That's what lets the server merge two devices field by field.
- Two queued edits of one row chain their bases (4→5, 5→6), so the phone never conflicts with itself.

**The sync engine** (`core/sync/SyncEngine.kt`): push the outbox (oldest first, 200 per request), then pull.
- **Push:** each result's row replaces the local copy, unless a newer edit of that row is still pending.
- **Pull:** pages are saved together with the cursor in one transaction; continuation pages of a first download send `bootstrap=true` (backend Phase 8).
- **409 `SYNC_RESET_REQUIRED`** → wipe the synced tables (not the outbox), then download everything again.
- **One sync at a time:** guarded by a Mutex.
- **Retries:** a retry resends the same `mutationId`s, and the server answers with its stored result (exactly-once).

**Scheduling** (`SyncScheduler.kt`, `SyncWorker.kt`): WorkManager with a network constraint and exponential backoff.
- **After edits:** debounced 2 s, then `APPEND_OR_REPLACE`.
- **On app start and login:** immediately.
- **Periodically:** every 15 minutes.

**Domain and screens.** The domain models are unchanged, so most screens are too. What changed:
- **Ids:** plain UUIDs made on the phone (no `habit_` prefixes).
- **"Today":** the local date (`AppClock.today()`).
- **Habit stats:** computed from the synced check-ins when read (`HabitStats`), not stored.
- **Routines:** ticks are per day, and a move changes **one** rank (`Ranks.reassign`, the longest increasing subsequence).
- **Goals:** progress counts per window; the screen shows the window's end date instead of an epoch-day number.
- **Reminders:** derived from habits; the `reminders` table is gone.
- **Badges:** a local catalogue (the server's badges arrive in 8B).
- **Settings:** "Account and sync" (changes waiting, last sync, rejections, Sync now, Log out with a warning when edits are unsent) replaces the "backup simulation".

**Removed:** `FakeHabitApiService`, `DemoNetworkData`, `DemoDataSeeder`, `SeedDemoDataUseCase`, `FakeCloudSyncWorker`, the fake DTOs, the `reminders` and `habit_completions` tables.

## Android Concepts Demonstrated

- **Outbox pattern on the device:** a row and its mutation in one transaction; WorkManager sends later.
- **Field-level mutations** (base + fields) vs whole-object uploads.
- **A cursor stored next to the data** it describes (crash-safe paging).
- **Not overwriting newer local edits** with older server answers.
- **WorkManager for sync:**
  - constraints;
  - backoff;
  - unique work;
  - why `APPEND_OR_REPLACE` (not REPLACE or KEEP);
  - an in-process debounce.
- **Room `@Upsert`** vs `REPLACE` (DELETE + INSERT and its cascades).
- **Local dates and time zones** (`java.time` with desugaring).
- **Fractional indexing** in Kotlin, matching the server byte for byte.
- **Hilt initialisation order:** a constructor that touches WorkManager during `Application` injection crashes (see Problems, 1).

## Data Flow

```text
tap ✓ ──> CompleteHabitUseCase ──> DefaultCompletionRepository
             LocalWriter.write {                         ONE Room transaction
                 habit_entries  UPSERT (habit, 2026-12-01) DONE x8
                 pending_mutations  {HABIT_ENTRY, base null, fields {status,count,note}}
             }
             ──> Room Flow ──> the screen updates at once (offline too)
             ──> SyncScheduler.requestSync()  (2 s debounce)
                     ──> WorkManager (CONNECTED) ──> SyncWorker ──> SyncEngine.sync()
                             push:  POST /sync/push  ──> results replace rows; outbox rows deleted
                             pull:  GET /sync/changes?since=N  ──> page + cursor in one transaction
```

## Measured / Verified

**Tests:**
- **58 JVM tests** (23 before). New:
  - `RanksTest`: the **API's own test vector**;
  - `MutationsTest`;
  - `AppClockTest`: the UTC-day bug and its fix;
  - `GoalWindowTest`: the server's examples;
  - `ApiContractTest`: **real JSON recorded from the API**, with every entity and every push status;
  - `SyncEngineTest`: 11 cases;
  - `TokenAuthenticatorTest`: ported.
- **5 instrumented tests** on the real Room (`RoomSyncStoreTest`):
  - editing a habit **keeps its check-ins** (the REPLACE bug);
  - a row and its mutation are written together;
  - a check-in lands on the local date;
  - pulled rows skip pending edits;
  - a reset keeps the outbox.
- **Planted bugs:** never sending `bootstrap` and ignoring the 409 were each caught by `SyncEngineTest`.

**Live, on the emulator against the API in Docker Compose (demo account):**
1. **Login and first download:** 64 rows. The phone's Room equals a fresh download from the server, every row and version (the API's `scripts/compare_phone.py`, which pulls the database with `run-as`).
2. **Online check-in:** one push, DONE ×8 on the local date. Converged.
3. **Two devices offline:**
   - **The phone (offline):** +1 twice on "Read 12 books", ✓ Morning Run.
   - **"The other device"** (a script on the same account): +1 on the same goal, **skip** Morning Run on the same day, rename "Read a Book".
   - **Network back:** WorkManager synced by itself (1 push, 2 pulls).
   - **Result:**
     - goal **7** (4 + 1 + 2: all increments kept);
     - Morning Run **DONE** (done beats skip), keeping the other device's note "rain";
     - the rename arrived;
     - phone = server, 66 rows.
4. **Routines offline:** a tick and a move made **exactly 2 mutations** (one check, one rank). Converged after reconnecting.
5. **Logout:**
   - with an unsent edit, the warning dialog appeared; "Stay" kept it, and it synced;
   - logging out then called `POST /auth/logout` (204);
   - Room was empty afterwards (rows, outbox, cursor).

## Problems Found and Fixed

1. **The app would have crashed at start**, found by the first instrumented run.
   - **Cause:** Hilt built `WorkManagerSyncScheduler` while injecting `MomentumApp` (worker factory → repositories → `LocalWriter` → scheduler). Its constructor called `WorkManager.getInstance()`, which asks `MomentumApp` for the worker factory: not injected yet (`UninitializedPropertyAccessException`).
   - **Fix:** `WorkManager` is now obtained lazily.
2. **11 `GET /sync/changes` for one check-in**, seen in the API's logs.
   - **Cause:** every screen asked for an immediate sync when it opened, and login asked twice.
   - **Fix:** screens now use the debounced request, and only the session gate starts the post-login sync. App start + 5 screens: 3 requests.
3. **Test clocks became zone-dependent:** "today" now depends on the zone, so the fixed clocks in the existing tests were pinned to UTC.
4. **My comparison script counted tombstones as rows.** Later pages of a first download can carry deletions. The app handled them; the script was wrong.
5. **Not fixed, noted:** when you move an item, `Ranks.reassign` may give the new rank to a **neighbour** instead of the item you moved. It's still exactly one changed row and the same order, but another device moving that neighbour at the same time would conflict.

## Important Files

| File | What |
| --- | --- |
| `core/sync/SyncEngine.kt` | push then pull, reset on 409, one at a time |
| `core/sync/RoomSyncStore.kt` / `SyncStore.kt` | the engine's view of Room; each write is one transaction |
| `core/sync/Mutations.kt`, `SyncCodecs.kt` | diff-based mutations; rows ↔ API JSON |
| `core/sync/Ranks.kt` | fractional indexing (port of the API's `ranks.py`) |
| `core/sync/SyncScheduler.kt`, `SyncWorker.kt` | WorkManager scheduling |
| `data/repository/LocalWriter.kt` | row + outbox in one transaction |
| `data/repository/Default*Repository.kt` | offline-first repositories |
| `core/database/entity/*.kt` | Room v2 (why it changed: `HabitEntity.kt`) |
| `core/auth/*`, `core/network/*`, `di/NetworkModule.kt` | ported auth + network stack |
| `core/navigation/MomentumSessionGate.kt` | login gate; starts sync when logged in |
| `app/src/test/resources/api/*.json` | recorded API responses |

## Interview Notes

- *"How does your app work offline?"*
  - Room is the source of truth.
  - Every edit writes the row and a mutation in one transaction.
  - WorkManager pushes the outbox, then pulls changes since a cursor.
- *"What if the request succeeds but the response is lost?"* The mutation stays in the outbox and is resent with the same id. The server replays its stored answer, so nothing is applied twice.
- *"Two devices edit the same thing offline?"*
  - Send only the changed fields with their base values, and the server merges per field.
  - Counters add increments.
  - Done beats skip.
  - Deletes win.
  - The device then takes the server's row.
- *"Why not overwrite local data with what the server sends?"* A newer local edit may still be pending. Skip those rows; the next push brings the merged answer.
- *"Why store the cursor in Room?"* So a page and the cursor commit together. A crash can't skip or double-apply a page.
- *"What's wrong with `@Insert(REPLACE)`?"* It's DELETE + INSERT. With foreign keys and `CASCADE`, editing a parent deletes its children.
- *"A day in a habit app?"* A local date in the user's zone, never `millis / 86_400_000`.

## Learning Checklist

- [ ] Turn the emulator's network off, check in, and look at `pending_mutations` (Settings shows the count)
- [ ] Turn it on and watch `POST /sync/push` then `GET /sync/changes` in the API's logs
- [ ] Explain why two +1s offline are stored as bases 4→5 and 5→6
- [ ] Explain why `completePush` skips rows with pending edits
- [ ] Change `APPEND_OR_REPLACE` to `REPLACE` in `SyncScheduler.kt`: what could a quick second edit do to a running push?
- [ ] Run `RanksTest` and compare the vector with the API's `tests/test_ranks.py`

## Future Improvements (8B)

- **Server read models:** dashboard, analytics, habit stats (schedule-aware streaks), achievements; cached for offline.
- **Settings:** account settings synced (time zone, week start, the daily summary).
- **Notifications:** the server's notifications screen.
- **Search:** on the API.
- **Goals:** goals that count check-ins show the server's progress; hide +/− for them.
- **Multi-device:** Android + iOS on the same account.
