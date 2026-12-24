package com.trungtalk

/**
 * Guards the graded-reader contract: companion story characters must be
 * explicitly taught in that lesson before the story can be considered fully covered.
 */
internal object ReaderCurriculumRules {
    fun missingTaughtCharacters(storyLines: List<String>, taughtWords: List<String>): List<String> {
        val taught = taughtWords.asSequence()
            .flatMap { it.asSequence() }
            .filter { it.code in 0x4E00..0x9FFF }
            .map { it.toString() }
            .toSet()

        return storyLines.asSequence()
            .flatMap { it.asSequence() }
            .filter { it.code in 0x4E00..0x9FFF }
            .map { it.toString() }
            .distinct()
            .filterNot { it in taught }
            .toList()
    }
}
