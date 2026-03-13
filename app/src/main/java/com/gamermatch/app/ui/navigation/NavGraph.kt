package com.gamermatch.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gamermatch.app.data.repository.AuthRepository
import com.gamermatch.app.ui.gamertag.GamerTagScreen
import com.gamermatch.app.ui.home.HomeScreen
import com.gamermatch.app.ui.login.LoginScreen
import com.gamermatch.app.ui.login.LoginViewModel
import com.gamermatch.app.ui.matchdetail.MatchDetailScreen
import com.gamermatch.app.ui.profile.ProfileScreen
import com.gamermatch.app.ui.search.SearchScreen

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object GamerTag : Screen("gamertag")
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object MatchDetail : Screen("match/{matchId}") {
        fun createRoute(matchId: String) = "match/$matchId"
    }
    data object Profile : Screen("profile")
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val loginViewModel: LoginViewModel = hiltViewModel()
    val authState by loginViewModel.authState.collectAsState()
    val startDestination = if (authState != null) Screen.Home.route else Screen.Login.route

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onSignedIn = { needsGamerTag ->
                    if (needsGamerTag) {
                        navController.navigate(Screen.GamerTag.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.GamerTag.route) {
            GamerTagScreen(
                onComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.GamerTag.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onMatchClick = { matchId ->
                    navController.navigate(Screen.MatchDetail.createRoute(matchId))
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onProfileClick = {
                    navController.navigate(Screen.Profile.route)
                }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onMatchCreated = { matchId ->
                    navController.navigate(Screen.MatchDetail.createRoute(matchId)) {
                        popUpTo(Screen.Search.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.MatchDetail.route,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) {
            MatchDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onSignedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
