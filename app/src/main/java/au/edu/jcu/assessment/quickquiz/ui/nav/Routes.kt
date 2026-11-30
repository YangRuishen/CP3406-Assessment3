package au.edu.jcu.assessment.quickquiz.ui.nav

import kotlinx.serialization.Serializable

/** Type safe destinations. Strings are used for the difficulty so the route stays serializable. */

@Serializable
data object LandingRoute

@Serializable
data class QuizRoute(val difficulty: String)

@Serializable
data object SettingsRoute

@Serializable
data object StatisticsRoute
