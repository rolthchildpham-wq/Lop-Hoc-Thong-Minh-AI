package com.trungtalk

import java.util.Locale
import kotlin.random.Random

/** Builds a three-option quiz without duplicate or missing answers. */
internal object QuizChoiceBuilder {
    fun build(
        correctMeaning: String,
        availableMeanings: List<String>,
        random: Random = Random.Default
    ): List<String>? {
        val correct = correctMeaning.trim()
        if (correct.isEmpty()) return null
        val distractors = availableMeanings
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot { it.equals(correct, ignoreCase = true) }
            // Vietnamese meanings may differ only by capitalization; they are not distinct choices.
            .distinctBy { it.lowercase(Locale.ROOT) }
            .shuffled(random)
            .take(2)
            .toList()
        if (distractors.size != 2) return null
        return (distractors + correct).shuffled(random)
    }
}
