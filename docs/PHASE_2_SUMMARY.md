# Phase 2 — Data Layer

## Phase Goal

Build an offline-first data foundation with explicit models, Room persistence, repository contracts, fake network boundaries, dependency injection, and deterministic demo content.

## What Was Implemented

- Domain models for habits, completions, goals, routines, achievements, reminders, analytics, and productivity summaries
- Seven Room entities and six DAOs in schema version 1
- Foreign keys and indexes for completion, routine-item, and reminder relationships
- Repository contracts in the domain layer and default data-layer implementations
- DTOs and mapper functions separating network, storage, and domain representations
- `HabitApiService` plus a delayed deterministic `FakeHabitApiService`
- Fake records for habits, goals, routines, achievements, and reminders
- `DemoDataSeeder` coordinating repository sync behind a `Mutex`
- Hilt modules for Room, DAOs, repositories, fake API, clock, and dispatchers
- Exported Room schema under `app/schemas/`

## Android Concepts Demonstrated

- Room entities, DAOs, indexes, foreign keys, relations, and Flow queries
- Repository pattern and dependency inversion
- Coroutines for suspending reads/writes and fake network delay
- DTO → entity → domain mapping
- Local source-of-truth design
- Hilt `@Provides` and `@Binds` modules

## Data Flow

```text
feature requests demo seed
  -> DemoDataSeeder
  -> repository.sync...
  -> FakeHabitApiService returns DTOs
  -> mapper creates entities
  -> DAO writes Room
  -> DAO Flow emits entities
  -> repository maps domain models
  -> ViewModel receives data
```

User-created records skip the DTO step and are mapped from domain model to entity before Room emits the updated list.

## Important Files

- `core/database/MomentumDatabase.kt` — database definition and DAO accessors
- `core/database/entity/` — storage schemas
- `core/database/dao/` — queries and mutations
- `core/database/relation/RoutineWithItems.kt` — routine aggregate relation
- `core/network/HabitApiService.kt` — replaceable network contract
- `core/network/FakeHabitApiService.kt` — fake implementation
- `core/network/DemoNetworkData.kt` — deterministic demo records
- `data/mapper/` — cross-layer conversions
- `data/repository/` — Room-backed repository implementations and seeder
- `domain/repository/` — source-agnostic contracts
- `di/DatabaseModule.kt`, `di/NetworkModule.kt`, `di/RepositoryModule.kt` — dependency wiring

## Important Classes

- `MomentumDatabase` owns the Room schema.
- `DemoDataSeeder` serializes one-process demo synchronization.
- `FakeHabitApiService` simulates remote calls without a backend.
- `DefaultHabitRepository` illustrates API-to-Room sync and Room-to-domain observation.
- `RoutineWithItems` models Room's parent/child aggregate query.

## Interview Notes

**Why write fake API results to Room first?** Screens retain one observable source, work offline, and do not flicker between unrelated network and local states.

**Why keep DTOs and entities separate?** API contracts and database schemas evolve for different reasons.

**Is this production synchronization?** No. It demonstrates boundaries but lacks authentication, durable sync metadata, deletions, retries, and conflict resolution.

## Learning Checklist

- [x] List all Room tables and their relationships.
- [x] Trace a fake DTO into a domain model shown by the UI.
- [x] Explain why repositories live behind domain interfaces.
- [x] Explain how DAO `Flow` updates reach Compose later.
- [x] Distinguish demo seeding from production sync.

## Future Improvements

- Add in-memory Room DAO and repository tests.
- Add schema migrations before version 2.
- Make seed/sync status durable rather than process-local.
- Add transactional conflict-aware synchronization and explicit error models.

Previous: [Phase 1 — Foundation](PHASE_1_SUMMARY.md) · Next: [Phase 3 — Habits Core](PHASE_3_SUMMARY.md)
