package au.edu.jcu.assessment.quickquiz.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.ui.screen.activity.QuizScreen
import au.edu.jcu.assessment.quickquiz.ui.screen.landing.LandingScreen
import au.edu.jcu.assessment.quickquiz.ui.screen.settings.SettingsScreen
import au.edu.jcu.assessment.quickquiz.ui.screen.statistics.StatisticsScreen

/**
 * Navigation graph built with type safe routes from navigation-compose.
 * Destinations are serializable classes instead of string patterns, so a missing
 * argument becomes a compile error instead of a runtime crash.
 */
@Composable
fun QuickQuizNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = LandingRoute,
    ) {
        composable<LandingRoute> {
            LandingScreen(
                onStartQuiz = { difficulty: Difficulty ->
                    navController.navigate(QuizRoute(difficulty.apiValue)) {
                        launchSingleTop = true
                    }
                },
                onOpenStatistics = {
                    navController.navigate(StatisticsRoute) { launchSingleTop = true }
                },
                onOpenSettings = {
                    navController.navigate(SettingsRoute) { launchSingleTop = true }
                },
            )
        }

        composable<QuizRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<QuizRoute>()
            QuizScreen(
                difficulty = Difficulty.fromApiValue(route.difficulty),
                onExit = { navController.popBackStack() },
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable<StatisticsRoute> {
            StatisticsScreen(onBack = { navController.popBackStack() })
        }
    }
}
