package com.example.momentum.core.navigation

import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.momentum.feature.achievements.AchievementsScreen
import com.example.momentum.feature.analytics.AnalyticsScreen
import com.example.momentum.feature.createhabit.CreateHabitScreen
import com.example.momentum.feature.dashboard.DashboardScreen
import com.example.momentum.feature.goals.GoalsScreen
import com.example.momentum.feature.habits.HabitsScreen
import com.example.momentum.feature.habitdetail.HabitDetailScreen
import com.example.momentum.feature.routines.RoutinesScreen
import com.example.momentum.feature.search.SearchScreen
import com.example.momentum.feature.settings.SettingsScreen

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
            SearchScreen()
        }
        composable(MomentumDestination.Settings.route) {
            SettingsScreen()
        }
    }
}
