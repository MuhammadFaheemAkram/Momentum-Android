# Phase 1 — Foundation

## Phase Goal

Establish a compilable modern Android foundation: application startup, dependency injection, Material 3 design, and a navigation shell that later features can enter without redesigning the app frame.

## What Was Implemented

- Kotlin/Compose Android application targeting SDK 36 with minimum SDK 24
- Hilt application and activity entry points
- Material 3 theme with light, dark, and dynamic-color support
- Reusable design-system components and typography, color, and shape definitions
- Navigation Compose destination catalog and graph
- Shared scaffold with top app bar, modal drawer, bottom navigation, and create FAB
- Routes for Dashboard, Habits, Create Habit, Habit Detail, Routines, Goals, Achievements, Analytics, Search, and Settings
- Initial README and standard Gradle wrapper/project configuration

The feature routes are no longer placeholders except Search, which remains a deliberate roadmap item.

## Android Concepts Demonstrated

- `Application` and `ComponentActivity` lifecycle entry points
- `@HiltAndroidApp` and `@AndroidEntryPoint`
- Compose theming and Material 3 adaptive color
- State-restoring navigation with a single `NavHostController`
- Shared app chrome built with `Scaffold` and `ModalNavigationDrawer`
- Route arguments for Habit Detail

## Data Flow

```text
MainActivity -> observe persisted settings -> MomentumTheme -> MomentumAppShell
user selects destination -> NavController -> MomentumNavGraph -> feature screen
```

The persisted-settings observation was completed in Phase 6, but it plugs into the theme seam established here.

## Important Files

- `app/build.gradle.kts` — Android, Compose, Hilt, and dependency configuration
- `MomentumApp.kt` — application/Hilt root; later also owns WorkManager startup
- `MainActivity.kt` — edge-to-edge Compose host and theme application
- `core/designsystem/theme/` — color, typography, shapes, and `MomentumTheme`
- `core/designsystem/component/MomentumComponents.kt` — reusable cards and state components
- `core/navigation/MomentumDestination.kt` — routes and navigation metadata
- `core/navigation/MomentumAppShell.kt` — drawer, bars, FAB, and shared scaffold
- `core/navigation/MomentumNavGraph.kt` — route-to-screen mapping

## Important Classes

- `MomentumApp` starts the dependency graph.
- `MainActivity` hosts the Compose tree.
- `MomentumAppShell` owns navigation chrome.
- `MomentumDestination` centralizes route names and labels.
- `MomentumTheme` applies Material color and typography decisions.

## Interview Notes

**Why centralize destinations?** It avoids scattering route strings and keeps labels/icons beside route metadata.

**Why keep the `NavController` in the app shell?** Feature ViewModels should not depend on navigation framework state; screens receive navigation callbacks.

**Why a shared design system this early?** It gives later features consistent states and styling without copying UI primitives.

## Learning Checklist

- [x] Explain Hilt's application and activity entry points.
- [x] Trace a drawer or bottom-bar click into the navigation graph.
- [x] Explain why shared app chrome sits above the `NavHost`.
- [x] Identify where dark and dynamic colors are applied.
- [x] Describe the trade-off of one app module with package boundaries.

## Future Improvements

- Replace string routes with type-safe serializable destinations.
- Adapt app chrome for tablets and foldables.
- Add navigation and screenshot tests.
- Audit large fonts, semantics, contrast, and edge-to-edge insets.

Next: [Phase 2 — Data Layer](PHASE_2_SUMMARY.md)
