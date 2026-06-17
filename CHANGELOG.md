# Changelog

All notable changes to Momentum are documented in this file.

## Unreleased

### Added

- Open-source repository docs, contribution guide, code of conduct, security policy, changelog, license, issue templates, pull request template, and Android CI workflow.
- Architecture, testing, roadmap, data model, notification, WorkManager, and screenshot docs.

### Changed

- Finalized README for the app state through Phase 7.
- Removed Android template example tests in favor of behavior-specific unit tests.
- Removed unused template color resources and redundant manifest label.

## Phase 6

### Added

- DataStore-backed settings for theme, dynamic color, notifications, and default reminder time.
- Notification channels and notification service abstraction.
- WorkManager scheduling for habit reminders, daily summary, achievement checks, and fake cloud sync.
- Hilt-aware worker factory and worker implementations.
- Unit tests for reminder delay calculation and settings clamping.

## Phase 5

### Added

- Achievement rule engine and achievements screen.
- Analytics report generation, consistency score, weekly chart data, and report text.
- Unit tests for achievement and analytics use cases.

## Phase 4

### Added

- Goals and routines features.
- Progress tracking, routine item editing, and dashboard goal metrics.
- Unit tests for goals and routines.

## Phase 3

### Added

- Habit CRUD, completion, skip, archive, dashboard, detail, and streak logic.
- Unit tests for habit validation, completion, and streak calculations.

## Phase 2

### Added

- Room database, DAOs, entities, repositories, mappers, fake API, and demo data seeding.

## Phase 1

### Added

- Compose app shell, Hilt setup, navigation, drawer, bottom navigation, theme foundation, and placeholder screens.
