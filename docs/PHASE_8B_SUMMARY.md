# Phase 8B — Server Read Models and Multi-Device (Momentum API, step 10)

## Phase Goal

8A made the app sync its **facts** (habits, check-ins, routines, goals). 8B takes the **derived numbers** from the API too:
- streaks, rates, the dashboard, analytics, badge progress and the per-day calendar are computed with **one set of rules on the server**;
- they're **cached** on the phone, so every screen still opens instantly and works offline.

Also in 8B:
- account settings synced;
- the server's notifications;
- real search;
- a second device's changes showing up on this one.

Branch: `feature/api-binding`.

## What Was Implemented

**Two kinds of data, two strategies:**

| | Facts (8A) | Derived numbers (8B) |
| --- | --- | --- |
| Examples | a check-in, a habit's title, a goal's count | a streak, the consistency score, "4 of 7" for a badge |
| Edited on the phone? | yes, offline | never |
| How they travel | outbox → `POST /sync/push`; `GET /sync/changes` | `GET /dashboard`, `/analytics`, `/habits`, `/goals`, `/achievements`, `/habits/{id}/calendar`, `/notifications` |
| On the phone | Room tables | `read_models`: the JSON + its **ETag** |

**The read-model cache** (`core/readmodel/ReadModelStore.kt`):
- each answer is stored as JSON with its ETag;
- the next request sends `If-None-Match`, and an unchanged answer is an empty **304**;
- screens observe it as a Room Flow.

**When it refreshes** (`ReadModelRefresher.kt`):
- **after every sync**, because the server then has this phone's edits. Skipped when a sync moved nothing and the models are under a minute old.
- **when a screen opens:** the calendar on Habit Detail, the inbox on Notifications.

**New badges:**
- compares the badges before and after a refresh;
- a badge unlocked since the last answer shows a **local notification** (new channel "Badges");
- the first download isn't treated as news.

**Room v3, the first real migration** (`core/database/Migrations.kt`):
- adds `read_models` and drops 8A's local `achievements`;
- since 8A the database holds the outbox (edits that exist nowhere else), so the update must not drop it;
- `MigrationTest` builds a real v2 database from the exported schema and checks that the outbox, the rows and the cursor survive.

**Screens:**

| Screen | 8A (local) | 8B |
| --- | --- | --- |
| Dashboard | v1 formulas; first 5 habits | server's "2 of 3 due habits done", best streak, consistency, last 7 days; **only habits due today** |
| Habits / Detail | v1 streak rules | server streaks with their unit (d or **w** for weekly habits); a **6-week heatmap** (done, partly done, skipped, missed, not due); dates in the history |
| Analytics | computed locally | `GET /analytics` (one consistency formula, the same on iOS) |
| Badges | local catalogue + rules engine + worker | the server's badges with progress ("8/30"); rules engine and `AchievementCheckWorker` removed |
| Goals | approximated counts; +/− on every goal | goals that count check-ins show the server's count, **no +/−** ("From check-ins") |
| Notifications (new; the bell) | — | the pushes the server sent (summary, nudges, badges), cached |
| Search | four hard-coded results | `GET /search` (titles and descriptions), debounced 300 ms with `mapLatest`; **offline: titles in Room** |
| Settings | — | "Account (synced)": week start, server pushes, daily summary on/off and time. Edits go through the outbox as a `SETTINGS` row (key `{}`) |

**Also:**
- **Sync when the app is opened:** `ProcessLifecycleOwner`, so another device's changes appear quickly.
- **Time zone follows the phone:** at session start, if the phone's zone differs from the account's, a SETTINGS mutation updates it.
- **Honest numbers** (`feature/common/SyncNote.kt`): with unsent edits, screens with server numbers say they'll update after the next sync.

## Android Concepts Demonstrated

- Facts vs derived data in an offline-first app.
- **HTTP caching by hand:** ETag, `If-None-Match`, 304; why an explicit Room cache rather than OkHttp's cache (it works fully offline, and it's a Flow).
- **Room migrations:**
  - `Migration`, exported schemas, `MigrationTestHelper`;
  - why destructive migration ends once local data is precious.
- **`ProcessLifecycleOwner` and `androidx.startup`:** removing the whole `InitializationProvider` also disables it. Remove only `WorkManagerInitializer`.
- **Search:** `debounce` + `distinctUntilChanged` + `mapLatest`; an old answer can't replace a newer one.
- **Detecting change across refreshes** to notify once.

## Data Flow

```text
check-in (8A path) -> Room + outbox -> SyncWorker: push, pull
                                          └─> ReadModelRefresher (8B)
                                                GET /habits      If-None-Match: W/"65b2.."  -> 200 new stats | 304
                                                GET /dashboard   ...                          -> read_models (Room)
                                                GET /achievements ... new unlock? -> local notification
Screens: Room Flows of habits (facts) + read_models (numbers) -> instantly, offline too
App to foreground -> requestSync()   ·   another device's edit -> here within seconds
```

## Measured / Verified

**Tests:**
- **62 JVM tests.** New:
  - `ReadModelContractTest`: the **real** responses of all 9 read endpoints, recorded from the API;
  - `SyncEngineTest`: refresh after a sync, not after an offline one; skipped when nothing moved.
  - Removed: the tests of the deleted local calculators.
- **9 instrumented tests:**
  - `MigrationTest`;
  - `ReadModelStoreTest`: the cached ETag is sent, a 304 keeps the body, a badge is notified exactly once.

**Live** (emulator + the API in Docker, demo account):
1. **A real app update:**
   - the **8A** build was installed and logged in, and one offline edit made (the goal, 7 → 8);
   - the **8B** build was installed over it, still offline;
   - the database was v3, the edit still in the outbox, the cursor kept, `achievements` gone, `read_models` created;
   - online, the push was APPLIED, and phone = server (68 rows).
2. **First read-model fetch:**
   - 6 models were stored with their ETags (the inbox has none);
   - after that, refreshes were **304**: 3 rounds, all 304.
3. **The Dashboard:**
   - "2 of 3 due habits done", best streak **8** (8A's local rules said 5), consistency **39** (8A's formula said 28);
   - the Mon/Wed/Fri habit is not listed on a Tuesday.
4. **Habit Detail:** the heatmap shows the skipped day as neutral, which is why the server's streak is 8.
5. **Another device's check-ins:**
   - one was picked up at app start ("3 of 3");
   - with the app in the background, another device checked in, and **13 s** after the app came back: "4 of 4";
   - the badge progress counts them ("48/100").
6. **Search:**
   - online, a goal, a habit and a routine step for "read";
   - offline, "morning" found the habit and the routine by title in **2.3 s**.
7. **Settings:** "summary 30 min later" was one SETTINGS mutation (`dailySummaryTime` only, with its base) and reached the server in **2.9 s**. Then it was set back to 21:00.

## Problems Found and Fixed

1. **Another device's changes waited for the next trigger** (up to the 15-minute periodic sync). The phone made no request after the other device's check-in.
   - **Fix:** sync when the app comes to the foreground.
   - **But:** the manifest removed all of `androidx.startup`, which `ProcessLifecycleOwner` needs, so now only `WorkManagerInitializer` is removed.
2. **4 syncs queued while offline ran back to back**, and each re-fetched all 6 models: 24 requests, all 304.
   - **Fix:** a sync that moved nothing doesn't refresh models fetched less than a minute ago (tested).
3. **My test helper built a 304 that Retrofit rejects** (`Response.error(code, …)` needs ≥ 400). A real 304 arrives as an error response built from the raw OkHttp response, so the test does the same.
4. **The emulator's stylus-handwriting keyboard dropped characters** and moved focus. Twice, the demo password was typed into the visible email field during automated login (screenshots deleted at once; never printed).
   - **Fix:** the live checks now locate fields from the accessibility tree and type in small chunks, verifying the masked length.

## Not Fixed, Noted

- **Right after the network comes back,** JobScheduler waited about **3 minutes** before starting the queued sync (it waits for the network to be validated). On a stable network an edit reached the server in **2.9 s**.
  - Possible fix: **expedited work** (`setExpedited`) for syncs the user triggers. Below Android 12 that needs a foreground-service notification.
- **Offline search** is instant with no network; with Wi-Fi up but the server down, it waits for the 10-second connect timeout.
- **New badges** are noticed by the phone after a sync. The server's own pushes go only to the fake provider (backend Phase 7).

## Important Files

| File | What |
| --- | --- |
| `core/readmodel/ReadModelStore.kt` | the cache: ETag, 304, Flow |
| `core/readmodel/ReadModelRefresher.kt` | what is refreshed when; new-badge notification |
| `core/database/Migrations.kt` + `androidTest/.../MigrationTest.kt` | the first real migration |
| `core/network/dto/ReadModelDtos.kt` | the read endpoints' shapes |
| `data/repository/Default{Habit,Analytics,Achievement,Goal}Repository.kt` | facts from Room + numbers from the cache |
| `data/repository/DefaultAccountRepositories.kt` | account settings (offline-first), notifications, search |
| `feature/common/SyncNote.kt` | "these numbers update after the next sync" |
| `feature/notifications/`, `feature/search/` | the new screens |
| `MomentumApp.kt`, `AndroidManifest.xml` | sync on foreground; the startup provider |

## Interview Notes

- *"Where do streaks live in an offline-first app?"*
  - The facts sync both ways.
  - The derived numbers come from the server, cached.
  - One rule set: two apps computing streaks differently was the original bug.
  - While edits are pending, say the numbers are as of the last sync.
- *"How do you keep that cheap?"*
  - ETags: `If-None-Match` → 304, no body.
  - Refresh after a sync that moved data, not on a timer.
- *"How do you change a database that holds unsent edits?"*
  - Real migrations, tested against exported schemas with `MigrationTestHelper`.
  - Destructive migration only while nothing on the device is unique.
- *"How fast does another device's edit appear?"*
  - On app open (foreground sync), after this phone's own edits, and every 15 minutes.
  - Instant would need a push channel (FCM) or SSE, as in Evently 8B.
- *"Search offline?"* The server when reachable (richer, descriptions included); otherwise a local title search. Say which one the user is looking at.

## Learning Checklist

- [ ] Open Habit Detail twice and find the 304 in the API's logs
- [ ] Turn the network off, check in, and read the SyncNote on the Dashboard; turn it on and watch it disappear
- [ ] Change the summary time in Settings and find the SETTINGS mutation in `pending_mutations`
- [ ] Read `MigrationTest` and explain why `fallbackToDestructiveMigration` is now wrong
- [ ] Explain why badges are notified only for unlocks since the LAST answer

## Future Improvements

- **Expedited sync** for user-triggered syncs right after reconnecting.
- **Push (FCM) or SSE** to learn about other devices' changes without polling.
- **iOS** (steps 11–12), then the three-device check: Android + iOS + Swagger.
