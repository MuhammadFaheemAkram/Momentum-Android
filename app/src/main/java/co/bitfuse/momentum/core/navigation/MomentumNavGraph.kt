package co.bitfuse.momentum.core.navigation

import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import co.bitfuse.momentum.feature.achievements.AchievementsScreen
import co.bitfuse.momentum.feature.analytics.AnalyticsScreen
import co.bitfuse.momentum.feature.createhabit.CreateHabitScreen
import co.bitfuse.momentum.feature.dashboard.DashboardScreen
import co.bitfuse.momentum.feature.goals.GoalsScreen
import co.bitfuse.momentum.feature.habits.HabitsScreen
import co.bitfuse.momentum.feature.habitdetail.HabitDetailScreen
import co.bitfuse.momentum.feature.routines.RoutinesScreen
import co.bitfuse.momentum.feature.notifications.NotificationsScreen
import co.bitfuse.momentum.feature.search.SearchScreen
import co.bitfuse.momentum.feature.settings.SettingsScreen

@Composable
fun MomentumNavGraph(
    navController: NavHostController,
) {
    NavHost(
        navController = navController,
        startDestination = MomentumDestination.Dashboard.route,
    ) {
        composable(MomentumDestination.Dashboard.route) {
            DashboardScreen(
                onCreateHabit = { navController.navigate(MomentumDestination.CreateHabit.route) },
                onOpenHabits = { navController.navigate(MomentumDestination.Habits.route) },
                onOpenHabit = { habitId ->
                    navController.navigate(MomentumDestination.HabitDetail.createRoute(habitId))
                },
            )
        }
        composable(MomentumDestination.Habits.route) {
            HabitsScreen(
                onCreateHabit = { navController.navigate(MomentumDestination.CreateHabit.route) },
                onOpenHabit = { habitId ->
                    navController.navigate(MomentumDestination.HabitDetail.createRoute(habitId))
                },
            )
        }
        composable(MomentumDestination.CreateHabit.route) {
            CreateHabitScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(
            route = MomentumDestination.HabitDetail.route,
            arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
        ) {
            HabitDetailScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(MomentumDestination.Routines.route) {
            RoutinesScreen()
        }
        composable(MomentumDestination.Goals.route) {
            GoalsScreen()
        }
        composable(MomentumDestination.Achievements.route) {
            AchievementsScreen()
        }
        composable(MomentumDestination.Analytics.route) {
            AnalyticsScreen()
        }
        composable(MomentumDestination.Search.route) {
            SearchScreen(
                onOpenHabit = { habitId -> navController.navigate(MomentumDestination.HabitDetail.createRoute(habitId)) },
                onOpenGoals = { navController.navigate(MomentumDestination.Goals.route) },
                onOpenRoutines = { navController.navigate(MomentumDestination.Routines.route) },
            )
        }
        composable(MomentumDestination.Notifications.route) {
            NotificationsScreen()
        }
        composable(MomentumDestination.Settings.route) {
            SettingsScreen()
        }
    }
}
