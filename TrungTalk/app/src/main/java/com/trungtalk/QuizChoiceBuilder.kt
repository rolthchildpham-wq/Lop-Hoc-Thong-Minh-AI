package com.trungtalk

import java.text.Normalizer
import java.util.Locale
import kotlin.random.Random

/** Builds a three-option quiz without duplicate or missing answers. */
internal object QuizChoiceBuilder {
    private fun choiceKey(value: String): String =
        Normalizer.normalize(value.trim().replace(Regex("(?U)\\s+"), " "), Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)

    fun build(
        correctMeaning: String,
        availableMeanings: List<String>,
        random: Random = Random.Default
    ): List<String>? {
        val correct = correctMeaning.trim()
        if (correct.isEmpty()) return null
        val correctKey = choiceKey(correct)
        val distractors = availableMeanings
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot { choiceKey(it) == correctKey }
            // Normalize Unicode and whitespace so equivalent meanings are not repeated.
            .distinctBy(::choiceKey)
            .shuffled(random)
            .take(2)
            .toList()
        if (distractors.size != 2) return null
        return (distractors + correct).shuffled(random)
    }
}
