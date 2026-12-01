package com.trungtalk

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
            .map(String::trim)
            .filter(String::isNotEmpty)
            .filterNot { it == correct }
            .distinct()
            .shuffled(random)
            .take(2)
            .toList()
        if (distractors.size != 2) return null
        return (distractors + correct).shuffled(random)
    }
}
