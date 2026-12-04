package com.pocketai.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pocketai.app.AppContainer
import com.pocketai.app.ui.components.PocketNavBar
import com.pocketai.app.ui.components.Tab
import com.pocketai.app.ui.screens.BackupScreen
import com.pocketai.app.ui.screens.ChatScreen
import com.pocketai.app.ui.screens.ConnectionsScreen
import com.pocketai.app.ui.screens.HistoryScreen
import com.pocketai.app.ui.screens.HomeScreen
import com.pocketai.app.ui.screens.ItemScreen
import com.pocketai.app.ui.screens.ReportScreen
import com.pocketai.app.ui.screens.ResearchScreen
import com.pocketai.app.ui.screens.ScheduleScreen
import com.pocketai.app.ui.screens.VaultScreen
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketTheme

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("No container") }

/** Bottom bar is shown only on the five main tabs. */
private val tabRoutes = Tab.entries.associateBy { it.route }

@Composable
fun PocketRoot(container: AppContainer, startRoute: String?) {
    PocketTheme {
        CompositionLocalProvider(LocalContainer provides container) {
            val nav = rememberNavController()
            val entry by nav.currentBackStackEntryAsState()
            val route = entry?.destination?.route
            LaunchedEffect(startRoute) { if (startRoute != null && tabRoutes.containsKey(startRoute)) nav.goTab(tabRoutes.getValue(startRoute)) }

            Box(Modifier.fillMaxSize().background(Pocket.Paper).statusBarsPadding()) {
                NavHost(nav, startDestination = Tab.Home.route, modifier = Modifier.fillMaxSize()) {
                    composable(Tab.Home.route) { HomeScreen(nav) }
                    composable(
                        "chat/{id}?q={q}",
                        arguments = listOf(navArgument("q") { type = NavType.StringType; nullable = true; defaultValue = null }),
                    ) { b -> ChatScreen(nav, b.arguments?.getString("id")!!, b.arguments?.getString("q")) }
                    composable("history") { HistoryScreen(nav) }
                    composable(Tab.Vault.route) { VaultScreen(nav) }
                    composable("item/{id}") { b -> ItemScreen(nav, b.arguments?.getString("id")!!) }
                    composable(Tab.Research.route) { ResearchScreen(nav) }
                    composable("report/{id}") { b -> ReportScreen(nav, b.arguments?.getString("id")!!) }
                    composable(Tab.Schedule.route) { ScheduleScreen(nav) }
                    composable(Tab.Connections.route) { ConnectionsScreen(nav) }
                    composable("backup") { BackupScreen(nav) }
                }
                val tab = route?.let { tabRoutes[it] }
                if (tab != null) {
                    PocketNavBar(
                        current = tab,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    ) { nav.goTab(it) }
                }
            }
        }
    }
}

fun NavHostController.goTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(Tab.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Space the floating nav bar takes at the bottom of tab screens. */
val NavBarSpace = 96.dp
