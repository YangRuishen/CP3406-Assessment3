package au.edu.jcu.assessment.quickquiz.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import au.edu.jcu.assessment.quickquiz.R
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty

/** Localised label for a difficulty level. */
@Composable
fun difficultyLabel(difficulty: Difficulty): String = stringResource(
    when (difficulty) {
        Difficulty.EASY -> R.string.settings_difficulty_easy
        Difficulty.MEDIUM -> R.string.settings_difficulty_medium
        Difficulty.HARD -> R.string.settings_difficulty_hard
    },
)
