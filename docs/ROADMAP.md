# Roadmap

The original seven implementation phases are complete. These are realistic follow-ups based on gaps in the current repository, not claims about existing behavior.

## Product

- Replace the Search placeholder with debounced cross-feature search over habits, routines, goals, and achievements.
- Add habit editing from Habit Detail; the current detail flow supports archive and delete.
- Add calendar and richer completion-history visualizations.
- Add a user-facing Android 13+ notification permission request flow.
- Replace the backup simulation label with real export/import or an Android backup explanation.
- Add explicit onboarding that uses the existing `firstLaunchComplete` preference.

## Reliability and Testing

- Add Room DAO tests for CRUD, relations, cascades, and Flow emissions.
- Add repository, mapper, ViewModel state/effect, Compose UI, navigation, and worker tests.
- Add Turbine and coroutine test utilities if Flow assertions outgrow the current fakes.
- Add database migrations before increasing the Room schema version.

## Accessibility and UI Polish

- Audit semantics, touch targets, contrast, screen-reader order, and reduced-motion behavior.
- Test large font scales, landscape, tablets, and edge-to-edge insets.
- Commit a consistent screenshot gallery for light and dark themes.
- Replace text-only analytics bars with richer accessible chart components where useful.

## Data and Sync

- ✅ Phase 8A: Retrofit, authentication, version + outbox sync metadata, WorkManager retries, and conflict resolution on the server (field-level merge). See [PHASE_8A_SUMMARY.md](PHASE_8A_SUMMARY.md).
- ✅ Phase 8B: the server's read models (dashboard, analytics, stats, achievements, calendars) cached for offline with ETags; settings sync; notifications; search. See [PHASE_8B_SUMMARY.md](PHASE_8B_SUMMARY.md).
- Next: expedited sync right after reconnecting; push (FCM/SSE) for other devices' changes.
- Add paging only if real data volume makes it necessary.

## Architecture and Delivery

- Split stable core/data/domain/feature boundaries into Gradle modules if build size or team ownership justifies the overhead.
- Add static analysis and code coverage reporting to the existing CI quality gate.
- Add release signing, versioning, and reproducible release documentation.
- Automate release notes from `CHANGELOG.md` once releases begin.
