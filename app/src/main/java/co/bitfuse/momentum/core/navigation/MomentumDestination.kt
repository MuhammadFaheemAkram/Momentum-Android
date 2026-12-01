package co.bitfuse.momentum.core.navigation

import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class MomentumDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInBottomBar: Boolean,
) {
    data object Dashboard : MomentumDestination(
        route = "dashboard",
        label = "Dashboard",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Filled.Home,
        showInBottomBar = true,
    )

    data object Habits : MomentumDestination(
        route = "habits",
        label = "Habits",
        selectedIcon = Icons.AutoMirrored.Filled.List,
        unselectedIcon = Icons.AutoMirrored.Filled.List,
        showInBottomBar = true,
    )

    data object CreateHabit : MomentumDestination(
        route = "create_habit",
        label = "Create",
        selectedIcon = Icons.Filled.Add,
        unselectedIcon = Icons.Filled.Add,
        showInBottomBar = false,
    )

    data object Routines : MomentumDestination(
        route = "routines",
        label = "Routines",
        selectedIcon = Icons.Filled.Repeat,
        unselectedIcon = Icons.Filled.Repeat,
        showInBottomBar = true,
    )

    data object Goals : MomentumDestination(
        route = "goals",
        label = "Goals",
        selectedIcon = Icons.Filled.Flag,
        unselectedIcon = Icons.Filled.Flag,
        showInBottomBar = true,
    )

    data object Achievements : MomentumDestination(
        route = "achievements",
        label = "Badges",
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Filled.EmojiEvents,
        showInBottomBar = false,
    )

    data object Analytics : MomentumDestination(
        route = "analytics",
        label = "Analytics",
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Filled.BarChart,
        showInBottomBar = true,
    )

    data object Search : MomentumDestination(
        route = "search",
        label = "Search",
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Filled.Search,
        showInBottomBar = false,
    )

    /** Phase 8B: the pushes the server sent. */
    data object Notifications : MomentumDestination(
        route = "notifications",
        label = "Notifications",
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Filled.Notifications,
        showInBottomBar = false,
    )

    data object Settings : MomentumDestination(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Filled.Settings,
        showInBottomBar = false,
    )

    data object HabitDetail : MomentumDestination(
        route = "habit_detail/{habitId}",
        label = "Habit Detail",
        selectedIcon = Icons.AutoMirrored.Filled.List,
        unselectedIcon = Icons.AutoMirrored.Filled.List,
        showInBottomBar = false,
    ) {
        fun createRoute(habitId: String): String = "habit_detail/$habitId"
    }
}

val momentumDestinations = listOf(
    MomentumDestination.Dashboard,
    MomentumDestination.Habits,
    MomentumDestination.CreateHabit,
    MomentumDestination.Routines,
    MomentumDestination.Goals,
    MomentumDestination.Achievements,
    MomentumDestination.Analytics,
    MomentumDestination.Search,
    MomentumDestination.Notifications,
    MomentumDestination.Settings,
)

val bottomBarDestinations = momentumDestinations.filter { it.showInBottomBar }

val allDestinations = momentumDestinations + MomentumDestination.HabitDetail
