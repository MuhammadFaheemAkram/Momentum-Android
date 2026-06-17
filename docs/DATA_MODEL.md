# Data Model

Momentum stores product data in Room and lightweight user preferences in DataStore.

## Room Database

Database class: `MomentumDatabase`

Schema version: `1`

Schema export path: `app/schemas/`

## Tables

### habits

Stores habit definitions and denormalized progress fields.

Key fields:

- `id`
- `title`
- `description`
- `category`
- `frequencyType`
- `customDaysCsv`
- `currentStreak`
- `longestStreak`
- `completionRate`
- `reminderEnabled`
- `reminderTimeMinutes`
- `startDateEpochDay`
- `goalCount`
- `colorHex`
- `iconName`
- `isArchived`
- `createdAt`
- `updatedAt`

Indexes:

- `category`
- `isArchived`

### habit_completions

Stores dated habit completion or skip events.

Key fields:

- `id`
- `habitId`
- `completedDateEpochDay`
- `skipped`
- `notes`
- `createdAt`

Relationships:

- `habitId` references `habits.id` with cascade delete.

Indexes:

- `habitId`
- `completedDateEpochDay`

### goals

Stores daily, weekly, and monthly progress goals.

Key fields:

- `id`
- `title`
- `description`
- `period`
- `targetCount`
- `currentCount`
- `dueDateEpochDay`
- `completed`
- `isArchived`
- `createdAt`
- `updatedAt`

Indexes:

- `period`
- `completed`

### routines

Stores named routine groups.

Key fields:

- `id`
- `title`
- `description`
- `period`
- `createdAt`
- `updatedAt`

### routine_items

Stores ordered routine checklist rows.

Key fields:

- `id`
- `routineId`
- `title`
- `sortOrder`
- `linkedHabitId`
- `isCompleted`

Relationships:

- `routineId` references `routines.id` with cascade delete.

Indexes:

- `routineId`
- `linkedHabitId`

### achievements

Stores badge definitions and unlock state.

Key fields:

- `id`
- `title`
- `description`
- `unlocked`
- `unlockedAt`
- `sortOrder`

Indexes:

- `unlocked`

### reminders

Stores scheduled reminder definitions.

Key fields:

- `id`
- `habitId`
- `title`
- `hour`
- `minute`
- `enabled`
- `daysOfWeekCsv`

Relationships:

- `habitId` references `habits.id` with cascade delete.

Indexes:

- `habitId`
- `enabled`

## DataStore Preferences

Preferences file: `momentum_settings.preferences_pb`

Keys:

- `dark_mode_enabled`
- `dynamic_color_enabled`
- `notifications_enabled`
- `default_reminder_minutes`
- `first_launch_complete`

## Mapping

Room entities are mapped to domain models through mapper files in `data/mapper/`. DTOs from the fake API are kept separate from entities and domain models so a real network layer can be added without rewriting UI or domain logic.
