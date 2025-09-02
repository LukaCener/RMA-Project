package luka.cener.reserve.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import luka.cener.reserve.ui.screens.HomeScreen
import luka.cener.reserve.ui.screens.LoginScreen
import luka.cener.reserve.ui.screens.MapScreen
import luka.cener.reserve.ui.screens.NotificationsScreen
import luka.cener.reserve.ui.screens.ProfileScreen
import luka.cener.reserve.ui.screens.ReservationScreen
import luka.cener.reserve.ui.screens.SearchScreen
import luka.cener.reserve.ui.screens.SignUpScreen

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(navController = navController)
        }

        composable("login") {
            LoginScreen(navController = navController)
        }

        composable("map") {
            MapScreen(navController = navController)
        }

        composable("signup") {
            SignUpScreen(navController = navController)
        }

        composable("search") {
            SearchScreen(navController = navController)
        }

        composable("notifications") {
            NotificationsScreen(navController = navController)
        }

        composable("profile") {
            ProfileScreen(navController = navController)
        }

        composable("reservation/{clubId}") { backStackEntry ->
            val clubId = backStackEntry.arguments?.getString("clubId") ?: ""
            ReservationScreen(
                navController = navController,
                clubId = clubId
            )
        }
    }
}
