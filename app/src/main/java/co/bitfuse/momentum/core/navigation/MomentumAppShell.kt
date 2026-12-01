package co.bitfuse.momentum.core.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentumAppShell() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MomentumDestination.Dashboard.route
    val currentDestination = allDestinations.firstOrNull { it.route == currentRoute }
        ?: MomentumDestination.Dashboard

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MomentumDrawerContent(
                currentRoute = currentRoute,
                onDestinationClick = { destination ->
                    navigateToDestination(navController, destination)
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(currentDestination.label) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open navigation drawer",
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { navigateToDestination(navController, MomentumDestination.Search) },
                        ) {
                            Icon(
                                imageVector = MomentumDestination.Search.unselectedIcon,
                                contentDescription = "Search",
                            )
                        }
                        // Phase 8B: the bell opens the server's notifications (Settings: the drawer).
                        IconButton(
                            onClick = { navigateToDestination(navController, MomentumDestination.Notifications) },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                NavigationBar {
                    bottomBarDestinations.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToDestination(navController, destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            },
            floatingActionButton = {
                if (currentDestination != MomentumDestination.CreateHabit) {
                    ExtendedFloatingActionButton(
                        onClick = { navController.navigate(MomentumDestination.CreateHabit.route) },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                            )
                        },
                        text = { Text("Create") },
                    )
                }
            },
        ) { innerPadding ->
            MomentumNavGraphContainer(
                navController = navController,
                innerPadding = innerPadding,
            )
        }
    }
}

@Composable
private fun MomentumDrawerContent(
    currentRoute: String,
    onDestinationClick: (MomentumDestination) -> Unit,
) {
    ModalDrawerSheet(
        modifier = Modifier
            .width(304.dp)
            .fillMaxHeight(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
            Text(
                text = "Momentum",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Habit and productivity system",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        momentumDestinations.forEach { destination ->
            NavigationDrawerItem(
                label = { Text(destination.label) },
                selected = currentRoute == destination.route,
                icon = {
                    Icon(
                        imageVector = if (currentRoute == destination.route) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = null,
                    )
                },
                onClick = { onDestinationClick(destination) },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun MomentumNavGraphContainer(
    navController: NavHostController,
    innerPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(innerPadding)) {
        MomentumNavGraph(navController = navController)
    }
}

private fun navigateToDestination(
    navController: NavHostController,
    destination: MomentumDestination,
) {
    navController.navigate(destination.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
