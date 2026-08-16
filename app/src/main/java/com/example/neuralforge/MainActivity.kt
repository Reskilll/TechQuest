package com.example.neuralforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.neuralforge.ui.eventgame.EventGameRoute
import com.example.neuralforge.ui.leaderboard.LeaderboardRoute
import com.example.neuralforge.ui.quest.QuestRoute
import com.example.neuralforge.ui.theme.Black800
import com.example.neuralforge.ui.theme.Black900
import com.example.neuralforge.ui.theme.CyberBlue
import com.example.neuralforge.ui.theme.CyberGreen
import com.example.neuralforge.ui.theme.CyberYellow
import com.example.neuralforge.ui.theme.NeuralForgeTheme

/**
 * Navigation route definitions for all three app game modes.
 */
private enum class AppScreen(val route: String, val label: String, val icon: String) {
    QUEST("quest", "Quest", "⚡"),
    EVENT_GAME("event_game", "Event Game", "⚔"),
    LEADERBOARD("leaderboard", "Leaderboard", "🏆")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeuralForgeTheme {
                NeuralForgeApp()
            }
        }
    }
}

@Composable
private fun NeuralForgeApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        containerColor = Black900,
        bottomBar = {
            NavigationBar(
                containerColor = Black800,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            ) {
                AppScreen.entries.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == screen.route
                    } == true

                    val tint = when {
                        selected && screen == AppScreen.QUEST -> CyberYellow
                        selected && screen == AppScreen.EVENT_GAME -> CyberBlue
                        selected && screen == AppScreen.LEADERBOARD -> CyberGreen
                        else -> Color.White.copy(alpha = 0.5f)
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(
                                text = screen.icon,
                                fontSize = 20.sp
                            )
                        },
                        label = {
                            Text(
                                text = screen.label,
                                color = tint,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = tint,
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            indicatorColor = tint.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppScreen.QUEST.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppScreen.QUEST.route) {
                QuestRoute()
            }
            composable(AppScreen.EVENT_GAME.route) {
                EventGameRoute()
            }
            composable(AppScreen.LEADERBOARD.route) {
                LeaderboardRoute()
            }
        }
    }
}
